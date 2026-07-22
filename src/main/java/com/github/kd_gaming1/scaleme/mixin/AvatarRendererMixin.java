package com.github.kd_gaming1.scaleme.mixin;

import com.github.kd_gaming1.scaleme.util.HeightResolver;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {

    @Inject(method = "scale*", at = @At("TAIL"))
    private void scaleme$onScale(AvatarRenderState state, PoseStack poseStack, CallbackInfo ci) {
        HeightResolver.Result result = HeightResolver.resolve(state.id);
        if (result.height() == 1f) return;

        if (result.dwarf()) {
            poseStack.scale(1f, result.height(), 1f);
        } else {
            poseStack.scale(result.height(), result.height(), result.height());
        }
    }

    @Inject(method = "extractRenderState*", at = @At("TAIL"))
    private void scaleme$adjustNameTagAttachment(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
        if (state.nameTagAttachment == null) return;

        HeightResolver.Result result = HeightResolver.resolve(state.id);
        if (result.height() == 1f) return;

        double y = state.nameTagAttachment.y;
        state.nameTagAttachment = new Vec3(state.nameTagAttachment.x, y * result.height(), state.nameTagAttachment.z);
    }
}
