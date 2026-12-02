package org.agmas.noellesroles.client.roles.wizard;

import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudContext;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

public final class WizardMoodHud {
    private static final Identifier HAPPY = NoellesRolesCore.id("hud/wizard_mood_happy");
    private static final Identifier MID = NoellesRolesCore.id("hud/wizard_mood_mid");
    private static final Identifier DEPRESSIVE = NoellesRolesCore.id("hud/wizard_mood_depressive");
    /** 满心情的粉紫色。 */
    private static final int HAPPY_COLOR = 0xC864C8;
    /** Wathe 中等阈值处的青色。 */
    private static final int MID_COLOR = 0x46C8C8;
    /** Wathe 低落阈值处和更低时的绿色。 */
    private static final int DEPRESSIVE_COLOR = 0x46C850;

    private WizardMoodHud() {}

    public static void register() {
        MoodHudApi.registerRoleStyle(NoellesRoleRegistry.WIZARD, MoodHudStyle.builder(WizardMoodHud::sprite)
                .arrows(NoellesRolesCore.id("hud/wizard_arrow_up"), NoellesRolesCore.id("hud/wizard_arrow_down"))
                .bar(WizardMoodHud::renderBar).build());
    }

    private static Identifier sprite(MoodHudContext context) {
        float mood = context.moodRender();
        if (mood < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) return DEPRESSIVE;
        return mood < GameConstants.MID_MOOD_THRESHOLD ? MID : HAPPY;
    }

    private static void renderBar(MoodHudContext context, int width, float alpha) {
        if (width <= 0 || alpha <= 0.0F) return;
        float mood = context.moodRender();
        float mid = GameConstants.MID_MOOD_THRESHOLD;
        float low = GameConstants.DEPRESSIVE_MOOD_THRESHOLD;
        // 同追忆者一样以 Wathe 阈值作插值端点，纹理换段时颜色不会跳变。
        int rgb = mood >= mid ? interpolate(MID_COLOR, HAPPY_COLOR, (mood - mid) / (1.0F - mid))
                : interpolate(DEPRESSIVE_COLOR, MID_COLOR, (mood - low) / (mid - low));
        context.drawContext().fill(0, 0, width, 1, ((int) (alpha * 255) << 24) | rgb);
    }

    private static int interpolate(int a, int b, float progress) {
        float t = MathHelper.clamp(progress, 0.0F, 1.0F);
        int red = MathHelper.floor(MathHelper.lerp(t, a >> 16 & 255, b >> 16 & 255));
        int green = MathHelper.floor(MathHelper.lerp(t, a >> 8 & 255, b >> 8 & 255));
        int blue = MathHelper.floor(MathHelper.lerp(t, a & 255, b & 255));
        return red << 16 | green << 8 | blue;
    }
}
