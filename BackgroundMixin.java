package com.aurora.visuals.mixin;

import com.aurora.visuals.Backdrop;
import com.aurora.visuals.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class BackgroundMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void aurora$background(DrawContext context, int mx, int my, float delta, CallbackInfo ci) {
        if (MinecraftClient.getInstance().world != null || !Modules.background.enabled) return;
        Screen self = (Screen) (Object) this;
        Backdrop.render(context, self.width, self.height);
        ci.cancel();
    }
}
