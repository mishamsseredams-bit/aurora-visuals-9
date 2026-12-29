package com.aurora.visuals;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;

/** При открытом чате: двигать HUD, руку и тотем, менять их размер. */
public class ChatEditor {
    private static final Module[] HANDLES = new Module[2];
    private static Module dragged, popup;
    private static double lastX, lastY;

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            HANDLES[0] = Modules.viewModel;
            HANDLES[1] = Modules.totem;
            dragged = null;
            popup = null;
            ScreenEvents.afterRender(screen).register((s, c, mx, my, delta) -> render(c, s.width, s.height, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) -> !click(s.width, s.height, mx, my, button));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, mx, my, button) -> {
                if (dragged != null) Config.save();
                dragged = null;
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hx, vy) -> {
                Module m = at(s.width, s.height, mx, my);
                if (m == null) return true;
                resize(m, vy > 0 ? 0.1f : -0.1f);
                return false;
            });
        });
    }

    private static boolean handle(Module m) {
        return m == HANDLES[0] || m == HANDLES[1];
    }

    private static int handleX(Module m, int w) {
        return m == HANDLES[0] ? w - 120 : 60;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static Module at(int w, int h, double mx, double my) {
        for (Module m : HANDLES) {
            if (in(mx, my, handleX(m, w), h - 70, 60, 20)) return m;
        }
        for (Module m : Module.ALL) {
            if (m.w > 0 && m.enabled && !handle(m) && in(mx, my, m.x, m.y, (int) (m.w * m.scale), (int) (m.h * m.scale))) {
                return m;
            }
        }
        return null;
    }

    private static void resize(Module m, float step) {
        if (handle(m)) {
            m.enabled = true;
            Module.Setting s = m.setting("Размер");
            s.set(s.value + step);
        } else {
            m.scale = Math.max(0.5f, Math.min(2.5f, m.scale + step));
        }
        Config.save();
    }

    private static boolean click(int w, int h, double mx, double my, int button) {
        if (popup != null) {
            int px = w / 2 - 70, py = h / 2 - 20;
            if (in(mx, my, px + 6, py + 18, 30, 16)) {
                resize(popup, -0.1f);
                return true;
            }
            if (in(mx, my, px + 40, py + 18, 30, 16)) {
                resize(popup, 0.1f);
                return true;
            }
            if (in(mx, my, px + 74, py + 18, 60, 16)) {
                popup.enabled = false;
                popup = null;
                Config.save();
                return true;
            }
            popup = null;
        }
        Module m = at(w, h, mx, my);
        if (m == null) return false;
        if (button == 1) popup = m;
        else {
            dragged = m;
            lastX = mx;
            lastY = my;
        }
        return true;
    }

    private static void render(DrawContext c, int w, int h, int mx, int my) {
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 1200);
        if (dragged != null) {
            double dx = mx - lastX, dy = my - lastY;
            if (handle(dragged)) {
                dragged.enabled = true;
                Module.Setting x = dragged.setting("X"), y = dragged.setting("Y");
                // накапливаем без округления, чтобы медленное движение не терялось
                x.value = Math.max(x.min, Math.min(x.max, x.value + (float) dx / 150));
                y.value = Math.max(y.min, Math.min(y.max, y.value - (float) dy / 150));
            } else {
                dragged.x = Math.max(0, Math.min(w - 10, dragged.x + (int) dx));
                dragged.y = Math.max(0, Math.min(h - 10, dragged.y + (int) dy));
            }
            lastX = mx;
            lastY = my;
        }
        for (Module m : HANDLES) {
            Ui.rounded(c, handleX(m, w), h - 70, 60, 20, 0xE07C5CFF);
            Ui.center(c, m == HANDLES[0] ? "Рука" : "Тотем", handleX(m, w) + 30, h - 65, -1);
        }
        if (popup != null) {
            int px = w / 2 - 70, py = h / 2 - 20;
            Ui.rounded(c, px, py, 140, 40, 0xF2101016);
            float size = handle(popup) ? popup.get("Размер") : popup.scale;
            Ui.center(c, popup.name + "  " + Math.round(size * 100) + "%", w / 2, py + 4, -1);
            String[] labels = {"-", "+", "Убрать"};
            int[][] box = {{6, 30}, {40, 30}, {74, 60}};
            for (int i = 0; i < 3; i++) {
                Ui.rounded(c, px + box[i][0], py + 18, box[i][1], 16, 0xFF2A2640);
                Ui.center(c, labels[i], px + box[i][0] + box[i][1] / 2, py + 21, -1);
            }
        }
        c.getMatrices().pop();
    }
}
