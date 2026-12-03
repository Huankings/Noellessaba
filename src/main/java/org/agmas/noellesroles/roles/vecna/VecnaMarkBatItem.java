package org.agmas.noellesroles.roles.vecna;

import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;

/** 颠倒疯魔使用的标记球棒，实际命中规则由职业 handler 处理。 */
public final class VecnaMarkBatItem extends Item {
    public VecnaMarkBatItem() {
        super(new Settings()
                .maxCount(VecnaConstants.MARK_BAT_MAX_COUNT)
                .attributeModifiers(AttributeModifiersComponent.builder()
                        .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                                new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID,
                                        VecnaConstants.MARK_BAT_ATTACK_SPEED - VecnaConstants.PLAYER_BASE_ATTACK_SPEED,
                                        EntityAttributeModifier.Operation.ADD_VALUE),
                                AttributeModifierSlot.MAINHAND)
                        .build()));
    }
}
