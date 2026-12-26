package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockMod;
import com.example.matchlock_mod.MatchlockModClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    // Đưa iron_sight [0, 11, 3.05] sau animation aim ([0, 1.35, 2.4] / [0.58°, 0, 0])
    // và GECKOLIB_Y_FIX (-0.51) về đúng tâm mắt (0.000, -0.005, -0.350)
    private static final float ADS_OFFSET_X = -0.46625f;
    private static final float ADS_OFFSET_Y =  0.17164f;
    private static final float ADS_OFFSET_Z =  0.33441f;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$hideSeparateOffhand(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        CallbackInfo ci
    ) {
        // Ẩn tay phụ rời khi tay chính đang cầm súng hỏa mai
        if (hand == Hand.OFF_HAND && player.getMainHandStack().isOf(MatchlockMod.MATCHLOCK_MUSKET)) {
            ci.cancel();
        }
    }

    @Inject(
        method = "renderFirstPersonItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            shift = At.Shift.BEFORE
        )
    )
    private void matchlockMod$alignIronSightToEye(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        CallbackInfo ci
    ) {
        if (!item.isOf(MatchlockMod.MATCHLOCK_MUSKET) || hand != Hand.MAIN_HAND) {
            return;
        }
        float t = MatchlockModClient.getSmoothAimProgress(tickDelta);
        if (t <= 0.001f) {
            return;
        }
        Arm arm = player.getMainArm();
        int side = (arm == Arm.RIGHT) ? 1 : -1;

        matrices.translate(
            side * ADS_OFFSET_X * t,
            (ADS_OFFSET_Y + equipProgress * 0.6f) * t,
            ADS_OFFSET_Z * t
        );
    }

    @Inject(
        method = "renderFirstPersonItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            shift = At.Shift.AFTER
        )
    )
    private void matchlockMod$renderTwoFirstPersonArms(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        CallbackInfo ci
    ) {
        if (!item.isOf(MatchlockMod.MATCHLOCK_MUSKET) || hand != Hand.MAIN_HAND) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntityRenderer playerRenderer =
            (PlayerEntityRenderer) client.getEntityRenderDispatcher().getRenderer(player);
        Arm arm = player.getMainArm();
        int side = (arm == Arm.RIGHT) ? 1 : -1;

        // Tay trước đỡ ốp lót gỗ (khớp locator left_hand [0, 8.5, -5.5])
        matrices.push();
        matrices.translate(side * -0.5180f, 0.0152f, -0.2493f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -56.0f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-78.0f));
        matrices.translate(side * -0.3125f, -0.125f, 0.0f);
        if (side > 0) {
            playerRenderer.renderLeftArm(matrices, vertexConsumers, light, player);
        } else {
            playerRenderer.renderRightArm(matrices, vertexConsumers, light, player);
        }
        matrices.pop();

        // Tay sau nắm cổ báng / cò súng (khớp locator right_hand [0, 7.8, 8.2])
        matrices.push();
        matrices.translate(side * 0.1400f, -0.0248f, 0.5769f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 22.0f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-78.0f));
        matrices.translate(side * 0.3125f, -0.125f, 0.0f);
        if (side > 0) {
            playerRenderer.renderRightArm(matrices, vertexConsumers, light, player);
        } else {
            playerRenderer.renderLeftArm(matrices, vertexConsumers, light, player);
        }
        matrices.pop();
    }
}
