package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/**
 * 灵媒接受召唤前冻结的尸体透视色，只保存本机制的外观覆盖数据。
 *
 * <p>Wathe 自己的死亡时职业、验尸身份和阵营字段继续由原有快照保存。
 * 颜色保存在具体尸体的 CCA 中，掉线、区块重载及尸体时间回溯都能恢复。
 * 追踪该尸体的客户端均接收此轻量数据，方便观看者死亡后立即切换观察视角。</p>
 */
public final class MediumBodyColorComponent implements AutoSyncedComponent {
    public static final ComponentKey<MediumBodyColorComponent> KEY = ComponentRegistry.getOrCreate(
            NoellesRolesCore.id("medium_body_color"), MediumBodyColorComponent.class);

    private int savedColor = MediumConstants.UNSET_BODY_ROLE_COLOR;

    public MediumBodyColorComponent(PlayerBodyEntity body) {}

    public @Nullable Integer getSavedColor() {
        return savedColor == MediumConstants.UNSET_BODY_ROLE_COLOR ? null : savedColor;
    }

    /** 刷新保存值并返回变化标记，接受申请或回溯收束的调用方负责边界合并同步。 */
    boolean setSavedColor(int color) {
        int rgb = color & 0x00FFFFFF;
        if (savedColor == rgb) return false;
        savedColor = rgb;
        return true;
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        // CCA 会省略空组件，必须明确写入未保存标记，回溯到召唤前才能清掉未来覆盖。
        tag.putInt("summoned_role_color", savedColor);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        // 回溯到接受申请之前时，缺失字段必须清除未来时间线留下的覆盖。
        int color = tag.contains("summoned_role_color")
                ? tag.getInt("summoned_role_color") : MediumConstants.UNSET_BODY_ROLE_COLOR;
        savedColor = color < 0 ? MediumConstants.UNSET_BODY_ROLE_COLOR : color & 0x00FFFFFF;
    }
}
