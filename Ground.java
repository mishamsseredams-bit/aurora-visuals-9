package com.aurora.visuals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/** Лужи, снежный покров, гроза и облака. Всё видно только вам, мир не меняется. */
public class Ground {
    private record Cell(int x, int y, int z, float random) {
    }

    private static final List<Cell> CELLS = new ArrayList<>();
    private static float cover; // 0..1: насколько намокло или засыпало
    private static int type = -1, ticks;
    private static Vec3d bolt;
    private static long boltTime;

    private static float random(int x, int z) {
        long h = x * 341873128712L + z * 132897987541L;
        h ^= h >>> 17;
        h *= 0x2545F4914F6CDD1DL;
        return (h >>> 40) / (float) (1 << 24);
    }

    static void tick(MinecraftClient mc, ClientPlayerEntity pl) {
        Module m = Modules.weather;
        if (!m.enabled) {
            CELLS.clear();
            cover = 0;
            return;
        }
        int now = (int) m.get("Тип");
        if (now != type) {
            type = now;
            cover = 0;
        }
        cover = Math.min(1, cover + 1f / 600); // около 30 секунд до полного покрова

        if (type == 2 && Math.random() < 0.006) {
            double a = Math.random() * Math.PI * 2, r = 20 + Math.random() * 40;
            bolt = pl.getPos().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            boltTime = System.currentTimeMillis();
            mc.getSoundManager().play(PositionedSoundInstance.master(
                    SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1f, 0.5f));
        }

        if (ticks++ % 10 != 0) return;
        CELLS.clear();
        if (m.get("На земле") == 0) return;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                int x = pl.getBlockX() + dx, z = pl.getBlockZ() + dz;
                int y = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                if (Math.abs(y - pl.getY()) > 8) continue;
                BlockPos below = new BlockPos(x, y - 1, z);
                if (!mc.world.getBlockState(below).isSideSolidFullSquare(mc.world, below, Direction.UP)) continue;
                CELLS.add(new Cell(x, y, z, random(x, z)));
            }
        }
    }

    static boolean flashing() {
        return bolt != null && System.currentTimeMillis() - boltTime < 180;
    }

    static void render(long now) {
        Module m = Modules.weather;
        if (m.enabled) {
            boolean snow = type == 1;
            for (Cell c : CELLS) {
                if (snow) {
                    double top = c.y() + 0.012 + c.random() * 0.02;
                    int color = Module.alpha(0xF4FAFF, (int) (225 * cover));
                    Fx.plane(c.x(), top, c.z(), c.x() + 1, c.z() + 1, color);
                    if (c.random() > 0.86f) { // сугроб
                        mound(new Vec3d(c.x() + 0.5, top, c.z() + 0.5), 0.45, (c.random() - 0.8) * 1.4 * cover, color);
                    }
                } else if (c.random() > 0.55f) { // лужа с бликом
                    double wave = Math.sin(now / 600.0 + c.random() * 40);
                    Vec3d center = new Vec3d(c.x() + 0.5, c.y() + 0.015, c.z() + 0.5);
                    double radius = (0.3 + c.random() * 0.45) * cover;
                    Fx.disc(center, radius, Module.alpha(0x6F9BD8, 120), Module.alpha(0x2A4A78, 70));
                    Fx.disc(center.add(wave * 0.12, 0.002, wave * 0.07), radius * 0.35,
                            Module.alpha(0xE8F4FF, 110), 0x00E8F4FF);
                }
            }
            if (bolt != null && now - boltTime < 350) {
                java.util.Random random = new java.util.Random(boltTime);
                Vec3d prev = bolt.add(0, 45, 0);
                for (int i = 14; i >= 0; i--) {
                    Vec3d next = bolt.add((random.nextDouble() - 0.5) * 3, i * 3, (random.nextDouble() - 0.5) * 3);
                    Fx.line(prev, next, 0.15, 0xFFE8E4FF);
                    prev = next;
                }
            }
        }

        Module clouds = Modules.clouds;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!clouds.enabled || mc.player == null) return;
        int rgb = clouds.getColor() & 0xFFFFFF;
        double drift = now / 1000.0 * 1.5, height = mc.player.getY() + 28;
        int count = (int) clouds.get("Количество");
        for (int i = 0; i < count; i++) {
            // облака привязаны к миру и повторяются каждые 120 блоков вокруг игрока
            double x = mc.player.getX() + Math.floorMod((long) (random(i, 1) * 120 + drift - mc.player.getX()), 120L) - 60;
            double z = mc.player.getZ() + Math.floorMod((long) (random(i, 2) * 120 - mc.player.getZ()), 120L) - 60;
            for (int puff = 0; puff < 5; puff++) {
                Vec3d p = new Vec3d(x + (puff - 2) * 2.4, height + random(i, puff + 3) * 3, z + random(puff, i) * 3);
                Fx.disc(p, 3 + random(i + 7, puff) * 2.5, Module.alpha(rgb, 95), rgb);
            }
        }
    }

    private static void mound(Vec3d base, double radius, double height, int color) {
        if (height <= 0) return;
        Vec3d top = base.add(0, height, 0);
        Vec3d prev = base.add(radius, 0, 0);
        for (int i = 1; i <= 10; i++) {
            double a = Math.PI * 2 * i / 10;
            Vec3d next = base.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            Fx.quad(top, top, next, prev, color, Ui.mix(color, 0xFFB8CCE8, 0.6f));
            prev = next;
        }
    }
}
