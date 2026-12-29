package com.aurora.visuals;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

public class ProfilesScreen extends AuroraScreen {
    private TextFieldWidget name;

    public ProfilesScreen(Screen parent) {
        super(parent);
    }

    @Override
    protected void init() {
        name = field(46, "Ник");
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        Ui.center(c, "Профили (офлайн-ники). Сейчас: " + client.getSession().getUsername(), width / 2, 20, -1);
        Ui.center(c, "Только для серверов без проверки лицензии", width / 2, 32, 0xFFB9B4D8);
        button(c, "Добавить и выбрать", width / 2 - 100, 70, 200, mx, my);
        List<String> names = Profiles.list();
        for (int i = 0; i < Math.min(5, names.size()); i++) {
            button(c, names.get(i), width / 2 - 100, 100 + i * 25, 172, mx, my);
            button(c, "x", width / 2 + 78, 100 + i * 25, 22, mx, my);
        }
        button(c, "Мой лицензионный аккаунт", width / 2 - 100, height - 52, 200, mx, my);
        button(c, "Назад", width / 2 - 100, height - 27, 200, mx, my);
        Ui.center(c, status, width / 2, 230, 0xFF7CFFB0);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        List<String> names = Profiles.list();
        if (over(mx, my, width / 2 - 100, 70, 200, 22)) {
            String n = name.getText().trim();
            if (!n.matches("[A-Za-z0-9_]{3,16}")) {
                status = "Ник: 3-16 символов, латиница, цифры и _";
                return true;
            }
            if (!names.contains(n)) names.add(0, n);
            Profiles.save(names);
            Profiles.use(n);
            status = "Выбран " + n;
            return true;
        }
        for (int i = 0; i < Math.min(5, names.size()); i++) {
            if (over(mx, my, width / 2 - 100, 100 + i * 25, 172, 22)) {
                Profiles.use(names.get(i));
                status = "Выбран " + names.get(i);
                return true;
            }
            if (over(mx, my, width / 2 + 78, 100 + i * 25, 22, 22)) {
                names.remove(i);
                Profiles.save(names);
                return true;
            }
        }
        if (over(mx, my, width / 2 - 100, height - 52, 200, 22)) {
            Profiles.restore();
            status = "Возвращён основной аккаунт";
            return true;
        }
        if (over(mx, my, width / 2 - 100, height - 27, 200, 22)) {
            close();
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }
}
