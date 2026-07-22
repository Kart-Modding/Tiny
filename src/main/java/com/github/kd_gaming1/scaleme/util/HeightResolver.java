package com.github.kd_gaming1.scaleme.util;

import com.github.kd_gaming1.scaleme.config.HeightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

public final class HeightResolver {
    private HeightResolver() {}

    public record Result(float height, boolean dwarf) {
        public static final Result NONE = new Result(HeightConfig.DEFAULT_HEIGHT, false);
    }

    public static Result resolve(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return Result.NONE;

        if (entityId == mc.player.getId()) {
            return new Result(HeightConfig.ownHeight, HeightConfig.ownDwarf);
        }

        Entity entity = mc.level.getEntity(entityId);
        if (entity instanceof AbstractClientPlayer player) {
            var uuid = player.getGameProfile().id();
            return new Result(HeightConfig.heightFor(uuid), HeightConfig.dwarfFor(uuid));
        }

        return Result.NONE;
    }
}
