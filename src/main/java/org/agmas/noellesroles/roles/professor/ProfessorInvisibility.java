package org.agmas.noellesroles.roles.professor;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 使用独立状态效果接入原版隐身，清理教授效果时保留原版药水和其他职业的隐身。 */
public final class ProfessorInvisibility {
    private static final RegistryEntry<StatusEffect> EFFECT = Registry.registerReference(
            Registries.STATUS_EFFECT, NoellesRolesCore.id("professor_invisibility"),
            new StatusEffect(StatusEffectCategory.BENEFICIAL, ProfessorConstants.INVISIBILITY_COLOR) {});

    private ProfessorInvisibility() {}

    public static void init() {
        // 在两端按 Fabric 初始化顺序显式装入状态效果注册表。
    }

    public static boolean hasEffect(LivingEntity entity) {
        return entity.hasStatusEffect(EFFECT);
    }

    static void setActive(ServerPlayerEntity player, boolean active) {
        if (active == hasEffect(player)) return;
        if (active) {
            // 剩余时长由可回溯的组件维护，原版状态只负责隐身表现和网络实体标记。
            player.addStatusEffect(new StatusEffectInstance(EFFECT, StatusEffectInstance.INFINITE, 0, true, false, false));
        } else {
            player.removeStatusEffect(EFFECT);
        }
    }
}
