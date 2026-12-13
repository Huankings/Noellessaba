package org.agmas.noellesroles.client.roles.frisk;

import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.PsychoMoodHudStyle;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.frisk.FriskConstants;
import org.agmas.noellesroles.roles.frisk.FriskPlayerComponent;
import org.agmas.noellesroles.roles.frisk.FriskPsychoHandler;

/** 真实护盾始终能挡伤，完整图层额外读取短暂受击状态。 */
public final class FriskMoodHud {
    private static final Identifier BODY = NoellesRolesCore.id("hud/mood_forgive_frisk");
    private static final Identifier HIT = NoellesRolesCore.id("hud/mood_forgive_frisk_hit");
    private static final Identifier EYES = NoellesRolesCore.id("hud/mood_forgive_frisk_eyes");
    private static final PsychoMoodHudStyle STYLE = new PsychoMoodHudStyle(
            (context, psycho) -> FriskPlayerComponent.KEY.get(context.player()).hitVisible() ? HIT : BODY,
            (context, psycho) -> HIT,
            (context, psycho) -> EYES,
            (context, psycho) -> Text.translatable("psycho_mode.noellesroles.frisk.text"),
            (context, psycho) -> FriskConstants.ROLE_COLOR,
            (context, psycho) -> FriskConstants.ROLE_COLOR);

    private FriskMoodHud() {}
    public static void register() {
        MoodHudApi.registerPsychoStyle(NoellesRolesCore.id("mood/frisk"), FriskConstants.HUD_PRIORITY,
                (context, psycho) -> FriskPsychoHandler.PROFILE_ID.equals(psycho.getProfileId()) ? STYLE : null);
    }
}
