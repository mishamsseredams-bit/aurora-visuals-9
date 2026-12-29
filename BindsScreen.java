package com.aurora.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class BindsScreen extends AuroraScreen {
    private int waiting = -1;

    public BindsScreen(Screen parent) {
        super(parent);
    }

    private int x(int i) {
        return width / 2 - 155 + (i % 2) * 160;
    }

    private int y(int i) {
        return 44 + (i / 2) * 26;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        Ui.center(c, "Бинды: нажмите на предмет, затем клавишу. Delete убирает.", width / 2, 22, -1);
        for (int i = 0; i < Binds.ENTRIES.size(); i++) {
            int key = Binds.KEYS[i];
            String value = waiting == i ? "..." : key < 0 ? "-"
                    : InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
            button(c, Binds.ENTRIES.get(i).name() + ": " + value, x(i), y(i), 150, mx, my);
        }
        button(c, "Назад", width / 2 - 75, height - 30, 150, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        for (int i = 0; i < Binds.ENTRIES.size(); i++) {
            if (over(mx, my, x(i), y(i), 150, 22)) {
                waiting = i;
                return true;
            }
        }
        if (over(mx, my, width / 2 - 75, height - 30, 150, 22)) close();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (waiting < 0) return super.keyPressed(key, scan, mods);
        if (key != GLFW.GLFW_KEY_ESCAPE) Binds.KEYS[waiting] = key == GLFW.GLFW_KEY_DELETE ? -1 : key;
        waiting = -1;
        Binds.save();
        return true;
    }
}
