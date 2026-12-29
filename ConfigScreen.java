package com.aurora.visuals;

import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Util;

public class ConfigScreen extends AuroraScreen {
    private TextFieldWidget name;
    private int page;

    public ConfigScreen(Screen parent) {
        super(parent);
    }

    @Override
    protected void init() {
        name = field(36, "Название");
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        Ui.center(c, "Конфиги: положите .json другого игрока в папку", width / 2, 18, -1);
        button(c, "Сохранить мой конфиг", width / 2 - 100, 60, 200, mx, my);
        List<Path> files = Config.list();
        for (int i = 0; i < 5 && page * 5 + i < files.size(); i++) {
            String file = files.get(page * 5 + i).getFileName().toString();
            button(c, file.substring(0, file.length() - 5), width / 2 - 100, 88 + i * 25, 200, mx, my);
        }
        button(c, "Открыть папку", width / 2 - 100, height - 52, 130, mx, my);
        button(c, "Ещё", width / 2 + 36, height - 52, 64, mx, my);
        button(c, "Назад", width / 2 - 100, height - 27, 200, mx, my);
        Ui.center(c, status, width / 2, height - 66, 0xFF7CFFB0);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        List<Path> files = Config.list();
        if (over(mx, my, width / 2 - 100, 60, 200, 22)) {
            String n = name.getText().replaceAll("[^\\p{L}\\p{N}_ -]", "").trim();
            if (n.isEmpty()) {
                status = "Введите название";
                return true;
            }
            Config.save(Config.FOLDER.resolve(n + ".json"));
            status = "Сохранено: " + n;
            return true;
        }
        for (int i = 0; i < 5 && page * 5 + i < files.size(); i++) {
            if (over(mx, my, width / 2 - 100, 88 + i * 25, 200, 22)) {
                boolean ok = Config.load(files.get(page * 5 + i));
                if (ok) Config.save();
                status = ok ? "Конфиг загружен" : "Файл повреждён";
                return true;
            }
        }
        if (over(mx, my, width / 2 - 100, height - 52, 130, 22)) {
            Util.getOperatingSystem().open(Config.FOLDER.toFile());
            return true;
        }
        if (over(mx, my, width / 2 + 36, height - 52, 64, 22)) {
            page = (page + 1) * 5 < files.size() ? page + 1 : 0;
            return true;
        }
        if (over(mx, my, width / 2 - 100, height - 27, 200, 22)) {
            close();
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }
}
