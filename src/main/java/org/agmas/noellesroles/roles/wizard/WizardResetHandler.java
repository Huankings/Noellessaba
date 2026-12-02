package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.event.GameEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.harpymodloader.events.ResetPlayerEvent;

public final class WizardResetHandler {
    private WizardResetHandler() {}

    public static void init() {
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(world -> {
            // 先保留仍存活者的曲目供 Wathe 结算淡出，再还原尸镜和存活授权，供结算快照读取。
            WizardWorldComponent.KEY.get(world).preserveMusicForRoundEnd(world);
            WizardMoment.resetWorld(world);
        });
        GameEvents.BEFORE_GAME_STOP.register(WizardMoment::resetWorld);
        GameEvents.ON_FINISH_FINALIZE.register((world, game) -> WizardWorldComponent.KEY.get(world).finishRoundMusic());
        GameEvents.ON_BEGIN_INITIALIZE.register((world, game) -> {
            WizardWorldComponent.KEY.get(world).finishRoundMusic();
            WizardMoment.resetWorld(world);
        });
        ResetPlayerEvent.EVENT.register(player -> {
            if (player instanceof ServerPlayerEntity serverPlayer) WizardMoment.resetPlayer(serverPlayer);
        });
    }
}
