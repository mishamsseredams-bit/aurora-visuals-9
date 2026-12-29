package com.aurora.visuals;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Траектории бросков и таймер своих трапок. */
public class Extras {
    private record Trap(Vec3d pos, long until) {
    }

    private static final List<Trap> TRAPS = new ArrayList<>();

    static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient) used(player, hand);
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient) used(player, hand);
            return ActionResult.PASS;
        });
    }

    private static void used(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        String name = stack.getName().getString().toLowerCase();
        if (!Modules.trapTimer.enabled || !name.contains("трапк") && !name.contains("trap")) return;
        if (player.getItemCooldownManager().isCoolingDown(stack)) return;
        long now = System.currentTimeMillis();
        // один щелчок может вызвать оба события
        if (!TRAPS.isEmpty() && now + (long) (Modules.trapTimer.get("Секунды") * 1000) - TRAPS.get(TRAPS.size() - 1).until() < 500) return;
        TRAPS.add(new Trap(player.getPos().add(0, 3, 0), now + (long) (Modules.trapTimer.get("Секунды") * 1000)));
    }

    static void clear() {
        TRAPS.clear();
    }

    /** Надписи над трапками: точка мира переводится в точку экрана. */
    static void renderHud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        TRAPS.removeIf(t -> t.until() < now);
        if (TRAPS.isEmpty() || mc.player == null) return;
        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        float pitch = mc.gameRenderer.getCamera().getPitch(), yaw = mc.gameRenderer.getCamera().getYaw();
        Vec3d look = Vec3d.fromPolar(pitch, yaw);
        Vec3d right = look.crossProduct(Vec3d.fromPolar(pitch - 90, yaw)).normalize();
        Vec3d up = right.crossProduct(look).normalize();
        double focal = c.getScaledWindowHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2);
        for (Trap t : TRAPS) {
            Vec3d v = t.pos().subtract(cam);
            double depth = v.dotProduct(look);
            if (depth < 0.2) continue;
            int x = c.getScaledWindowWidth() / 2 + (int) (v.dotProduct(right) / depth * focal);
            int y = c.getScaledWindowHeight() / 2 - (int) (v.dotProduct(up) / depth * focal);
            String text = String.format("Трапка %.1f с", (t.until() - now) / 1000f);
            int w = Ui.width(text) + 12;
            Ui.rounded(c, x - w / 2, y - 8, w, 16, Hud.BG);
            Ui.center(c, text, x, y - 4, Modules.trapTimer.getColor());
        }
    }

    /** Примерный полёт предмета в руке. */
    static void renderPrediction(float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Module m = Modules.predictions;
        if (!m.enabled || mc.player == null || mc.world == null) return;
        ItemStack stack = mc.player.getMainHandStack();
        double speed, gravity;
        if (stack.isOf(Items.ENDER_PEARL) || stack.isOf(Items.SNOWBALL) || stack.isOf(Items.EGG)) {
            speed = 1.5;
            gravity = 0.03;
        } else if (stack.isOf(Items.BOW) && mc.player.isUsingItem()) {
            float pull = mc.player.getItemUseTime() / 20f;
            speed = Math.min(1, (pull * pull + pull * 2) / 3) * 3;
            gravity = 0.05;
        } else if (stack.isOf(Items.CROSSBOW)) {
            speed = 3.15;
            gravity = 0.05;
        } else if (stack.isOf(Items.TRIDENT) && mc.player.isUsingItem()) {
            speed = 2.5;
            gravity = 0.05;
        } else {
            return;
        }
        Vec3d pos = mc.player.getCameraPosVec(delta).add(0, -0.1, 0);
        Vec3d velocity = mc.player.getRotationVec(delta).multiply(speed);
        int color = m.getColor();
        for (int i = 0; i < 100; i++) {
            Vec3d next = pos.add(velocity);
            HitResult hit = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, mc.player));
            boolean end = hit.getType() != HitResult.Type.MISS;
            if (end) next = hit.getPos();
            if (i > 0) Fx.line(pos, next, 0.018, color);
            pos = next;
            if (end) break;
            velocity = velocity.multiply(0.99).add(0, -gravity, 0);
        }
        Vec3d x = new Vec3d(1, 0, 0), z = new Vec3d(0, 0, 1);
        Fx.circle(pos.add(0, 0.03, 0), x, z, 0.45, 0.025, color);
        // стрелка над местом приземления
        Vec3d tip = pos.add(0, 0.4, 0);
        Fx.line(tip, tip.add(0, 0.9, 0), 0.03, color);
        Fx.line(tip, tip.add(0.25, 0.3, 0), 0.03, color);
        Fx.line(tip, tip.add(-0.25, 0.3, 0), 0.03, color);
    }
}
