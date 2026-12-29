package com.aurora.visuals.mixin;

import com.aurora.visuals.Modules;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class AspectMixin {
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void aurora$aspect(CallbackInfoReturnable<Matrix4f> cir) {
        if (Modules.aspect.enabled) cir.getReturnValue().scaleLocal(Modules.aspect.get("Растяжение"), 1, 1);
    }
}
