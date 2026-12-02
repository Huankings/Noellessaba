package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/** 标记实际的假死尸体。其它死亡留下的同 UUID 玩家尸体不会连带被封锁。 */
public final class WizardBodyComponent implements AutoSyncedComponent {
    public static final ComponentKey<WizardBodyComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("wizard_body"), WizardBodyComponent.class);

    private boolean sealed;

    public static boolean isSealed(PlayerBodyEntity body) { return KEY.get(body).sealed; }

    static void setSealed(PlayerBodyEntity body, boolean sealed) {
        KEY.get(body).sealed = sealed;
        // 生成前写入的值会在首次追踪时发出，现有尸体解封需要主动同步。
        if (body.getWorld().getEntityById(body.getId()) == body) KEY.sync(body);
    }

    @Override public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        sealed = tag.getBoolean("sealed");
    }

    @Override public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        tag.putBoolean("sealed", sealed);
    }
}
