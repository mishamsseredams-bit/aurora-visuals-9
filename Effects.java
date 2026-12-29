package com.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public class Effects {
    public static LivingEntity target;
    public static long lastHit;
    private static boolean wasOnGround = true;
    private static boolean brightApplied;

    private static LivingEntity killed;

    /** Невидимку без брони не выдаём, в броне он виден и так. */
    static boolean visible(LivingEntity e) {
        if (!e.isInvisible()) return true;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!e.getEquippedStack(slot).isEmpty()) return true;
        }
        return false;
    }

    static void onHit(LivingEntity e) {
        target = e;
        if (e.isAlive()) killed = null;
        lastHit = System.currentTimeMillis();
        Vec3d center = e.getPos().add(0, e.getHeight() * 0.6, 0);
        Module m = Modules.hitFx;
        if (m.enabled) {
            for (int i = 0; i < (int) m.get("Количество"); i++) {
                Fx.particle(center, new Vec3d(Fx.rnd(0.22), Fx.rnd(0.22), Fx.rnd(0.22)),
                        (int) m.get("Форма"), m.getColor(), 0.09f, 0.008f, 900);
            }
        }
        if (Modules.bubble.enabled) {
            Fx.ring(center, Modules.bubble.get("Радиус"), Modules.bubble.getColor(), false);
        }
        if (Modules.hitSound.enabled) {
            String[] names = {"click", "bell", "pop"};
            SoundEvent sound = SoundEvent.of(Identifier.of("aurora", names[(int) Modules.hitSound.get("Звук")]));
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(sound, 1f, 1f));
        }
    }

    static void tick(MinecraftClient client) {
        ClientPlayerEntity pl = client.player;
        if (pl == null || client.world == null) {
            target = null;
            Fx.clear();
            return;
        }
        if (client.isPaused()) return;
        Fx.tick(pl.getPos());
        if (target != null && target != killed && System.currentTimeMillis() - lastHit < 3000
                && (target.isDead() || target.getHealth() <= 0)) {
            killed = target;
            KillFx.play(target.getPos());
        }

        if (Modules.jump.enabled && wasOnGround && !pl.isOnGround() && pl.getVelocity().y > 0) {
            Fx.jumpRing(pl.getPos().add(0, 0.05, 0), Modules.jump.get("Радиус"), Modules.jump.getColor(),
                    (int) Modules.jump.get("Вид"));
        }
        wasOnGround = pl.isOnGround();

        Weather.tick(client, pl);
        Ground.tick(client, pl);

        Module a = Modules.ambient;
        if (a.enabled) {
            for (int i = 0; i < (int) a.get("Плотность"); i++) {
                Fx.particle(pl.getPos().add(Fx.rnd(14), 2 + Fx.rnd(4), Fx.rnd(14)),
                        new Vec3d(Fx.rnd(0.02), Fx.rnd(0.02), Fx.rnd(0.02)),
                        (int) a.get("Форма"), a.getColor(), (float) (0.07 + Fx.rnd(0.03)), -0.0006f, 4000);
            }
        }

        if (Modules.time.enabled && Modules.time.get("Без дождя") == 1) {
            client.world.setRainGradient(0);
            client.world.setThunderGradient(0);
        }

        // Full Bright: ночное зрение только на клиенте
        if (Modules.fullBright.enabled) {
            if (!pl.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                pl.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
                brightApplied = true;
            }
        } else if (brightApplied) {
            pl.removeStatusEffect(StatusEffects.NIGHT_VISION);
            brightApplied = false;
        }
    }
}
