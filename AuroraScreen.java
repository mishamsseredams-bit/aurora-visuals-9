package com.aurora.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** База для своих экранов: фон и анимированные кнопки. */
public abstract class AuroraScreen extends Screen {
    protected final Screen parent;
    protected final long opened = System.currentTimeMillis();
    protected String status = "";

    protected AuroraScreen(Screen parent) {
        super(Text.literal("Aurora"));
        this.parent = parent;
    }

    protected TextFieldWidget field(int y, String hint) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, width / 2 - 100, y, 200, 18, Text.literal(hint));
        f.setMaxLength(24);
        addDrawableChild(f);
        return f;
    }

    protected void button(DrawContext c, String label, int x, int y, int w, int mx, int my) {
        float hover = Ui.anim(getClass().getSimpleName() + label + y, over(mx, my, x, y, w, 22) ? 1 : 0, 0);
        int grow = Math.round(hover * 3);
        Ui.rounded(c, x - grow, y, w + grow * 2, 22, Ui.mix(0xB0181826, 0xF07C5CFF, hover));
        Ui.center(c, label, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    protected static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        if (client.world != null && !Modules.background.enabled) super.renderBackground(c, mx, my, delta);
        else Backdrop.render(c, width, height);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
