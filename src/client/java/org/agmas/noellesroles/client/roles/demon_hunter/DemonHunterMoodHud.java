package org.agmas.noellesroles.client.roles.demon_hunter;

import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import dev.doctor4t.wathe.api.client.mood.PsychoMoodHudStyle;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterConstants;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterPsychoHandler;

/** 两段连续插值与时刻疯魔的专属心情外观。 */
public final class DemonHunterMoodHud {
    private static final Identifier HAPPY = hud("demon_hunter_mood_happy");
    private static final Identifier MID = hud("demon_hunter_mood_mid");
    private static final Identifier LOW = hud("demon_hunter_mood_depressive");
    private static final Identifier UP = hud("demon_hunter_arrow_up");
    private static final Identifier DOWN = hud("demon_hunter_arrow_down");
    private static final Identifier BODY = hud("mood_demon_hunting");
    private static final Identifier HIT = hud("mood_demon_hunting_hit");
    private static final Identifier EYES = hud("mood_demon_hunting_eyes");
    private static final PsychoMoodHudStyle MOMENT = new PsychoMoodHudStyle(
            (context, psycho) -> BODY, (context, psycho) -> HIT, (context, psycho) -> EYES,
            (context, psycho) -> Text.translatable("psycho_mode.noellesroles.demon_hunter.text"),
            (context, psycho) -> DemonHunterConstants.PSYCHO_TEXT,
            (context, psycho) -> DemonHunterConstants.PSYCHO_BAR);

    private DemonHunterMoodHud() {
    }

    public static void register() {
        MoodHudApi.registerRoleStyle(NoellesRoleRegistry.DEMON_HUNTER,
                MoodHudStyle.builder(context -> sprite(context.moodRender())).arrows(UP, DOWN)
                        .bar((context, width, alpha) -> {
                            if (width > 0 && alpha > 0.0F) {
                                int color = barColor(context.moodRender()) | ((int) (alpha * 255.0F) << 24);
                                context.drawContext().fill(0, 0, width, 1, color);
                            }
                        }).build());
        MoodHudApi.registerPsychoStyle(NoellesRolesCore.id("mood/demon_hunting"), MoodHudApi.DEFAULT_PRIORITY,
                (context, psycho) -> DemonHunterPsychoHandler.PROFILE_ID.equals(psycho.getProfileId()) ? MOMENT : null);
    }

    private static Identifier hud(String name) {
        return NoellesRolesCore.id("hud/" + name);
    }

    private static Identifier sprite(float mood) {
        if (mood < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) return LOW;
        return mood < GameConstants.MID_MOOD_THRESHOLD ? MID : HAPPY;
    }

    private static int barColor(float mood) {
        float middle = GameConstants.MID_MOOD_THRESHOLD;
        float low = GameConstants.DEPRESSIVE_MOOD_THRESHOLD;
        if (mood >= middle) return lerp(DemonHunterConstants.MOOD_MID, DemonHunterConstants.MOOD_HAPPY, (mood - middle) / (1 - middle));
        return lerp(DemonHunterConstants.MOOD_LOW, DemonHunterConstants.MOOD_MID, (mood - low) / (middle - low));
    }

    private static int lerp(int from, int to, float progress) {
        float fraction = MathHelper.clamp(progress, 0, 1);
        int red = (int) MathHelper.lerp(fraction, (from >> 16) & 255, (to >> 16) & 255);
        int green = (int) MathHelper.lerp(fraction, (from >> 8) & 255, (to >> 8) & 255);
        int blue = (int) MathHelper.lerp(fraction, from & 255, to & 255);
        return (red << 16) | (green << 8) | blue;
    }
}
