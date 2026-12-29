package com.aurora.visuals;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public static final String[] COLORS = {"Фиолет", "Голубой", "Розовый", "Красный", "Зелёный", "Золотой", "Белый", "Радуга",
            "Серый", "Чёрный", "Оранжевый", "Синий", "Бирюза", "Лайм", "Малина", "Мята", "Небесный",
            "Лаванда", "Коралл", "Бордовый"};
    private static final int[] ARGB = {0xFF9B6BFF, 0xFF4FD8FF, 0xFFFF6BC1, 0xFFFF4A4A, 0xFF5CFF8A, 0xFFFFC94A, 0xFFFFFFFF, 0,
            0xFF9AA0AE, 0xFF15151B, 0xFFFF8A2A, 0xFF3D63FF, 0xFF1FD6C1, 0xFFB6FF2E, 0xFFE0246A, 0xFF9DFFD0,
            0xFF8FC9FF, 0xFFC7B3FF, 0xFFFF7F6E, 0xFF8E1B32};
    public static final List<Module> ALL = new ArrayList<>();

    public static class Setting {
        public final String name;
        public final float min, max, step;
        public final String[] options;
        public float value;

        Setting(String name, float value, float min, float max, float step, String[] options) {
            this.name = name;
            this.value = value;
            this.min = min;
            this.max = max;
            this.step = step;
            this.options = options;
        }

        public void set(float v) {
            float snapped = Math.round(v / step) * step;
            value = Math.max(min, Math.min(max, snapped));
        }

        public void cycle(int dir) {
            value = Math.floorMod((int) value + dir, options.length);
        }

        public String text() {
            if (options != null) return options[Math.floorMod((int) value, options.length)];
            return step >= 1 ? String.valueOf((int) value) : String.format("%.2f", value);
        }
    }

    public final String id, name, category;
    public final List<Setting> settings = new ArrayList<>();
    public boolean enabled, expanded;
    public float scale = 1;
    public int x, y, w, h; // позиция и размер (только для HUD)

    Module(String id, String name, String category, boolean enabled) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.enabled = enabled;
        ALL.add(this);
    }

    Module num(String n, float def, float min, float max, float step) {
        settings.add(new Setting(n, def, min, max, step, null));
        return this;
    }

    Module mode(String n, int def, String... options) {
        settings.add(new Setting(n, def, 0, options.length - 1, 1, options));
        return this;
    }

    Module color(int def) {
        return mode("Цвет", def, COLORS);
    }

    Module at(int px, int py) {
        x = px;
        y = py;
        return this;
    }

    Setting setting(String n) {
        for (Setting s : settings) if (s.name.equals(n)) return s;
        throw new IllegalArgumentException(n);
    }

    public float get(String n) {
        for (Setting s : settings) if (s.name.equals(n)) return s.value;
        return 0;
    }

    static int colorOf(int i) {
        if (i != 7 && i >= 0 && i < ARGB.length) return ARGB[i];
        float hue = (System.currentTimeMillis() % 4000) / 4000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
    }

    public int getColor() {
        int i = (int) get("Цвет");
        if (i != 7 && i >= 0 && i < ARGB.length) return ARGB[i];
        float hue = (System.currentTimeMillis() % 4000) / 4000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
    }

    public static int alpha(int color, int a) {
        return (color & 0xFFFFFF) | (Math.max(0, Math.min(255, a)) << 24);
    }
}
