package com.github.kd_gaming1.scaleme.mixin;

import com.github.kd_gaming1.scaleme.config.HeightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "getEyeHeight()F", at = @At("RETURN"), cancellable = true)
    private void scaleme$scaleEyeHeight(CallbackInfoReturnable<Float> cir) {
        if ((Entity) (Object) this != Minecraft.getInstance().player) return;
        if (HeightConfig.ownHeight == 1f) return;

        cir.setReturnValue(cir.getReturnValue() * HeightConfig.ownHeight);
    }
}
