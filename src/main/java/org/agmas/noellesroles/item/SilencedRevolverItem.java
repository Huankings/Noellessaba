package org.agmas.noellesroles.item;

import dev.doctor4t.wathe.item.RevolverItem;

/**
 * 无声左轮。
 *
 * <p>客户端仍直接复用 Wathe 左轮的射线、后坐和手部火花粒子，
 * 真正去掉枪声、接管掉枪逻辑的是 AssassinGunHandler 的 GunShotApi 服务端处理器。</p>
 */
public class SilencedRevolverItem extends RevolverItem {
    /** 无声左轮每次射击后的物品冷却，沿用 Wathe 的杀手左轮时长。 */
    public static final int COOLDOWN_TICKS = dev.doctor4t.wathe.game.GameConstants.REVOLVER_COOLDOWN_KILLER;

    public SilencedRevolverItem(Settings settings) {
        super(settings);
    }
}
