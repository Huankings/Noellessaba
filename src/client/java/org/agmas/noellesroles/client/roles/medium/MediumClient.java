package org.agmas.noellesroles.client.roles.medium;

import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.api.client.appearance.PlayerAppearanceApi;
import dev.doctor4t.wathe.api.client.gui.RoleNameHudApi;
import dev.doctor4t.wathe.api.client.input.ClientInputApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionResult;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.world.World;
import org.agmas.noellesroles.client.input.NoellesClientKeybindings;
import org.agmas.noellesroles.packet.role.medium.*;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.medium.MediumConstants;
import org.agmas.noellesroles.roles.medium.MediumPhase;
import java.util.*;

/** 客户端只缓存服务端公布的阶段、个人名单和必要的外观映射。 */
public final class MediumClient {
    private static final Map<UUID, MediumAppearanceS2C> APPEARANCES = new HashMap<>();
    // 包含刚结束的会话，允许 IDLE 后紧随的回归包，并拒绝上一轮配对的迟到姿态。
    private static final Map<UUID, UUID> LAST_SESSIONS = new HashMap<>();
    private static World cachedWorld;
    private static MediumStateS2C state;
    private static List<MediumRosterS2C.Entry> roster = List.of();
    private static long untilMillis;
    private MediumClient() {}

    public static void registerPackets() {
        ClientPlayNetworking.registerGlobalReceiver(MediumRosterS2C.ID, (packet, context) -> context.client().execute(() -> {
            ensureWorld(context.client());
            roster = packet.players();
        }));
        ClientPlayNetworking.registerGlobalReceiver(MediumAppearanceS2C.ID, (packet, context) -> context.client().execute(() -> {
            ensureWorld(context.client());
            LAST_SESSIONS.put(packet.medium(), packet.session());
            LAST_SESSIONS.put(packet.soul(), packet.session());
            MediumPoseClientHandler.forget(packet.medium(), packet.soul());
            if (packet.phase().attached()) APPEARANCES.put(packet.soul(), packet);
            else APPEARANCES.remove(packet.soul());
        }));
        ClientPlayNetworking.registerGlobalReceiver(MediumPoseS2C.ID,
                (packet, context) -> context.client().execute(() -> MediumPoseClientHandler.receive(context.client(), packet)));
        ClientPlayNetworking.registerGlobalReceiver(MediumStateS2C.ID, (packet, context) -> context.client().execute(() -> {
            ensureWorld(context.client());
            boolean takeover = packet.phase() == MediumPhase.POSSESSED && (state == null || state.phase() != MediumPhase.POSSESSED);
            state = packet;
            untilMillis = Util.getMeasuringTimeMs() + packet.ticks() * 1000L / MediumConstants.TICKS_PER_SECOND;
            if (takeover && context.client().player != null) {
                Text text = packet.medium()
                        ? Text.translatable("message.noellesroles.medium.taken_over", packet.otherName(), keyName())
                        : Text.translatable("message.noellesroles.medium.control_body", packet.otherName());
                context.client().player.sendMessage(text.copy().withColor(MediumConstants.ROLE_COLOR), true);
            }
        }));
    }

    public static void registerRules() {
        PlayerParticipationApi.register(new PlayerParticipationApi.Rule() {
            @Override public Role effectiveRole(World world, UUID player, Role assigned) {
                return world.isClient && APPEARANCES.containsKey(player) ? WatheRoles.CIVILIAN : assigned;
            }
            @Override public boolean canUseShop(PlayerEntity player) {
                return !player.getWorld().isClient || (!APPEARANCES.containsKey(player.getUuid()) && !watching(player));
            }
        });
        int priority = MediumConstants.CLIENT_RULE_PRIORITY;
        // 镜像心情由服务端定期复制控制者的值，客户端不应额外预测一遍掉落，也不需要复制身体效果。
        PlayerMoodReductionApi.registerRule(NoellesRolesCore.id("mood_reduction/medium_mirror_client"), priority,
                context -> context.cause() == MoodReductionCause.TASK_DRAIN
                        && context.player().getWorld().isClient() && watching(context.player())
                        ? MoodReductionResult.SKIP : MoodReductionResult.PASS);
        PlayerAppearanceApi.registerPlayerSkin(NoellesRolesCore.id("medium_skin"), priority, player -> {
            UUID id = disguise(player);
            return id == null ? null : PlayerAppearanceApi.resolveOriginalSkinTextures(id, true);
        });
        RoleNameHudApi.registerName(NoellesRolesCore.id("medium_name"), priority, (viewer, target, original) -> name(target));
        RoleNameHudApi.registerEntityName(NoellesRolesCore.id("medium_entity_name"), priority,
                (viewer, target) -> target instanceof PlayerEntity player ? name(player) : null);
        RoleNameHudApi.registerHudVisibility(NoellesRolesCore.id("medium_watcher_hud"), priority,
                player -> watching(player) ? RoleNameHudApi.VisibilityResult.HIDE : RoleNameHudApi.VisibilityResult.PASS);
        TargetVisibilityApi.registerPlayerRule(NoellesRolesCore.id("medium_watcher_client"), priority, context ->
                context.target().getWorld().isClient && (watching(context.target())
                        || (watching(context.viewer()) && context.action() != TargetVisibilityApi.Action.RENDER))
                        ? TargetVisibilityApi.Decision.DENY : TargetVisibilityApi.Decision.PASS);
    }

    public static void registerInput() {
        // 旁观者的操作不得脱离锁定相机。按键与鼠标两类绑定都经最终动作过滤。
        ClientInputApi.registerActionRule(NoellesRolesCore.id("medium_watcher_actions"), MediumConstants.CLIENT_RULE_PRIORITY,
                context -> watching(context.client().player) ? ClientInputApi.ActionResult.block() : ClientInputApi.ActionResult.pass());
        ClientInputApi.registerMouseScrollRule(NoellesRolesCore.id("medium_watcher_scroll"), MediumConstants.CLIENT_RULE_PRIORITY,
                context -> watching(context.client().player) ? ClientInputApi.Decision.BLOCK : ClientInputApi.Decision.PASS);
    }

    public static boolean ability(MinecraftClient client) {
        if (client.player == null) return false;
        boolean medium = GameWorldComponent.KEY.get(client.player.getWorld()).isRole(client.player, NoellesRoleRegistry.MEDIUM);
        if (!medium && (state == null || state.session() == null)) return false;
        if (client.currentScreen == null && ClientPlayNetworking.canSend(MediumActionC2S.ID)) {
            ClientPlayNetworking.send(new MediumActionC2S(null, state == null ? null : state.session()));
        }
        return true;
    }

    public static void select(UUID player) {
        if (ClientPlayNetworking.canSend(MediumActionC2S.ID)) ClientPlayNetworking.send(new MediumActionC2S(player, null));
    }

    public static Text keyName() {
        var bind = NoellesClientKeybindings.getAbilityBind();
        return bind == null ? Text.translatable("key.keyboard.g") : bind.getBoundKeyLocalizedText();
    }

    private static UUID disguise(PlayerEntity player) {
        MediumAppearanceS2C appearance = APPEARANCES.get(player.getUuid());
        return appearance != null && appearance.phase() == MediumPhase.POSSESSED ? appearance.medium() : null;
    }

    private static Text name(PlayerEntity player) {
        UUID id = disguise(player);
        if (id == null) return null;
        String name = PlayerAppearanceApi.resolveOriginalPlayerName(id);
        return name == null ? null : Text.literal(name);
    }

    public static boolean watching(PlayerEntity player) {
        if (player == null) return false;
        MediumAppearanceS2C appearance = APPEARANCES.get(player.getUuid());
        if (appearance != null && appearance.phase() == MediumPhase.TRANSITION) return true;
        return APPEARANCES.values().stream().anyMatch(value -> value.phase() == MediumPhase.POSSESSED && value.medium().equals(player.getUuid()));
    }

    static MediumStateS2C state() { return state; }
    /** 所有观察者显示规则共用服务端配对，只在当前活动对局的接管阶段返回。 */
    static MediumAppearanceS2C possession(UUID target) {
        var world = MinecraftClient.getInstance().world;
        if (world == null || GameWorldComponent.KEY.get(world).getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return null;
        var appearance = APPEARANCES.get(target);
        return appearance != null && appearance.phase() == MediumPhase.POSSESSED ? appearance : null;
    }

    static Collection<MediumAppearanceS2C> appearances() { return APPEARANCES.values(); }
    static boolean matchesSession(UUID player, UUID session) { return session.equals(LAST_SESSIONS.get(player)); }

    /** 世界切换时清理上一世界的配对、HUD 和延迟姿态，再接收新世界的数据。 */
    static void ensureWorld(MinecraftClient client) {
        if (cachedWorld == client.world) return;
        reset();
        cachedWorld = client.world;
    }

    public static List<MediumRosterS2C.Entry> roster() { return roster; }
    public static UUID selected() { return state == null ? null : state.selection(); }
    public static Text selectedName() {
        return selected() == null ? Text.translatable("hud.noellesroles.medium.unselected") : Text.literal(state.selectedName());
    }
    static int seconds() { return (int) Math.max(0L, (untilMillis - Util.getMeasuringTimeMs() + 999L) / 1000L); }

    public static void reset() {
        APPEARANCES.clear();
        LAST_SESSIONS.clear();
        MediumPoseClientHandler.reset();
        cachedWorld = null;
        state = null;
        roster = List.of();
        untilMillis = 0;
    }
}
