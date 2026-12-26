package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockModClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    // 2.0f / 3.0f = 0.6667f -> zoom x1.5 so với trạng thái không ngắm
    private static final float AIM_FOV_MULTIPLIER = 2.0f / 3.0f;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void matchlockMod$applyAimZoom(
        Camera camera,
        float tickDelta,
        boolean changingFov,
        CallbackInfoReturnable<Double> cir
    ) {
        if (!changingFov) {
            return;
        }
        float aimProgress = MatchlockModClient.getSmoothAimProgress(tickDelta);
        if (aimProgress > 0.001f) {
            float mult = MathHelper.lerp(aimProgress, 1.0f, AIM_FOV_MULTIPLIER);
            cir.setReturnValue(cir.getReturnValueD() * mult);
        }
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$reduceBobWhileAiming(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (MatchlockModClient.getSmoothAimProgress(tickDelta) > 0.25f) {
            ci.cancel();
        }
    }
}
