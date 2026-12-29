package com.aurora.visuals.mixin;

import com.aurora.visuals.Modules;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public class InventoryMixin {
    @Unique
    private final long aurora$opened = System.currentTimeMillis();

    @Inject(method = "render", at = @At("HEAD"))
    private void aurora$before(DrawContext context, int mx, int my, float delta, CallbackInfo ci) {
        context.getMatrices().push();
        if (!Modules.invAnim.enabled) return;
        float t = Math.min(1, (System.currentTimeMillis() - aurora$opened) / 220f);
        float left = (1 - t) * (1 - t) * (1 - t);
        context.getMatrices().translate(0, left * 28, 0);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void aurora$after(DrawContext context, int mx, int my, float delta, CallbackInfo ci) {
        context.getMatrices().pop();
    }
}
