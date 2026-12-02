package org.agmas.noellesroles.client.roles.wizard;

import dev.doctor4t.wathe.api.client.psycho.PsychoModeClientApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.random.Random;
import org.agmas.noellesroles.NoellesRolesSounds;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.wizard.WizardWorldComponent;

import java.util.List;

/** 绝境音乐只占用客户端的时刻曲优先级。其它职业状态仍由原服务端代码推进。 */
public final class WizardMusicController {
    private static final List<net.minecraft.sound.SoundEvent> SUPPRESSED_TRACKS = List.of(
            NoellesRolesSounds.AMBIENT_RESURRECTED_OUTLAW, NoellesRolesSounds.AMBIENT_LICENSED_VILLAIN,
            NoellesRolesSounds.AMBIENT_SHADOW_JESTER_KING, NoellesRolesSounds.AMBIENT_SHADOW_JESTER_QUEEN,
            NoellesRolesSounds.AMBIENT_KILLER_QUEEN, NoellesRolesSounds.AMBIENT_MYERS,
            NoellesRolesSounds.AMBIENT_JASON_ABILITY, NoellesRolesSounds.AMBIENT_JASON_ABILITY_LAST,
            NoellesRolesSounds.AMBIENT_JASON_ABILITY_END);
    private static WizardLoop loop;

    private WizardMusicController() {}

    public static void register() {
        PsychoModeClientApi.registerBackgroundSuppression(NoellesRolesCore.id("wizard/moment_music"),
                viewer -> WizardWorldComponent.KEY.get(viewer.getWorld()).hasMusic());
    }

    public static boolean supersedes(MinecraftClient client) {
        return client != null && client.world != null && WizardWorldComponent.KEY.get(client.world).hasMusic();
    }

    public static void tick(MinecraftClient client) {
        if (!supersedes(client)) {
            reset(client);
            return;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(client.world);
        if (game.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) {
            // Wathe 已逐 tick 淡出 MASTER 音量。保留现有循环直到黑场，期间不重新启动曲目。
            if (game.getGameStatus() != GameWorldComponent.GameStatus.STOPPING || game.getFade() >= GameConstants.FADE_TIME) {
                reset(client);
            }
            return;
        }
        if (loop == null || loop.isDone() || !client.getSoundManager().isPlaying(loop)) {
            for (var event : SUPPRESSED_TRACKS) {
                client.getSoundManager().stopSounds(Registries.SOUND_EVENT.getId(event), SoundCategory.MASTER);
            }
            loop = new WizardLoop();
            client.getSoundManager().play(loop);
        }
    }

    public static void reset(MinecraftClient client) {
        if (client != null && loop != null) client.getSoundManager().stop(loop);
        loop = null;
    }

    private static final class WizardLoop extends MovingSoundInstance {
        /** 在全场 MASTER 频道播放，音量遵循整个整合的时刻曲约定。 */
        private static final float MUSIC_VOLUME = 0.40F;

        WizardLoop() {
            super(NoellesRolesSounds.AMBIENT_WIZARD, SoundCategory.MASTER, Random.create());
            relative = true;
            attenuationType = SoundInstance.AttenuationType.NONE;
            repeat = true;
            repeatDelay = 0;
            volume = MUSIC_VOLUME;
        }

        @Override public void tick() {}
    }
}
