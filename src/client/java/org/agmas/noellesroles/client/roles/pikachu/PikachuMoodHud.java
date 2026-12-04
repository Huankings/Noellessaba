package org.agmas.noellesroles.client.roles.pikachu;

import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudContext;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.pikachu.PikachuConstants;

public final class PikachuMoodHud {
    private static final Identifier HAPPY = NoellesRolesCore.id("hud/pikachu_mood_happy");
    private static final Identifier MID = NoellesRolesCore.id("hud/pikachu_mood_mid");
    private static final Identifier DEPRESSIVE = NoellesRolesCore.id("hud/pikachu_mood_depressive");
    private static final Identifier ARROW_UP = NoellesRolesCore.id("hud/pikachu_arrow_up");
    private static final Identifier ARROW_DOWN = NoellesRolesCore.id("hud/pikachu_arrow_down");

    private PikachuMoodHud() {}

    public static void register() {
        MoodHudApi.registerRoleStyle(NoellesRoleRegistry.PIKACHU, MoodHudStyle.builder(PikachuMoodHud::sprite)
                .arrows(ARROW_UP, ARROW_DOWN)
                .bar(PikachuMoodHud::renderBar)
                .build());
    }

    private static Identifier sprite(MoodHudContext context) {
        if (context.moodRender() < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) return DEPRESSIVE;
        return context.moodRender() < GameConstants.MID_MOOD_THRESHOLD ? MID : HAPPY;
    }

    private static void renderBar(MoodHudContext context, int width, float alpha) {
        if (width <= 0 || alpha <= 0) return;
        float mood = context.moodRender();
        // 复用 Wathe 的心情断点作为两个渐变区间的端点，宽度和淡入淡出仍由 Wathe 控制。
        int color;
        if (mood >= GameConstants.MID_MOOD_THRESHOLD) {
            float delta = MathHelper.getLerpProgress(mood, GameConstants.MID_MOOD_THRESHOLD, 1.0F);
            color = ColorHelper.Argb.lerp(MathHelper.clamp(delta, 0.0F, 1.0F),
                    PikachuConstants.MOOD_MID_COLOR, PikachuConstants.MOOD_HAPPY_COLOR);
        } else {
            float delta = MathHelper.getLerpProgress(mood, GameConstants.DEPRESSIVE_MOOD_THRESHOLD,
                    GameConstants.MID_MOOD_THRESHOLD);
            color = ColorHelper.Argb.lerp(MathHelper.clamp(delta, 0.0F, 1.0F),
                    PikachuConstants.MOOD_DEPRESSIVE_COLOR, PikachuConstants.MOOD_MID_COLOR);
        }
        context.drawContext().fill(0, 0, width, 1, color | ((int) (alpha * 255.0F) << 24));
    }
}
