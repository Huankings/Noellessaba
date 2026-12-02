package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.combat.GunShotApi;
import dev.doctor4t.wathe.api.combat.RevolverPenaltyContext;
import dev.doctor4t.wathe.api.death.DeathContext;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.index.WatheEntities;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.item.WizardWandItem;
import org.agmas.noellesroles.packet.role.wizard.WizardEffectPayload;
import org.agmas.noellesroles.registry.NoellesDeathReasons;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.agmas.noellesroles.packet.role.wizard.WizardEffectPayload.Kind;

/** 法术的服务端时间线。CCA 快照保存弹道、牵引与范围成员，同步包只公开是否有绝境音乐。 */
public final class WizardWorldComponent implements AutoSyncedComponent {
    public static final ComponentKey<WizardWorldComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("wizard_world"), WizardWorldComponent.class);

    private final World world;
    private final Set<UUID> music = new HashSet<>();
    private final Map<UUID, Beam> beams = new HashMap<>();
    private final Map<UUID, FloatLink> floats = new HashMap<>();
    private final Map<UUID, Exorcism> exorcisms = new HashMap<>();
    // 当前回溯的保护数据不属于历史帧；播放期间没有新施法，保留原始对象即可。
    private Set<UUID> protectedPlayers = Set.of();
    private final Map<UUID, Beam> protectedBeams = new HashMap<>();
    private final Map<UUID, FloatLink> protectedFloats = new HashMap<>();
    private final Map<UUID, Exorcism> protectedAreas = new HashMap<>();
    private final Map<UUID, NbtCompound> protectedCorpses = new HashMap<>();
    // 结算已经确定后才保留曲目，属于本轮退场的临时播放状态，不进入回溯快照。
    private boolean roundEndMusic;
    private boolean clientMusic;

    public WizardWorldComponent(World world) { this.world = world; }

    public boolean hasMusic() { return world.isClient ? clientMusic : roundEndMusic || !music.isEmpty(); }

    void setMusic(UUID player, boolean active) {
        boolean before = hasMusic();
        if (active) music.add(player);
        else music.remove(player);
        if (before != hasMusic()) KEY.sync(world);
    }

    void preserveMusicForRoundEnd(ServerWorld server) {
        // 在读取结算快照前确认已有曲目由成功复活且仍存活的魔法少女持有。清理玩家时继续同步为播放中。
        if (!roundEndMusic && !music.isEmpty()) {
            roundEndMusic = server.getPlayers().stream().anyMatch(player -> music.contains(player.getUuid())
                    && WizardPlayerComponent.KEY.get(player).isRevived()
                    && WizardSpells.isWizard(player) && WizardSpells.isLiving(player));
        }
    }

    void finishRoundMusic() {
        if (!roundEndMusic) return;
        roundEndMusic = false;
        if (!hasMusic()) KEY.sync(world);
    }

    void reconcileMusic(ServerWorld server) {
        music.clear();
        for (ServerPlayerEntity player : server.getPlayers()) {
            if (WizardPlayerComponent.KEY.get(player).music() && WizardSpells.isWizard(player)) music.add(player.getUuid());
        }
        KEY.sync(world);
    }

    void fire(ServerPlayerEntity caster, ItemStack wand) {
        beams.put(UUID.randomUUID(), new Beam(caster.getUuid(), caster.getEyePos(), caster.getRotationVector().normalize(),
                wand.copy(), WizardSpells.isDebug(caster)));
    }

    boolean isFloating(UUID caster, WizardMode mode) { return mode == WizardMode.FLOAT && floats.containsKey(caster); }

    boolean beginFloat(ServerPlayerEntity caster, ServerPlayerEntity target) {
        if (floats.containsKey(caster.getUuid()) || floats.values().stream().anyMatch(link -> link.target.equals(target.getUuid()))) {
            return false;
        }
        double radius = Math.min(WizardConstants.FLOAT_RANGE, caster.getEyePos().distanceTo(target.getEyePos()));
        FloatLink link = new FloatLink(target.getUuid(), radius);
        floats.put(caster.getUuid(), link);
        ServerPlayNetworking.send(caster, floatEffect(caster, target.getId(), WizardConstants.FLOAT_DURATION));
        WizardReplay.record(caster.getServerWorld(), WizardReplay.Event.FLOAT_START, caster, target.getUuid());
        return true;
    }

    private WizardEffectPayload floatEffect(ServerPlayerEntity caster, int targetId, int duration) {
        return new WizardEffectPayload(Kind.FLOAT, caster.getId(), targetId, 0, duration, Vec3d.ZERO, Vec3d.ZERO);
    }

    void beginExorcism(ServerPlayerEntity caster) {
        ServerWorld server = caster.getServerWorld();
        if (exorcisms.remove(caster.getUuid()) != null) finishExorcism(server, caster.getUuid(), caster);
        Exorcism area = new Exorcism();
        exorcisms.put(caster.getUuid(), area);
        sendArea(caster, area.age, WizardConstants.EXORCISE_DURATION);
        WizardReplay.record(server, WizardReplay.Event.EXORCISE_START, caster, null);
    }

    private void sendArea(ServerPlayerEntity caster, int age, int duration) {
        Vec3d center = caster.getBoundingBox().getCenter();
        WizardSpells.sendNearby(caster.getServerWorld(), center, new WizardEffectPayload(
                Kind.EXORCISE, caster.getId(), 0, age, duration, center, Vec3d.ZERO));
    }

    void tick(ServerWorld server) {
        // 死亡回调可能同步取消其它施法，遍历稳定副本可避免死亡重入破坏迭代器。
        for (UUID id : new ArrayList<>(beams.keySet())) {
            Beam beam = beams.get(id);
            if (beam != null && tickBeam(server, id, beam)) beams.remove(id);
        }
        for (UUID id : new ArrayList<>(floats.keySet())) {
            FloatLink link = floats.get(id);
            if (link != null && tickFloat(server, id, link)) finishFloat(server, id);
        }
        for (UUID id : new ArrayList<>(exorcisms.keySet())) {
            Exorcism area = exorcisms.get(id);
            if (area == null) continue;
            ServerPlayerEntity caster = findPlayer(server, id);
            if (!WizardSpells.canUse(caster) || area.age >= WizardConstants.EXORCISE_DURATION) {
                exorcisms.remove(id);
                finishExorcism(server, id, caster);
            } else {
                tickExorcism(caster, area);
            }
        }
    }

    private boolean tickBeam(ServerWorld server, UUID id, Beam beam) {
        ServerPlayerEntity caster = findPlayer(server, beam.caster);
        // 已经发射的射线保留原始方向和调试标记，不会因施法者随后换模式或死亡而中途缩短。
        if (caster == null) return true;
        Vec3d start = beam.origin.add(beam.direction.multiply(beam.travelled));
        double next = Math.min(WizardConstants.ATTACK_RANGE, beam.travelled + WizardConstants.ATTACK_SPEED);
        Vec3d far = beam.origin.add(beam.direction.multiply(next));
        HitResult block = server.raycast(new RaycastContext(start, far, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, caster));
        boolean blocked = block.getType() != HitResult.Type.MISS;
        Vec3d end = blocked ? block.getPos() : far;
        WizardSpells.sendNearby(server, start, new WizardEffectPayload(Kind.BEAM, caster.getId(), 0, 0, 0, start, end));

        List<BeamHit> hits = new ArrayList<>();
        for (ServerPlayerEntity target : server.getPlayers(player -> WizardSpells.attackable(caster, player)
                && !beam.hits.contains(player.getUuid()))) {
            Box box = target.getBoundingBox();
            if (box.contains(start)) hits.add(new BeamHit(target, 0));
            else box.raycast(start, end).ifPresent(pos -> hits.add(new BeamHit(target, start.squaredDistanceTo(pos))));
        }
        hits.sort(Comparator.comparingDouble(BeamHit::distanceSquared));
        GameWorldComponent game = GameWorldComponent.KEY.get(server);
        for (BeamHit hit : hits) {
            ServerPlayerEntity target = hit.player();
            if (!WizardSpells.attackable(caster, target) || !beam.hits.add(target.getUuid())) continue;
            WizardReplay.record(server, WizardReplay.Event.ATTACK_HIT, caster, target.getUuid());
            var role = game.getRole(target);
            boolean normallyInnocent = role != null && WizardSpells.innocent(role.getFaction());
            // 保护、招募和身份变化可能在死亡回调里修改。先保存 Wathe 的命中时判定，再等确认死亡扣 SAN。
            boolean penalty = !beam.debug && !beam.penalized
                    && GunShotApi.shouldApplyInnocentRevolverPenalty(
                            new RevolverPenaltyContext(caster, target, beam.wand, game, normallyInnocent));
            NbtCompound data = new NbtCompound();
            if (penalty) data.putUuid("wizard_penalty_beam", id);
            GameFunctions.putReplayItemData(data, server, beam.wand);
            GameFunctions.killPlayer(target, true, caster, NoellesDeathReasons.MAGIC_ATTACK, data);
        }
        beam.travelled = next;
        return blocked || next >= WizardConstants.ATTACK_RANGE;
    }

    void applyFriendlyFirePenalty(DeathContext context) {
        if (context.isProxyDeath() || !context.completedDefaultFlow() || !context.markedDead()
                || !NoellesDeathReasons.MAGIC_ATTACK.equals(context.deathReason())) return;
        ServerPlayerEntity caster = context.serverKiller();
        NbtCompound extra = context.extraDeathDataAtStart();
        if (caster == null || extra == null || !extra.containsUuid("wizard_penalty_beam")) return;
        Beam beam = beams.get(extra.getUuid("wizard_penalty_beam"));
        if (beam == null || beam.penalized) return;
        beam.penalized = true;
        PlayerMoodComponent.KEY.get(caster).setMoodWithCause(
                GameConstants.GUN_FRIENDLY_FIRE_PENALTY_MOOD, MoodReductionCause.GUN_FRIENDLY_FIRE_PENALTY);
    }

    private boolean tickFloat(ServerWorld server, UUID casterId, FloatLink link) {
        ServerPlayerEntity caster = findPlayer(server, casterId);
        ServerPlayerEntity target = findPlayer(server, link.target);
        if (++link.age > WizardConstants.FLOAT_DURATION || !WizardSpells.canUse(caster) || !caster.isUsingItem()
                || !caster.getMainHandStack().isOf(ModItems.WAND) || WizardWandItem.mode(caster.getMainHandStack()) != WizardMode.FLOAT
                || !WizardSpells.attackable(caster, target)) return true;
        Vec3d eye = caster.getEyePos();
        Vec3d targetEye = target.getEyePos();
        Vec3d anchor = eye.add(caster.getRotationVector().multiply(link.radius));
        Vec3d gap = anchor.subtract(targetEye);
        if (gap.length() > WizardConstants.FLOAT_BREAK_GAP
                || targetEye.distanceTo(eye) > link.radius + WizardConstants.FLOAT_BREAK_GAP) return true;
        if (WizardSpells.wallBetween(caster, eye, targetEye) || (target.horizontalCollision && gap.length() > WizardConstants.FLOAT_COLLISION_GAP)) {
            if (++link.stuckTicks >= WizardConstants.FLOAT_STUCK_TICKS) return true;
        } else {
            link.stuckTicks = 0;
        }
        Vec3d pull = gap.multiply(WizardConstants.FLOAT_PULL).add(target.getVelocity().multiply(WizardConstants.FLOAT_INERTIA));
        if (pull.length() > WizardConstants.FLOAT_MAX_SPEED) pull = pull.normalize().multiply(WizardConstants.FLOAT_MAX_SPEED);
        // 原版位置/碰撞依然正常结算，只发速度给受控玩家，避免服务器每 tick 强制传送导致抖动。
        target.setVelocity(pull);
        target.fallDistance = 0.0F;
        target.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(target));
        return false;
    }

    private void finishFloat(ServerWorld server, UUID casterId) {
        FloatLink link = floats.remove(casterId);
        if (link == null) return;
        ServerPlayerEntity caster = findPlayer(server, casterId);
        if (caster != null) {
            WizardPlayerComponent state = WizardPlayerComponent.KEY.get(caster);
            if (!WizardSpells.isDebug(caster)) state.setCooldown(WizardMode.FLOAT, WizardMode.FLOAT.cooldown(state.isRevived()));
            caster.stopUsingItem();
            ServerPlayNetworking.send(caster, floatEffect(caster, 0, 0));
        }
        WizardReplay.record(server, WizardReplay.Event.FLOAT_END, caster, casterId, link.target);
    }

    private void tickExorcism(ServerPlayerEntity caster, Exorcism area) {
        ServerWorld server = caster.getServerWorld();
        GameWorldComponent game = GameWorldComponent.KEY.get(server);
        int age = ++area.age;
        double radius = WizardConstants.EXORCISE_RADIUS * Math.min(1.0, age / (double) WizardConstants.EXORCISE_EXPAND);
        Vec3d center = caster.getBoundingBox().getCenter();
        Set<UUID> occupants = new HashSet<>();
        for (ServerPlayerEntity target : server.getPlayers(player -> (player == caster || WizardSpells.isLiving(player))
                && player.getBoundingBox().getCenter().squaredDistanceTo(center) <= radius * radius)) {
            var role = game.getRole(target);
            if (role == null) continue;
            occupants.add(target.getUuid());
            if (!area.occupants.contains(target.getUuid())) {
                WizardReplay.record(server, WizardReplay.Event.EXORCISE_ENTER, target, null);
            }
            if (WizardSpells.innocent(role.getFaction())) {
                var effect = target.getStatusEffect(StatusEffects.NIGHT_VISION);
                if (effect == null || (effect.getAmplifier() == 0 && effect.getDuration() > 0
                        && effect.getDuration() <= WizardConstants.VISION_TAIL - WizardConstants.EFFECT_REFRESH)) {
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,
                            WizardConstants.VISION_TAIL, 0, false, false, true));
                }
            } else {
                if (PsychoModeApi.isActive(target)) PsychoModeApi.stop(target);
                WizardPlayerComponent.KEY.get(target).refreshBlindness();
            }
        }
        for (UUID former : area.occupants) {
            ServerPlayerEntity target = findPlayer(server, former);
            // 死亡、换世界和掉线不当成主动离开；到期也独立记录为结束。
            if (!occupants.contains(former) && WizardSpells.isLiving(target)) {
                WizardReplay.record(server, WizardReplay.Event.EXORCISE_LEAVE, target, null);
            }
        }
        area.occupants = occupants;
        if (age % WizardConstants.TICKS_PER_SECOND == 0 && age < WizardConstants.EXORCISE_DURATION) {
            sendArea(caster, age, WizardConstants.EXORCISE_DURATION - age);
        }
    }

    private void finishExorcism(ServerWorld server, UUID casterId, ServerPlayerEntity caster) {
        if (caster != null) sendArea(caster, 0, 0);
        WizardReplay.record(server, WizardReplay.Event.EXORCISE_END, caster, casterId, null);
    }

    void stopSpells(ServerWorld server, UUID player) {
        for (Map.Entry<UUID, FloatLink> entry : List.copyOf(floats.entrySet())) {
            if (entry.getKey().equals(player) || entry.getValue().target.equals(player)) finishFloat(server, entry.getKey());
        }
        if (exorcisms.remove(player) != null) finishExorcism(server, player, findPlayer(server, player));
    }

    void preserveProtected(ServerWorld server, Set<UUID> players) {
        clearProtected();
        protectedPlayers = Set.copyOf(players);
        beams.forEach((id, beam) -> {
            if (players.contains(beam.caster)) protectedBeams.put(id, beam);
        });
        floats.forEach((id, link) -> {
            if (players.contains(id) || players.contains(link.target)) protectedFloats.put(id, link);
        });
        exorcisms.forEach((id, area) -> {
            if (players.contains(id)) protectedAreas.put(id, area);
        });
        for (UUID id : players) {
            ServerPlayerEntity player = findPlayer(server, id);
            if (player == null) continue;
            WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
            if (state.isWaiting() && state.corpse != null && server.getEntity(state.corpse) instanceof PlayerBodyEntity body) {
                protectedCorpses.put(state.corpse, body.writeNbt(new NbtCompound()));
            }
        }
    }

    void restoreProtected(ServerWorld server) {
        if (protectedPlayers.isEmpty()) return;
        beams.values().removeIf(beam -> protectedPlayers.contains(beam.caster));
        floats.entrySet().removeIf(entry -> protectedPlayers.contains(entry.getKey()) || protectedPlayers.contains(entry.getValue().target)
                || protectedFloats.values().stream().anyMatch(link -> link.target.equals(entry.getValue().target)));
        exorcisms.keySet().removeAll(protectedPlayers);
        beams.putAll(protectedBeams);
        floats.putAll(protectedFloats);
        exorcisms.putAll(protectedAreas);
        // Wathe 的通用尸体快照逐世界恢复。为受保护的假死者补回本体未被回溯的镜头锚点。
        protectedCorpses.forEach((id, nbt) -> {
            if (server.getEntity(id) instanceof PlayerBodyEntity existing) {
                existing.readNbt(nbt.copy());
                WizardBodyComponent.setSealed(existing, true);
                return;
            }
            PlayerBodyEntity restored = WatheEntities.PLAYER_BODY.create(server);
            if (restored == null) return;
            restored.readNbt(nbt.copy());
            WizardBodyComponent.setSealed(restored, true);
            server.spawnEntity(restored);
        });
        clearProtected();
    }

    void clearProtected() {
        protectedPlayers = Set.of();
        protectedBeams.clear();
        protectedFloats.clear();
        protectedAreas.clear();
        protectedCorpses.clear();
    }

    void reset() {
        boolean before = hasMusic();
        clearProtected();
        beams.clear();
        floats.clear();
        exorcisms.clear();
        music.clear();
        if (before != hasMusic()) KEY.sync(world);
    }

    /** 回溯重建客户端特效缓存；由服务端当前实体 ID 重新识别尸体与拉伸两端。 */
    void resendVisuals(ServerWorld server) {
        for (ServerPlayerEntity viewer : server.getPlayers()) {
            ServerPlayNetworking.send(viewer, new WizardEffectPayload(Kind.RESET, 0, 0, 0, 0, Vec3d.ZERO, Vec3d.ZERO));
        }
        floats.forEach((id, link) -> {
            ServerPlayerEntity caster = findPlayer(server, id);
            ServerPlayerEntity target = findPlayer(server, link.target);
            if (caster != null && target != null) {
                ServerPlayNetworking.send(caster, floatEffect(caster, target.getId(), WizardConstants.FLOAT_DURATION - link.age));
            }
        });
        exorcisms.forEach((id, area) -> {
            ServerPlayerEntity caster = findPlayer(server, id);
            if (caster != null) sendArea(caster, area.age, WizardConstants.EXORCISE_DURATION - area.age);
        });
    }

    @Override public void writeSyncPacket(RegistryByteBuf buf, ServerPlayerEntity recipient) { buf.writeBoolean(hasMusic()); }

    @Override public void applySyncPacket(RegistryByteBuf buf) { clientMusic = buf.readBoolean(); }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        tag.put("music", writeIds(music));
        NbtList shots = new NbtList();
        beams.forEach((id, beam) -> {
            NbtCompound data = new NbtCompound();
            data.putUuid("id", id);
            data.putUuid("caster", beam.caster);
            putVec(data, "origin", beam.origin);
            putVec(data, "direction", beam.direction);
            data.put("wand", beam.wand.encode(registry));
            data.putDouble("distance", beam.travelled);
            data.putBoolean("debug", beam.debug);
            data.putBoolean("penalized", beam.penalized);
            data.put("hits", writeIds(beam.hits));
            shots.add(data);
        });
        tag.put("beams", shots);

        NbtList links = new NbtList();
        floats.forEach((id, link) -> {
            NbtCompound data = new NbtCompound();
            data.putUuid("caster", id);
            data.putUuid("target", link.target);
            data.putDouble("radius", link.radius);
            data.putInt("age", link.age);
            data.putInt("stuck", link.stuckTicks);
            links.add(data);
        });
        tag.put("floats", links);

        NbtList areas = new NbtList();
        exorcisms.forEach((id, area) -> {
            NbtCompound data = new NbtCompound();
            data.putUuid("caster", id);
            data.putInt("age", area.age);
            data.put("occupants", writeIds(area.occupants));
            areas.add(data);
        });
        tag.put("exorcisms", areas);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        music.clear();
        readIds(tag, "music", music);
        beams.clear();
        for (NbtElement element : tag.getList("beams", NbtElement.COMPOUND_TYPE)) {
            NbtCompound data = (NbtCompound) element;
            ItemStack wand = ItemStack.fromNbtOrEmpty(registry, data.getCompound("wand"));
            if (wand.isEmpty()) continue;
            Beam beam = new Beam(data.getUuid("caster"), getVec(data, "origin"), getVec(data, "direction"), wand, data.getBoolean("debug"));
            beam.travelled = data.getDouble("distance");
            beam.penalized = data.getBoolean("penalized");
            readIds(data, "hits", beam.hits);
            beams.put(data.getUuid("id"), beam);
        }
        floats.clear();
        for (NbtElement element : tag.getList("floats", NbtElement.COMPOUND_TYPE)) {
            NbtCompound data = (NbtCompound) element;
            FloatLink link = new FloatLink(data.getUuid("target"), data.getDouble("radius"));
            link.age = data.getInt("age");
            link.stuckTicks = data.getInt("stuck");
            floats.put(data.getUuid("caster"), link);
        }
        exorcisms.clear();
        for (NbtElement element : tag.getList("exorcisms", NbtElement.COMPOUND_TYPE)) {
            NbtCompound data = (NbtCompound) element;
            Exorcism area = new Exorcism();
            area.age = data.getInt("age");
            readIds(data, "occupants", area.occupants);
            exorcisms.put(data.getUuid("caster"), area);
        }
    }

    private static NbtList writeIds(Set<UUID> ids) {
        NbtList result = new NbtList();
        ids.forEach(id -> result.add(NbtHelper.fromUuid(id)));
        return result;
    }

    private static void readIds(NbtCompound tag, String key, Set<UUID> ids) {
        for (NbtElement element : tag.getList(key, NbtElement.INT_ARRAY_TYPE)) ids.add(NbtHelper.toUuid(element));
    }

    private static void putVec(NbtCompound tag, String key, Vec3d vec) {
        tag.putDouble(key + "_x", vec.x);
        tag.putDouble(key + "_y", vec.y);
        tag.putDouble(key + "_z", vec.z);
    }

    private static Vec3d getVec(NbtCompound tag, String key) {
        return new Vec3d(tag.getDouble(key + "_x"), tag.getDouble(key + "_y"), tag.getDouble(key + "_z"));
    }

    private static ServerPlayerEntity findPlayer(ServerWorld world, UUID playerId) {
        return world.getEntity(playerId) instanceof ServerPlayerEntity player ? player : null;
    }

    private record BeamHit(ServerPlayerEntity player, double distanceSquared) {}

    private static final class Beam {
        final UUID caster;
        final Vec3d origin;
        final Vec3d direction;
        final ItemStack wand;
        final boolean debug;
        final Set<UUID> hits = new HashSet<>();
        double travelled;
        boolean penalized;

        Beam(UUID caster, Vec3d origin, Vec3d direction, ItemStack wand, boolean debug) {
            this.caster = caster;
            this.origin = origin;
            this.direction = direction;
            this.wand = wand;
            this.debug = debug;
        }
    }

    private static final class FloatLink {
        final UUID target;
        final double radius;
        int age;
        int stuckTicks;

        FloatLink(UUID target, double radius) {
            this.target = target;
            this.radius = radius;
        }
    }

    private static final class Exorcism {
        Set<UUID> occupants = new HashSet<>();
        int age;
    }
}
