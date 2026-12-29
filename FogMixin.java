package com.aurora.visuals.mixin;

import com.aurora.visuals.Module;
import com.aurora.visuals.Modules;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Fog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BackgroundRenderer.class)
public class FogMixin {
    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void aurora$fog(CallbackInfoReturnable<Fog> cir) {
        Module m = Modules.fog;
        if (!m.enabled) return;
        Fog f = cir.getReturnValue();
        float k = m.get("Дальность");
        int color = m.getColor();
        cir.setReturnValue(new Fog(f.start() * k, f.end() * k, f.shape(),
                (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, f.alpha()));
    }
}
