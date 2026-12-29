package com.aurora.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Перемещение элементов HUD мышью без окна меню. */
public class HudEditScreen extends Screen {
    private Module dragged;
    private int dragX, dragY;

    public HudEditScreen() {
        super(Text.literal("HUD"));
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        for (Module m : Module.ALL) {
            if (m.w <= 0 || !m.enabled) continue;
            int bw = (int) (m.w * m.scale), bh = (int) (m.h * m.scale);
            int color = m == dragged ? 0xFFFFFFFF : 0xAA7C5CFF;
            c.fill(m.x - 1, m.y - 1, m.x + bw + 1, m.y, color);
            c.fill(m.x - 1, m.y + bh, m.x + bw + 1, m.y + bh + 1, color);
            c.fill(m.x - 1, m.y, m.x, m.y + bh, color);
            c.fill(m.x + bw, m.y, m.x + bw + 1, m.y + bh, color);
        }
        Ui.center(c, "Перетаскивайте элементы мышью. Esc: готово",
                width / 2, height / 2 - 30, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Module m : Module.ALL) {
            if (m.w > 0 && m.enabled && mx >= m.x && mx < m.x + m.w * m.scale && my >= m.y && my < m.y + m.h * m.scale) {
                dragged = m;
                dragX = (int) mx - m.x;
                dragY = (int) my - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged == null) return false;
        int x = Math.max(0, Math.min(width - dragged.w, (int) mx - dragX));
        if (Math.abs(x + dragged.w / 2 - width / 2) < 6) x = width / 2 - dragged.w / 2; // прилипание к центру
        dragged.x = x;
        dragged.y = Math.max(0, Math.min(height - dragged.h, (int) my - dragY));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragged = null;
        return true;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
