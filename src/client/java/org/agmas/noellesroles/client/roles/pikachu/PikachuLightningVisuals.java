package org.agmas.noellesroles.client.roles.pikachu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.packet.role.pikachu.PikachuLightningS2C;
import org.agmas.noellesroles.roles.pikachu.PikachuConstants;

public final class PikachuLightningVisuals {
    private static int nextId = PikachuConstants.FIRST_CLIENT_LIGHTNING_ID;

    private PikachuLightningVisuals() {}

    public static void receive(MinecraftClient client, PikachuLightningS2C payload) {
        ClientWorld world = client.world;
        if (world == null) return;
        for (Vec3d position : payload.positions()) {
            LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world);
            if (lightning == null) continue;
            // 原版客户端实体负责闪光与雷声，并在短暂的播放时间后自行移除。
            lightning.setCosmetic(true);
            lightning.setId(nextId++);
            lightning.setPosition(position);
            world.addEntity(lightning);
        }
    }
}
