package com.aurora.visuals;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Гладкий шрифт, сглаженные скругления и анимации. */
public class Ui {
    private static final Style FONT = Style.EMPTY.withFont(Identifier.of("aurora", "smooth"));
    private static final Map<Object, float[]> ANIM = new HashMap<>();
    private static final Map<Object, Long> LAST = new HashMap<>();

    static Text of(String s) {
        return Text.literal(s).setStyle(FONT);
    }

    static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(of(s));
    }

    static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(MinecraftClient.getInstance().textRenderer, of(s), x, y, color, false);
    }

    static void center(DrawContext c, String s, int cx, int y, int color) {
        text(c, s, cx - width(s) / 2, y, color);
    }

    /** Плавно приближает значение с ключом key к target. */
    static float anim(Object key, float target, float start) {
        long now = System.nanoTime();
        float[] v = ANIM.computeIfAbsent(key, k -> new float[]{start});
        float dt = Math.min(0.1f, (now - LAST.getOrDefault(key, now)) / 1e9f);
        LAST.put(key, now);
        v[0] += (target - v[0]) * (1 - (float) Math.exp(-dt * 14));
        return v[0];
    }

    static void reset(Object key) {
        ANIM.remove(key);
        LAST.remove(key);
    }

    static float ease(long since, float ms) {
        float t = Math.min(1, (System.currentTimeMillis() - since) / ms);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = a >>> shift & 255, y = b >>> shift & 255;
            out |= (int) (x + (y - x) * Math.max(0, Math.min(1, t))) << shift;
        }
        return out;
    }

    /** Дуга-кольцо: fraction от 0 до 1. */
    static void arc(DrawContext c, int cx, int cy, float radius, float thickness, float fraction, int color) {
        int s = (int) Math.max(1, MinecraftClient.getInstance().getWindow().getScaleFactor());
        c.getMatrices().push();
        c.getMatrices().translate(cx, cy, 0);
        c.getMatrices().scale(1f / s, 1f / s, 1);
        int dot = Math.max(1, Math.round(thickness * s));
        int steps = (int) (140 * Math.max(0, Math.min(1, fraction)));
        for (int i = 0; i <= steps; i++) {
            double a = -Math.PI / 2 + Math.PI * 2 * i / 140;
            int x = (int) Math.round(Math.cos(a) * radius * s - dot / 2.0);
            int y = (int) Math.round(Math.sin(a) * radius * s - dot / 2.0);
            c.fill(x, y, x + dot, y + dot, color);
        }
        c.getMatrices().pop();
    }

    /** Скруглённый прямоугольник со сглаженными краями. */
    static void rounded(DrawContext c, int x, int y, int w, int h, int color) {
        int s = (int) Math.max(1, MinecraftClient.getInstance().getWindow().getScaleFactor());
        int r = Math.min(7, Math.min(w, h) / 2) * s;
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(1f / s, 1f / s, 1);
        int pw = w * s, ph = h * s, alpha = color >>> 24;
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * r - dy * dy);
            int full = (int) Math.ceil(inset);
            int edge = Module.alpha(color, (int) (alpha * (full - inset)));
            for (int row : new int[]{i, ph - 1 - i}) {
                c.fill(full, row, pw - full, row + 1, color);
                if (full > 0) {
                    c.fill(full - 1, row, full, row + 1, edge);
                    c.fill(pw - full, row, pw - full + 1, row + 1, edge);
                }
            }
        }
        c.fill(0, r, pw, ph - r, color);
        c.getMatrices().pop();
    }
}
