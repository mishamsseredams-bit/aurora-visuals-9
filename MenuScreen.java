package com.aurora.visuals;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Стеклянное меню: разделы слева, поиск, прокрутка и отдельное окно настроек. */
public class MenuScreen extends Screen {
    private static final String[] SIDE = {"Все", "Interface", "Visuals", "Other"};
    private static final String[] CATEGORY = {null, "HUD", "Visuals", "Utilities"};
    private static final String[] TOOLS = {"HUD", "Бинды", "Конфиги", "Оптимизация"};
    private static final int W = 380, H = 240, LEFT = 86, CARD_W = 138, CARD_H = 24, PW = 140;
    private static final int GLASS = 0xB03A3A44, CARD = 0x60787886, ACCENT = 0xFF8B3DFF;

    private static int tab, scroll, windowX, windowY, panelX = -1, panelY, panelScroll;
    private final long opened = System.currentTimeMillis();
    private String search = "", status = "";
    private Module selected;
    private Module.Setting slider;
    private int grab; // 1: тянем окно, 2: окно настроек
    private double lastX, lastY;

    public MenuScreen() {
        super(Text.literal("Aurora"));
    }

    private int left() {
        return (width - W) / 2 + windowX;
    }

    private int top() {
        return (height - H) / 2 + windowY;
    }

    private List<Module> shown() {
        String query = search.toLowerCase();
        return Module.ALL.stream().filter(m -> query.isEmpty()
                ? CATEGORY[tab] == null || m.category.equals(CATEGORY[tab])
                : m.name.toLowerCase().contains(query)).toList();
    }

    private static boolean isToggle(Module.Setting s) {
        return s.options != null && s.options.length == 2 && s.options[0].equals("Нет");
    }

    private static int rowHeight(Module.Setting s) {
        if (isToggle(s)) return 16;
        if (s.options == null) return 24;
        if (s.name.equals("Цвет")) return 14 + (s.options.length + 6) / 7 * 17;
        return 14 + s.options.length * 12;
    }

    private int panelHeight() {
        int h = 40;
        for (Module.Setting s : selected.settings) h += rowHeight(s) + 4;
        return h;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void toggle(DrawContext c, int x, int y, float on) {
        Ui.rounded(c, x, y, 18, 10, Ui.mix(0xFF55555F, ACCENT, on));
        Ui.rounded(c, x + 1 + Math.round(8 * on), y + 1, 8, 8, 0xFFFFFFFF);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x30000008);
        int x = left(), y = top();
        float in = Ui.ease(opened, 260);
        c.getMatrices().push();
        c.getMatrices().translate(x + W / 2f, y + H / 2f, 0);
        c.getMatrices().scale(0.88f + 0.12f * in, 0.88f + 0.12f * in, 1);
        c.getMatrices().translate(-x - W / 2f, -y - H / 2f, 0);

        Ui.rounded(c, x, y, W, H, GLASS);
        c.fill(x + LEFT, y + 8, x + LEFT + 1, y + H - 8, 0x40FFFFFF);
        Ui.text(c, "✦ Aurora", x + 10, y + 9, 0xFFFFFFFF);
        Ui.rounded(c, x + 6, y + 24, LEFT - 12, 15, 0x90C8C8D0);
        Ui.text(c, search.isEmpty() ? "Поиск..." : search, x + 11, y + 27, search.isEmpty() ? 0xFF4A4A55 : 0xFF101014);
        for (int i = 0; i < SIDE.length; i++) {
            float on = Ui.anim("tab" + i, i == tab ? 1 : 0, i == tab ? 1 : 0);
            Ui.rounded(c, x + 6, y + 46 + i * 18, LEFT - 12, 15, Ui.mix(0x008B3DFF, ACCENT, on));
            Ui.text(c, SIDE[i], x + 12, y + 49 + i * 18, 0xFFFFFFFF);
        }
        for (int i = 0; i < TOOLS.length; i++) {
            int ty = y + H - 76 + i * 17;
            Ui.rounded(c, x + 6, ty, LEFT - 12, 15, inside(mx, my, x + 6, ty, LEFT - 12, 15) ? 0xA09A9AAA : CARD);
            Ui.text(c, TOOLS[i], x + 12, ty + 3, 0xFFEDEDF5);
        }

        Ui.text(c, search.isEmpty() ? SIDE[tab] : "Поиск", x + LEFT + 10, y + 9, 0xFFFFFFFF);
        Ui.text(c, status, x + LEFT + 80, y + 9, 0xFF7CFFB0);
        c.enableScissor(x + LEFT + 2, y + 24, x + W - 4, y + H - 6);
        List<Module> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = x + LEFT + 8 + (i % 2) * (CARD_W + 6), cy = y + 26 + (i / 2) * (CARD_H + 4) - scroll;
            float hover = Ui.anim("card" + m.id, inside(mx, my, cx, cy, CARD_W, CARD_H) ? 1 : 0, 0);
            float on = Ui.anim("on" + m.id, m.enabled ? 1 : 0, m.enabled ? 1 : 0);
            Ui.rounded(c, cx, cy, CARD_W, CARD_H, Ui.mix(m == selected ? 0x908B3DFF : CARD, 0x90A0A0B0, hover));
            Ui.text(c, m.name, cx + 7, cy + 8, m.enabled ? 0xFFFFFFFF : 0xFFC4C4CE);
            if (!m.settings.isEmpty()) Ui.text(c, "•••", cx + CARD_W - 42, cy + 7, 0xFFD0D0DA);
            toggle(c, cx + CARD_W - 24, cy + 7, on);
        }
        c.disableScissor();
        c.getMatrices().pop();

        if (selected != null) renderPanel(c);
    }

    private void renderPanel(DrawContext c) {
        float open = Ui.anim("side" + selected.id, 1, 0);
        int h = Math.min(height - 8, panelHeight());
        panelX = Math.max(0, Math.min(width - PW, panelX));
        panelY = Math.max(0, Math.min(height - h, panelY));
        int px = panelX, py = panelY + Math.round((1 - open) * 16);
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 400);
        Ui.rounded(c, px, py, PW, h, 0xE63A3A44);
        Ui.text(c, selected.name, px + 8, py + 6, 0xFFFFFFFF);
        Ui.text(c, "✕", px + PW - 14, py + 6, 0xFFFFFFFF);
        c.enableScissor(px, py + 20, px + PW, py + h - 4);
        int y = py + 22 - panelScroll;
        Ui.text(c, "Включено", px + 8, y + 1, 0xFFE0E0EA);
        toggle(c, px + PW - 26, y, selected.enabled ? 1 : 0);
        y += 16;
        for (Module.Setting s : selected.settings) {
            if (isToggle(s)) {
                Ui.text(c, s.name, px + 8, y + 3, 0xFFE0E0EA);
                toggle(c, px + PW - 26, y + 2, s.value);
            } else if (s.options == null) {
                Ui.text(c, s.name, px + 8, y, 0xFFE0E0EA);
                Ui.text(c, s.text(), px + PW - 8 - Ui.width(s.text()), y, 0xFFC9B0FF);
                float k = (s.value - s.min) / (s.max - s.min);
                Ui.rounded(c, px + 8, y + 15, PW - 16, 4, 0xFF66666F);
                Ui.rounded(c, px + 8, y + 15, Math.max(4, (int) ((PW - 16) * k)), 4, ACCENT);
                Ui.rounded(c, px + 5 + (int) ((PW - 16) * k), y + 13, 8, 8, 0xFFFFFFFF);
            } else if (s.name.equals("Цвет")) {
                Ui.text(c, s.name + ": " + s.text(), px + 8, y, 0xFFE0E0EA);
                for (int i = 0; i < s.options.length; i++) {
                    int sx = px + 9 + (i % 7) * 18, sy = y + 14 + (i / 7) * 17;
                    if (i == (int) s.value) Ui.rounded(c, sx - 2, sy - 2, 18, 18, 0xFFFFFFFF);
                    Ui.rounded(c, sx, sy, 14, 14, Module.colorOf(i));
                }
            } else {
                Ui.text(c, s.name, px + 8, y, 0xFFE0E0EA);
                Ui.rounded(c, px + 6, y + 12, PW - 12, s.options.length * 12 + 2, 0x70B0B0BC);
                for (int i = 0; i < s.options.length; i++) {
                    boolean active = i == (int) s.value;
                    if (active) Ui.rounded(c, px + 8, y + 13 + i * 12, PW - 16, 12, ACCENT);
                    Ui.text(c, s.options[i], px + 12, y + 14 + i * 12, 0xFFFFFFFF);
                }
            }
            y += rowHeight(s) + 4;
        }
        c.disableScissor();
        c.getMatrices().pop();
    }

    private void setSlider(double mx) {
        float k = (float) ((mx - panelX - 8) / (PW - 16));
        slider.set(slider.min + (slider.max - slider.min) * Math.max(0, Math.min(1, k)));
    }

    private boolean clickPanel(double mx, double my) {
        int h = Math.min(height - 8, panelHeight());
        if (!inside(mx, my, panelX, panelY, PW, h)) return false;
        if (my < panelY + 20) {
            if (mx > panelX + PW - 20) selected = null;
            else grab = 2;
            return true;
        }
        int y = panelY + 22 - panelScroll;
        if (inside(mx, my, panelX, y - 2, PW, 14)) selected.enabled = !selected.enabled;
        y += 16;
        for (Module.Setting s : selected.settings) {
            if (inside(mx, my, panelX, y, PW, rowHeight(s))) {
                if (isToggle(s)) {
                    s.cycle(1);
                } else if (s.options == null) {
                    slider = s;
                    setSlider(mx);
                } else if (s.name.equals("Цвет")) {
                    for (int i = 0; i < s.options.length; i++) {
                        if (inside(mx, my, panelX + 9 + (i % 7) * 18, y + 14 + (i / 7) * 17, 16, 16)) s.value = i;
                    }
                } else if (my >= y + 13) {
                    s.value = Math.min(s.options.length - 1, (int) ((my - y - 13) / 12));
                }
            }
            y += rowHeight(s) + 4;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        lastX = mx;
        lastY = my;
        if (selected != null && clickPanel(mx, my)) return true;
        int x = left(), y = top();
        for (int i = 0; i < SIDE.length; i++) {
            if (inside(mx, my, x + 6, y + 46 + i * 18, LEFT - 12, 15)) {
                tab = i;
                scroll = 0;
                search = "";
                return true;
            }
        }
        for (int i = 0; i < TOOLS.length; i++) {
            if (!inside(mx, my, x + 6, y + H - 76 + i * 17, LEFT - 12, 15)) continue;
            switch (i) {
                case 0 -> client.setScreen(new HudEditScreen());
                case 1 -> client.setScreen(new BindsScreen(this));
                case 2 -> client.setScreen(new ConfigScreen(this));
                default -> status = Optimizer.apply();
            }
            return true;
        }
        List<Module> list = shown();
        for (int i = 0; i < list.size() && inside(mx, my, x + LEFT, y + 24, W - LEFT, H - 30); i++) {
            Module m = list.get(i);
            int cx = x + LEFT + 8 + (i % 2) * (CARD_W + 6), cy = y + 26 + (i / 2) * (CARD_H + 4) - scroll;
            if (!inside(mx, my, cx, cy, CARD_W, CARD_H)) continue;
            if (button == 0 && mx < cx + CARD_W - 46 || button == 0 && mx >= cx + CARD_W - 26) {
                m.enabled = !m.enabled;
            } else if (!m.settings.isEmpty()) {
                selected = m;
                panelScroll = 0;
                Ui.reset("side" + m.id);
                if (panelX < 0) {
                    panelX = Math.min(width - PW, x + W + 6);
                    panelY = y;
                }
            }
            return true;
        }
        if (inside(mx, my, x, y, W, 22)) {
            grab = 1;
            return true;
        }
        for (Module m : Module.ALL) {
            if (m.w > 0 && m.enabled && inside(mx, my, m.x, m.y, (int) (m.w * m.scale), (int) (m.h * m.scale))) {
                client.setScreen(new HudEditScreen());
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (slider != null) {
            setSlider(mx);
            return true;
        }
        int stepX = (int) mx - (int) lastX, stepY = (int) my - (int) lastY;
        lastX = mx;
        lastY = my;
        if (grab == 1) {
            windowX += stepX;
            windowY += stepY;
        } else if (grab == 2) {
            panelX += stepX;
            panelY += stepY;
        }
        return grab != 0;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        grab = 0;
        slider = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int step = (int) (vertical * 18);
        if (selected != null && inside(mx, my, panelX, panelY, PW, Math.min(height - 8, panelHeight()))) {
            int max = Math.max(0, panelHeight() - (height - 8));
            panelScroll = Math.max(0, Math.min(max, panelScroll - step));
        } else {
            int max = Math.max(0, (shown().size() + 1) / 2 * (CARD_H + 4) - (H - 34));
            scroll = Math.max(0, Math.min(max, scroll - step));
        }
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (search.length() < 14) {
            search += chr;
            scroll = 0;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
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
