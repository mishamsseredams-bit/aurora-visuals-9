package com.aurora.visuals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.Vec3d;

/** Эффекты на месте убитой цели. */
public class KillFx {
    static final String[] NAMES = {"Молния", "Взрыв звёзд", "Сердца", "Души", "Спираль", "Кольца",
            "Крылья", "Крест", "Фейерверк", "Чёрная дыра", "Столб света", "Снежный взрыв"};

    private record Kill(Vec3d pos, int type, int color, long born) {
    }

    private static final List<Kill> KILLS = new ArrayList<>();
    private static final Vec3d X = new Vec3d(1, 0, 0), Y = new Vec3d(0, 1, 0), Z = new Vec3d(0, 0, 1);

    static void play(Vec3d pos) {
        Module m = Modules.killFx;
        if (!m.enabled) return;
        int type = (int) m.get("Вид"), color = m.getColor();
        KILLS.add(new Kill(pos, type, color, System.currentTimeMillis()));
        Vec3d mid = pos.add(0, 1, 0);
        if (type == 1 || type == 2 || type == 11) {
            int shape = type == 1 ? 0 : type == 2 ? 1 : 3;
            for (int i = 0; i < 60; i++) {
                Fx.particle(mid, new Vec3d(Fx.rnd(0.35), Fx.rnd(0.35), Fx.rnd(0.35)), shape,
                        type == 11 ? 0xFFEAF6FF : color, 0.13f, type == 2 ? -0.006f : 0.01f, 1600);
            }
        } else if (type == 8) {
            for (int burst = 0; burst < 3; burst++) {
                Vec3d c = pos.add(Fx.rnd(1), 2.5 + Fx.rnd(0.8), Fx.rnd(1));
                int rgb = 0xFF000000 | java.awt.Color.HSBtoRGB((float) Math.random(), 0.7f, 1);
                for (int i = 0; i < 45; i++) {
                    double a = Math.random() * Math.PI * 2, b = Math.acos(Fx.rnd(1));
                    Vec3d v = new Vec3d(Math.sin(b) * Math.cos(a), Math.cos(b), Math.sin(b) * Math.sin(a));
                    Fx.particle(c, v.multiply(0.25), 4, rgb, 0.07f, 0.008f, 1400);
                }
            }
        }
    }

    static void clear() {
        KILLS.clear();
    }

    static void render(long now) {
        KILLS.removeIf(k -> now - k.born() > 1800);
        for (Kill k : KILLS) {
            double t = (now - k.born()) / 1800.0;
            int color = Module.alpha(k.color(), (int) (255 * Math.min(1, (1 - t) * 2)));
            Vec3d p = k.pos(), mid = p.add(0, 1, 0);
            switch (k.type()) {
                case 0 -> { // молния
                    if (t < 0.5) {
                        java.util.Random random = new java.util.Random(k.born() + (now - k.born()) / 80);
                        Vec3d prev = p.add(0, 12, 0);
                        for (int i = 11; i >= 0; i--) {
                            Vec3d next = p.add(i == 0 ? 0 : random.nextDouble() - 0.5, i,
                                    i == 0 ? 0 : random.nextDouble() - 0.5);
                            Fx.line(prev, next, 0.05, color);
                            prev = next;
                        }
                    }
                    Fx.circle(p.add(0, 0.05, 0), X, Z, t * 3, 0.03, color);
                }
                case 3 -> { // души поднимаются вверх
                    for (int i = 0; i < 8; i++) {
                        for (int tail = 0; tail < 6; tail++) {
                            double lift = t * 4 - tail * 0.12;
                            if (lift < 0) continue;
                            double a = i * Math.PI / 4 + lift;
                            Fx.sprite(p.add(Math.cos(a) * 0.8, lift, Math.sin(a) * 0.8), 4,
                                    0.09 * (1 - tail / 7.0), color);
                        }
                    }
                }
                case 4 -> { // спираль
                    Vec3d prev = p;
                    for (int i = 1; i <= 90; i++) {
                        double a = i * 0.25 + t * 10, r = 1.2 * (1 - i / 100.0);
                        Vec3d next = p.add(Math.cos(a) * r, i / 90.0 * 3 * Math.min(1, t * 2), Math.sin(a) * r);
                        if (i > 1) Fx.line(prev, next, 0.02, color);
                        prev = next;
                    }
                }
                case 5 -> { // кольца
                    for (int i = 0; i < 5; i++) {
                        double u = t * 1.8 - i * 0.15;
                        if (u > 0 && u < 1) Fx.circle(p.add(0, i * 0.5, 0), X, Z, u * 2.2, 0.025, color);
                    }
                }
                case 6 -> { // крылья
                    double flap = Math.sin(t * 14) * 0.3;
                    for (int side = -1; side <= 1; side += 2) {
                        for (int i = 0; i < 7; i++) {
                            Vec3d root = mid.add(0, 0.3 + t, 0);
                            Vec3d tip = root.add(side * (1.6 - i * 0.15), 0.9 - i * 0.28 + flap, 0);
                            Fx.line(root, tip, 0.025, color);
                        }
                    }
                }
                case 7 -> { // крест
                    double grow = Math.min(1, t * 4);
                    Fx.line(p, p.add(0, 2.4 * grow, 0), 0.09, color);
                    Fx.line(p.add(-0.6, 1.7 * grow, 0), p.add(0.6, 1.7 * grow, 0), 0.09, color);
                }
                case 9 -> { // чёрная дыра
                    for (int i = 0; i < 6; i++) {
                        double a = i * Math.PI / 6 + t * 8;
                        Vec3d u = new Vec3d(Math.cos(a), Math.sin(a * 0.7) * 0.5, Math.sin(a)).normalize();
                        Vec3d v = u.crossProduct(Y).normalize();
                        Fx.circle(mid, u, v, 2 * (1 - t), 0.02, color);
                    }
                }
                case 10 -> { // столб света
                    double width = 0.35 * Math.sin(Math.PI * t);
                    Fx.line(p, p.add(0, 30, 0), Math.max(0.01, width), color);
                    Fx.circle(p.add(0, 0.05, 0), X, Z, 1 + t, 0.03, color);
                }
                default -> {
                }
            }
        }
    }
}
