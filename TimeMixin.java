package com.aurora.visuals.mixin;

import com.aurora.visuals.Modules;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.Properties.class)
public class TimeMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void aurora$time(CallbackInfoReturnable<Long> cir) {
        if (Modules.time.enabled) {
            // 0 тиков в игре соответствует 6:00
            cir.setReturnValue((long) Math.floorMod((int) Modules.time.get("Час") - 6, 24) * 1000L);
        }
    }
}
