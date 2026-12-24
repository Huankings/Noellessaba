package org.agmas.noellesroles.client.roles.frisk;

import org.agmas.noellesroles.client.roles.exploiter.ExploiterMusicController;

import dev.doctor4t.ratatouille.client.util.ambience.AmbienceUtil;
import dev.doctor4t.ratatouille.client.util.ambience.BackgroundAmbience;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.NoellesRolesSounds;
import org.agmas.noellesroles.client.roles.wizard.WizardMusicController;
import org.agmas.noellesroles.packet.role.frisk.FriskForgiveC2S;
import org.agmas.noellesroles.packet.role.frisk.FriskRosterS2C;
import org.agmas.noellesroles.roles.frisk.FriskConstants;
import org.agmas.noellesroles.roles.frisk.FriskPlayerComponent;
import org.agmas.noellesroles.roles.outlaw.OutlawWorldComponent;
import java.util.List;
import java.util.UUID;

/** 头像缓存来自本局参赛记录，不能根据在线列表或死亡状态删减。 */
public final class FriskClient {
    private static List<FriskRosterS2C.Entry> roster = List.of();
    private FriskClient() {}

    public static void registerPackets() {
        ClientPlayNetworking.registerGlobalReceiver(FriskRosterS2C.ID,
                (packet, context) -> context.client().execute(() -> roster = packet.players()));
    }

    public static void registerMusic() {
        // Wathe 全局背景压制会同时静音其他疯魔。这里单独给宽恕曲加亡命优先条件，
        // 仍由 Wathe 扫描活跃 profile，并使用同一套环境音乐渐变，多个 Frisk 也只开一条音轨。
        var sound = NoellesRolesSounds.AMBIENT_HOPES_AND_DREAMS;
        AmbienceUtil.registerBackgroundAmbience(new BackgroundAmbience(sound,
                player -> !WizardMusicController.supersedes(MinecraftClient.getInstance())
                        && !ExploiterMusicController.supersedes(MinecraftClient.getInstance())
                        && !OutlawWorldComponent.KEY.get(player.getWorld()).hasActiveOutlaw()
                        && PsychoModeApi.shouldPlayBackgroundSound(player.getWorld(), sound),
                FriskConstants.MUSIC_FADE_TICKS));
    }

    public static void reset() { roster = List.of(); }
    public static List<FriskRosterS2C.Entry> roster() { return roster; }
    public static String name(UUID id) {
        for (var entry : roster) if (entry.id().equals(id)) return entry.name();
        return id.toString();
    }

    public static void select(UUID id) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || id.equals(player.getUuid()) || AbilityPlayerComponent.KEY.get(player).cooldown > 0
                || FriskPlayerComponent.KEY.get(player).target() != null) return;
        ClientPlayNetworking.send(new FriskForgiveC2S(id));
    }
}
