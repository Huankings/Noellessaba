package org.agmas.noellesroles.roles.frisk;

import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;

/** 宽恕时刻的非致死球棒，避免继承普通球棒创造右键启动疯魔的行为，实际命中规则由职业 handler 处理。 */
public final class FriskForgiveBatItem extends Item {
    public FriskForgiveBatItem() {
        super(new Settings()
                .maxCount(FriskConstants.MAX_STACK)
                .attributeModifiers(AttributeModifiersComponent.builder()
                        .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                                new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID,
                                        FriskConstants.BAT_ATTACK_SPEED - FriskConstants.BASE_ATTACK_SPEED,
                                        EntityAttributeModifier.Operation.ADD_VALUE),
                                AttributeModifierSlot.MAINHAND)
                        .build()));
    }
}
