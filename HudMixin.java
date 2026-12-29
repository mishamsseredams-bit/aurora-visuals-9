package com.aurora.visuals.mixin;

import com.aurora.visuals.Modules;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class HudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void aurora$crosshair(CallbackInfo ci) {
        if (Modules.crosshair.enabled) ci.cancel();
    }

    @Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void aurora$scoreboard(CallbackInfo ci) {
        if (Modules.scoreboard.enabled) ci.cancel();
    }

    @Inject(method = {"renderOverlay", "renderSpyglassOverlay"}, at = @At("HEAD"), cancellable = true)
    private void aurora$overlay(CallbackInfo ci) {
        if (Modules.overlays.enabled) ci.cancel();
    }
}
