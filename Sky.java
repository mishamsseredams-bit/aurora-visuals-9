package com.aurora.visuals;

import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

/** Свои небеса: купол вокруг камеры, рисунок строится из шума. */
public class Sky {
    static final String[] NAMES = {"Тучи", "Закат", "Туманность", "Звёздная ночь", "Галактика"};
    private static final int LON = 64, LAT = 28;
    private static final int[][] COLORS = new int[LON + 1][LAT + 1];
    private static final Vec3d[] STARS = new Vec3d[500];
    private static int built = -1;

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
    }

    private static double noise(Vec3d p) {
        int x = (int) Math.floor(p.x), y = (int) Math.floor(p.y), z = (int) Math.floor(p.z);
        double fx = p.x - x, fy = p.y - y, fz = p.z - z, sum = 0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = i >> 1 & 1, dz = i >> 2 & 1;
            sum += hash(x + dx, y + dy, z + dz) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy)
                    * (dz == 1 ? fz : 1 - fz);
        }
        return sum;
    }

    private static double clouds(Vec3d d) {
        return noise(d.multiply(3)) * 0.55 + noise(d.multiply(7)) * 0.3 + noise(d.multiply(17)) * 0.15;
    }

    private static Vec3d direction(int i, int j) {
        double a = Math.PI * 2 * i / LON;
        double e = Math.toRadians(-20 + 110.0 * j / LAT);
        return new Vec3d(Math.cos(a) * Math.cos(e), Math.sin(e), Math.sin(a) * Math.cos(e));
    }

    private static void build(int type) {
        int[][] palette = { // горизонт, зенит, рисунок
                {0xFF2A3448, 0xFF0A1020, 0xFFB8C4DC}, {0xFFFF8A50, 0xFF3A2470, 0xFFFFC2D0},
                {0xFF2A0F4A, 0xFF10061E, 0xFFB35CFF}, {0xFF121A38, 0xFF03040C, 0xFF2C3C78},
                {0xFF0D0A22, 0xFF020208, 0xFF7FA8FF}};
        Vec3d band = new Vec3d(0.5, 0.6, -0.62).normalize();
        for (int i = 0; i <= LON; i++) {
            for (int j = 0; j <= LAT; j++) {
                Vec3d d = direction(i % LON, j);
                double up = Math.max(0, d.y);
                int color = Ui.mix(palette[type][0], palette[type][1], (float) Math.sqrt(up));
                double n = clouds(d);
                float amount;
                if (type == 4) { // полоса галактики
                    double distance = Math.abs(d.dotProduct(band));
                    amount = (float) (Math.max(0, 1 - distance * 3) * (n * 1.6 - 0.2));
                    color = Ui.mix(color, 0xFFC27BFF, (float) Math.max(0, clouds(d.add(5, 5, 5)) - 0.55) * 1.5f);
                } else {
                    amount = (float) ((n - 0.45) * (type == 3 ? 1.5 : 3.2));
                }
                COLORS[i][j] = Ui.mix(color, palette[type][2], amount);
            }
        }
        Random random = new Random(type * 31L + 7);
        for (int i = 0; i < STARS.length; i++) {
            STARS[i] = new Vec3d(random.nextGaussian(), Math.abs(random.nextGaussian()), random.nextGaussian())
                    .normalize();
        }
        built = type;
    }

    static void render(Vec3d camera, long now) {
        Module m = Modules.skyDome;
        if (!m.enabled) return;
        int type = (int) m.get("Небо");
        if (type != built) build(type);
        double radius = MinecraftClient.getInstance().options.getViewDistance().getValue() * 32;
        for (int i = 0; i < LON; i++) {
            for (int j = 0; j < LAT; j++) {
                Vec3d a = camera.add(direction(i, j).multiply(radius));
                Vec3d b = camera.add(direction(i + 1, j).multiply(radius));
                Vec3d c = camera.add(direction(i + 1, j + 1).multiply(radius));
                Vec3d d = camera.add(direction(i, j + 1).multiply(radius));
                Fx.smooth(a, b, c, d, COLORS[i][j], COLORS[i + 1][j], COLORS[i + 1][j + 1], COLORS[i][j + 1]);
            }
        }
        int count = type == 1 ? 60 : type == 0 ? 120 : STARS.length;
        for (int i = 0; i < count; i++) {
            double size = radius * (i % 29 == 0 ? 0.0032 : 0.0013);
            int alpha = (int) (170 + 80 * Math.sin(now / 500.0 + i));
            Vec3d p = camera.add(STARS[i].multiply(radius * 0.98));
            Fx.quad(p.add(-size, 0, 0), p.add(0, size, 0), p.add(size, 0, 0), p.add(0, -size, 0),
                    Module.alpha(0xFFFFFF, alpha), Module.alpha(0xFFFFFF, alpha));
        }
    }
}
