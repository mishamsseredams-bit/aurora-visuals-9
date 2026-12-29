package com.aurora.visuals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.RotationAxis;

/** Анимированные фоны на выбор. */
public class Backdrop {
    static final String[] NAMES = {"Руки и логотип", "Сияние", "Звёзды", "Неон-сетка", "Закат"};
    private static final String SYMBOLS = "0123456789#$%&*+=<>?@";
    private static final List<float[]> HAND = new ArrayList<>();

    public static void render(DrawContext c, int w, int h) {
        double t = System.currentTimeMillis() / 1000.0;
        c.fillGradient(0, 0, w, h, 0xFF07060F, 0xFF171030);
        switch ((int) Modules.background.get("Фон")) {
            case 0 -> hands(c, w, h, t);
            case 1 -> aurora(c, w, h, t);
            case 2 -> stars(c, w, h, t, 260);
            case 3 -> grid(c, w, h, t);
            default -> sunset(c, w, h, t);
        }
    }

    private static void stars(DrawContext c, int w, int h, double t, int count) {
        for (int i = 0; i < count; i++) {
            double px = (i * 97.13 + t * (3 + i % 9)) % w;
            double py = (i * 53.7 + t * (1 + i % 3)) % h;
            int a = (int) (110 + 100 * Math.sin(t * 2 + i));
            int s = i % 23 == 0 ? 2 : 1;
            c.fill((int) px, (int) py, (int) px + s, (int) py + s, Module.alpha(0xFFFFFF, a));
        }
    }

    private static void aurora(DrawContext c, int w, int h, double t) {
        int[] colors = {0x4DE8C4, 0x7C5CFF, 0xFF6BC1};
        for (int band = 0; band < 3; band++) {
            for (int x = 0; x < w; x += 3) {
                double wave = Math.sin(x * 0.011 + t * 0.45 + band * 2) + Math.sin(x * 0.023 - t * 0.3 + band);
                int y = (int) (h * (0.22 + band * 0.11) + wave * h * 0.06);
                int len = (int) (h * (0.13 + 0.05 * Math.sin(x * 0.04 + t + band)));
                c.fillGradient(x, y - len, x + 3, y, colors[band], 0x50000000 | colors[band]);
                c.fillGradient(x, y, x + 3, y + 14, 0x50000000 | colors[band], colors[band]);
            }
        }
        stars(c, w, h, t, 70);
    }

    private static void grid(DrawContext c, int w, int h, double t) {
        stars(c, w, h, t, 80);
        int horizon = h / 2;
        c.fillGradient(0, horizon - 40, w, horizon, 0x00FF2D95, 0x80FF2D95);
        for (int i = 0; i < 14; i++) {
            double k = ((i + t) % 14) / 14.0;
            int y = horizon + (int) (k * k * (h - horizon));
            c.fill(0, y, w, y + 1, 0xC07C5CFF);
        }
        for (int i = -14; i <= 14; i++) {
            for (int y = horizon; y < h; y += 2) {
                int x = w / 2 + (int) (i * (10 + (y - horizon) * 0.55));
                c.fill(x, y, x + 1, y + 2, 0x907C5CFF);
            }
        }
    }

    private static void sunset(DrawContext c, int w, int h, double t) {
        c.fillGradient(0, 0, w, h, 0xFF2A1250, 0xFFFF7A59);
        int r = h / 5, cx = w / 2, cy = h * 2 / 3;
        for (int dy = -r; dy < r; dy++) {
            int half = (int) Math.sqrt(r * r - dy * dy);
            c.fill(cx - half, cy + dy, cx + half, cy + dy + 1, 0xFFFFD27A);
        }
        for (int x = 0; x < w; x += 2) {
            int y = (int) (h * 0.74 + Math.sin(x * 0.015) * 18 + Math.sin(x * 0.047) * 7);
            c.fill(x, y, x + 2, h, 0xFF150A2A);
        }
        stars(c, w, h / 2, t, 50);
    }

    private static double segment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay;
        double k = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)));
        return Math.hypot(px - ax - dx * k, py - ay - dy * k);
    }

    /** Точки левой руки: кончик указательного пальца в (0,0), рука уходит влево-вниз. */
    private static void buildHand() {
        double[][] bones = { // x1, y1, x2, y2, толщина
                {-190, 75, -95, 28, 19}, {-95, 28, -68, 16, 17},
                {-70, 10, -36, -2, 7}, {-36, -2, 0, 0, 5},
                {-68, 18, -38, 16, 6}, {-38, 16, -20, 28, 5},
                {-72, 26, -46, 31, 6}, {-46, 31, -33, 43, 4.5},
                {-80, 34, -60, 45, 6}, {-60, 45, -51, 55, 4},
                {-78, 6, -55, -16, 7}, {-55, -16, -36, -22, 5}};
        for (int x = -200; x <= 8; x += 5) {
            for (int y = -30; y <= 96; y += 6) {
                for (double[] b : bones) {
                    if (segment(x, y, b[0], b[1], b[2], b[3]) <= b[4]) {
                        HAND.add(new float[]{x, y});
                        break;
                    }
                }
            }
        }
    }

    private static void hands(DrawContext c, int w, int h, double t) {
        stars(c, w, h, t, 70);
        if (HAND.isEmpty()) buildHand();
        var font = MinecraftClient.getInstance().textRenderer;
        float cx = w / 2f, cy = h / 2f, scale = w / 480f;
        double reach = Math.sin(t * 0.9) * 8;
        for (int side = -1; side <= 1; side += 2) {
            c.getMatrices().push();
            c.getMatrices().translate(cx + side * (40 * scale + (float) reach), cy, 0);
            c.getMatrices().scale(scale, scale, 1);
            for (int i = 0; i < HAND.size(); i++) {
                float[] p = HAND.get(i);
                char symbol = SYMBOLS.charAt((int) Math.floorMod((long) (t * 3 + i * 7), SYMBOLS.length()));
                int color = Ui.mix(0xFF4DE8C4, 0xFF9B6BFF, (float) (0.5 + 0.5 * Math.sin(t * 2 + p[0] * 0.04)));
                c.getMatrices().push();
                c.getMatrices().translate((side < 0 ? p[0] : -p[0]) - 2, p[1] * -side - 3, 0);
                c.getMatrices().scale(0.7f, 0.7f, 1);
                c.drawText(font, String.valueOf(symbol), 0, 0, color, false);
                c.getMatrices().pop();
            }
            c.getMatrices().pop();
        }
        // крутящийся знак Aurora
        c.getMatrices().push();
        c.getMatrices().translate(cx, cy, 0);
        c.getMatrices().scale(scale, scale, 1);
        c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) (t * 45 % 360)));
        for (int arm = 0; arm < 4; arm++) {
            for (int i = 0; i < 24; i++) {
                int half = Math.max(0, (int) (6 * Math.pow(1 - i / 24.0, 1.6)));
                c.fill(i, -half, i + 1, half + 1, Ui.mix(0xFFFFFFFF, 0xFF9B6BFF, i / 24f));
            }
            c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90));
        }
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            int x = (int) Math.round(Math.cos(a) * 31), y = (int) Math.round(Math.sin(a) * 31);
            c.fill(x - 1, y - 1, x + 1, y + 1, Module.alpha(0x4DE8C4, 80 + i * 7));
        }
        c.getMatrices().pop();
    }
}
