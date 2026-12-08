package org.agmas.noellesroles.client.roles.starstruck;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudContext;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.roles.starstruck.StarstruckPlayerComponent;

import java.util.stream.IntStream;

/**
 * 星界使者心情 HUD。
 */
public final class StarstruckMoodHud {
    private static final Identifier ABILITY_HAPPY = id("ability_happy");
    private static final Identifier ABILITY_MID = id("ability_mid");
    private static final Identifier ABILITY_DEPRESSIVE = id("ability_depressive");
    private static final Identifier HAPPY = id("happy");
    private static final Identifier MID = id("mid");
    private static final Identifier DEPRESSIVE = id("depressive");
    private static final int SPARKLE_FRAMES = 4;
    private static final Identifier[] SPARKLES = sparkleFrames("sparkles");
    private static final Identifier[] ABILITY_SPARKLES = sparkleFrames("ability_sparkles");
    // 原图集普通每帧 5 tick、能力每帧 2 tick。沿用对应时长，以渲染帧插值。
    private static final long NORMAL_FRAME_NS = 250_000_000L;
    private static final long ABILITY_FRAME_NS = 100_000_000L;

    private StarstruckMoodHud() {
    }

    public static void register() {
        MoodHudApi.registerRoleStyle(NoellesRoleRegistry.STARSTRUCK, MoodHudStyle
                .builder(StarstruckMoodHud::getMoodSprite)
                .arrows()
                .overlay(StarstruckMoodHud::renderSparkles)
                .barColor(context -> lerpColor(0x271BAD, 0x6156E6, context.moodRender()))
                .build());
    }

    private static Identifier id(String path) {
        return Identifier.of(NoellesRolesCore.MOD_ID, "hud/starstruck/" + path);
    }

    private static Identifier[] sparkleFrames(String name) {
        return IntStream.range(0, SPARKLE_FRAMES).mapToObj(frame -> id(name + "/frame_" + frame)).toArray(Identifier[]::new);
    }

    private static Identifier getMoodSprite(MoodHudContext context) {
        boolean abilityActive = StarstruckPlayerComponent.KEY.get(context.player()).ticks > 0;
        if (context.moodRender() < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) {
            return abilityActive ? ABILITY_DEPRESSIVE : DEPRESSIVE;
        }
        if (context.moodRender() < GameConstants.MID_MOOD_THRESHOLD) {
            return abilityActive ? ABILITY_MID : MID;
        }
        return abilityActive ? ABILITY_HAPPY : HAPPY;
    }

    private static void renderSparkles(MoodHudContext context) {
        boolean abilityActive = StarstruckPlayerComponent.KEY.get(context.player()).ticks > 0;
        if (!abilityActive && AbilityPlayerComponent.KEY.get(context.player()).cooldown != 0) {
            return;
        }
        Identifier[] sprites = abilityActive ? ABILITY_SPARKLES : SPARKLES;
        long frameNanos = abilityActive ? ABILITY_FRAME_NS : NORMAL_FRAME_NS;
        long phase = Math.floorMod(Util.getMeasuringTimeNano(), frameNanos * SPARKLE_FRAMES);
        int frame = (int) (phase / frameNanos);
        float blend = (phase % frameNanos) / (float) frameNanos;
        // 资源重载时由 GUI 图集将原帧表拆成独立精灵。两帧沿用图标层的纹理批次和逐顶点透明度，
        // 避免在正常 HUD 渲染中插入独立纹理裁剪与全局颜色切换。
        context.drawIconSprite(sprites[frame], 1f - blend);
        context.drawIconSprite(sprites[(frame + 1) % SPARKLE_FRAMES], blend);
    }

    private static int lerpColor(int from, int to, float delta) {
        delta = MathHelper.clamp(delta, 0.0F, 1.0F);
        int red = MathHelper.floor(MathHelper.lerp(delta, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int green = MathHelper.floor(MathHelper.lerp(delta, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int blue = MathHelper.floor(MathHelper.lerp(delta, from & 0xFF, to & 0xFF));
        return (red << 16) | (green << 8) | blue;
    }
}
