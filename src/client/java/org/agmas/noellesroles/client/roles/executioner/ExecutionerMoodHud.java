package org.agmas.noellesroles.client.roles.executioner;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudContext;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.WatheClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.stream.IntStream;

public final class ExecutionerMoodHud {
    /**
     * 仇杀客成功转杀手后，burn 动态图标显示 1 秒。
     *
     * <p>保留 20 tick 的时长配置单位，换算为渲染时钟上的 1 秒播放窗口。</p>
     */
    public static final int BURN_ICON_TICKS = 20;
    private static final long BURN_DURATION_NANOS = BURN_ICON_TICKS * 50_000_000L;
    private static final int BURN_STYLE_PRIORITY = 10_000;
    private static final int BURN_FRAME_COUNT = 7;

    private static final Identifier EXECUTIONER_MOOD = Identifier.of(NoellesRolesCore.MOD_ID, "hud/mood_executioner");
    private static final Identifier[] BURN_SPRITES = IntStream.range(0, BURN_FRAME_COUNT)
            .mapToObj(frame -> NoellesRolesCore.id("hud/mood_executioner_burn/frame_" + frame)).toArray(Identifier[]::new);
    private static final MoodHudStyle EXECUTIONER_STYLE = MoodHudStyle
            .builder(EXECUTIONER_MOOD)
            .barColor(NoellesRoleRegistry.EXECUTIONER.color())
            .build();
    private static final MoodHudStyle BURN_STYLE = MoodHudStyle
            .builder(context -> null)
            .icon(ExecutionerMoodHud::renderBurnIcon)
            // 转职动画期间仍使用新职业的条色，由 Wathe 统一设置宽度和透明度。
            .barColor(context -> context.role() == null ? NoellesRoleRegistry.EXECUTIONER.color() : context.role().color())
            .build();

    private static Role previousRole = null;
    private static long burnStartedNanos;

    private ExecutionerMoodHud() {
    }

    public static void register() {
        MoodHudApi.registerRoleStyle(NoellesRoleRegistry.EXECUTIONER, EXECUTIONER_STYLE);
        MoodHudApi.registerMoodProvider(
                Identifier.of(NoellesRolesCore.MOD_ID, "mood/executioner_burn"),
                BURN_STYLE_PRIORITY,
                context -> elapsedBurnNanos() < BURN_DURATION_NANOS ? BURN_STYLE : null
        );

        ClientTickEvents.END_CLIENT_TICK.register(ExecutionerMoodHud::tickBurnState);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> reset());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
    }

    private static void tickBurnState(MinecraftClient client) {
        PlayerEntity player = client.player;
        if (player == null || client.world == null) {
            reset();
            return;
        }

        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.getWorld());
        Role currentRole = gameWorld.getRole(player);
        if (!gameWorld.isRunning() || !WatheClient.isPlayerAliveAndInSurvival()) {
            previousRole = currentRole;
            burnStartedNanos = 0L;
            return;
        }

        /*
         * Executioner 成功后服务端会直接把玩家 role 改成随机杀手职业，
         * 所以不能靠“当前仍是 Executioner”来判断 burn 图标。
         * 这里检测“上一 tick 是 Executioner、这一 tick 已经不是”的转职边沿，
         * 角色同步仍走客户端 tick，转职后仅记录一次起始时间，帧选择交给 HUD 渲染。
         */
        boolean justBecameKiller = previousRole == NoellesRoleRegistry.EXECUTIONER
                && currentRole != null
                && currentRole != NoellesRoleRegistry.EXECUTIONER
                && currentRole.canUseKiller();
        previousRole = currentRole;

        if (justBecameKiller) {
            burnStartedNanos = Util.getMeasuringTimeNano();
        }
    }

    private static long elapsedBurnNanos() {
        return burnStartedNanos == 0L ? Long.MAX_VALUE : Util.getMeasuringTimeNano() - burnStartedNanos;
    }

    private static void renderBurnIcon(MoodHudContext context) {
        // 七帧在加载 GUI 图集时拆开。保留原始画幅，按已经过的时间只播放一轮，不使用图集的循环计时。
        long elapsed = Math.min(BURN_DURATION_NANOS, elapsedBurnNanos());
        int frame = Math.min(BURN_FRAME_COUNT - 1, (int) (elapsed * BURN_FRAME_COUNT / BURN_DURATION_NANOS));
        context.drawIconSprite(BURN_SPRITES[frame], 1f);
    }

    public static void reset() {
        previousRole = null;
        burnStartedNanos = 0L;
    }
}
