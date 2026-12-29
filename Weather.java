package com.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/** Свой 3D-дождь и снег вместо ванильной погоды. */
public class Weather {
    static void tick(MinecraftClient mc, ClientPlayerEntity pl) {
        Module m = Modules.weather;
        if (!m.enabled) return;
        mc.world.setRainGradient(0);
        mc.world.setThunderGradient(0);
        boolean snow = m.get("Тип") == 1;
        for (int i = 0; i < (int) m.get("Сила") * (snow ? 4 : 9); i++) {
            double x = pl.getX() + Fx.rnd(16), z = pl.getZ() + Fx.rnd(16);
            int ground = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            double y = pl.getY() + 6 + Fx.rnd(4);
            if (y <= ground) continue; // под крышей не идёт
            if (snow) {
                long life = Math.min(5000, (long) ((y - ground) / 0.11 * 50));
                Fx.particle(new Vec3d(x, y, z), new Vec3d(Fx.rnd(0.03), -0.11, Fx.rnd(0.03)),
                        3, 0xFFEAF6FF, 0.07f, 0.011f, life);
            } else {
                long life = (long) ((y - ground) / 0.9 * 50);
                Fx.particle(new Vec3d(x, y, z), new Vec3d(0, -0.9, 0), 6, 0x99A9D4FF, 0.55f, 0.09f, life);
                if (i % 3 == 0 && ground < pl.getY() + 3) {
                    Fx.ring(new Vec3d(x, ground + 0.03, z), 0.3f, 0x80BFE4FF, true);
                }
            }
        }
    }
}
