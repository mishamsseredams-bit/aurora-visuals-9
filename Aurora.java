package com.aurora.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Aurora implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Modules.init();
        Config.load();
        Binds.load();
        ChatEditor.register();
        Extras.register();

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aurora.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.aurora"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) client.setScreen(new MenuScreen());
            Effects.tick(client);
            Binds.tick(client);
            if (Modules.mainMenu.enabled && client.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen) {
                client.setScreen(new MainMenuScreen());
            }
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity living) Effects.onHit(living);
            return ActionResult.PASS;
        });
        HudRenderCallback.EVENT.register((ctx, counter) -> {
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0, 0, 1200); // поверх чата, табло и боссбара
            Hud.render(ctx);
            Alerts.render(ctx);
            Extras.renderHud(ctx);
            ctx.getMatrices().pop();
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Fx::render);

        FabricLoader.getInstance().getModContainer("aurora").ifPresent(mod -> {
            for (String id : new String[]{"katana", "crystal"}) {
                ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of("aurora", id), mod,
                        Text.literal("Aurora: мечи " + id), ResourcePackActivationType.NORMAL);
            }
        });
    }
}
