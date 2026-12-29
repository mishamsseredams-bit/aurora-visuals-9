package com.aurora.visuals.mixin;

import com.aurora.visuals.Modules;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public class SkyMixin {
    @Inject(method = "getSkyColor", at = @At("HEAD"), cancellable = true)
    private void aurora$sky(Vec3d pos, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (Modules.sky.enabled) cir.setReturnValue(Modules.sky.getColor());
    }

    @Inject(method = "getCloudsColor", at = @At("HEAD"), cancellable = true)
    private void aurora$clouds(float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (Modules.sky.enabled) cir.setReturnValue(Modules.sky.getColor());
    }
}
