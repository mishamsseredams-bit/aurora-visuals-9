package com.aurora.visuals.mixin;

import com.aurora.visuals.Module;
import com.aurora.visuals.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void aurora$before(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
            float swing, ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider vc,
            int light, CallbackInfo ci) {
        matrices.push();
        Module t = Modules.totem;
        if (t.enabled && item.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) {
            int dir = hand == Hand.MAIN_HAND ? 1 : -1;
            float ax = 0.56f * dir, ay = -0.52f, az = -0.72f, k = t.get("Размер");
            matrices.translate(t.get("X") * dir + ax, t.get("Y") + ay, az);
            matrices.scale(k, k, k);
            matrices.translate(-ax, -ay, -az);
        }
        Module m = Modules.viewModel;
        if (!m.enabled || item.isEmpty()) return;
        int side = hand == Hand.MAIN_HAND ? 1 : -1;
        matrices.translate(m.get("X") * side, m.get("Y"), m.get("Z"));
        float px = 0.56f * side, py = -0.52f, pz = -0.72f;
        matrices.translate(px, py, pz);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(m.get("Поворот") * side));
        float s = m.get("Размер");
        matrices.scale(s, s, s);
        matrices.translate(-px, -py, -pz);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void aurora$after(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
            float swing, ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider vc,
            int light, CallbackInfo ci) {
        matrices.pop();
    }

    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true)
    private void aurora$swing(MatrixStack matrices, Arm arm, float progress, CallbackInfo ci) {
        Module m = Modules.swing;
        int style = (int) m.get("Стиль");
        if (!m.enabled || style == 0) return;
        int side = arm == Arm.RIGHT ? 1 : -1;
        float k = m.get("Сила");
        float wave = MathHelper.sin(MathHelper.sqrt(progress) * (float) Math.PI) * k;
        switch (style) {
            case 1 -> {
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * wave * 25));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-wave * 90));
            }
            case 2 -> {
                matrices.translate(0, 0, -wave * 0.6f);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-wave * 30));
            }
            case 3 -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-progress * 360));
            default -> {
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * wave * 35));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-wave * 40));
            }
        }
        ci.cancel();
    }
}
