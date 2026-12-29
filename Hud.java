package com.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class Hud {
    static final int BG = 0xE0101016, TEXT = 0xFFFFFFFF, DIM = 0xFF8C8C9C;

    private static boolean pushed;

    static void begin(DrawContext c, Module m) {
        end(c);
        c.getMatrices().push();
        pushed = true;
        float x = Math.max(0, m.x), y = m.y;
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(m.scale, m.scale, 1);
        c.getMatrices().translate(-x, -y, 0);
    }

    static void end(DrawContext c) {
        if (pushed) c.getMatrices().pop();
        pushed = false;
    }

    static void rounded(DrawContext c, int x, int y, int w, int h, int color) {
        Ui.rounded(c, x, y, w, h, color);
    }

    private static void panel(DrawContext c, Module m, int w, int h) {
        m.w = w;
        m.h = h;
        rounded(c, m.x, m.y, w, h, BG);
    }

    private static void list(DrawContext c, TextRenderer f, Module m, String title, java.util.List<String[]> rows) {
        int w = 110;
        for (String[] r : rows) w = Math.max(w, Ui.width(r[0]) + Ui.width(r[1]) + 24);
        panel(c, m, w, 18 + rows.size() * 11);
        Ui.text(c, "✦ " + title, m.x + 7, m.y + 5, m.getColor());
        int y = m.y + 18;
        for (String[] r : rows) {
            Ui.text(c, r[0], m.x + 7, y, TEXT);
            Ui.text(c, r[1], m.x + w - 7 - Ui.width(r[1]), y, DIM);
            y += 11;
        }
    }

    static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        TextRenderer f = mc.textRenderer;
        if (Modules.weather.enabled && Ground.flashing()) {
            c.fill(0, 0, c.getScaledWindowWidth(), c.getScaledWindowHeight(), 0x30E8E4FF);
        }
        boolean editing = mc.currentScreen instanceof MenuScreen || mc.currentScreen instanceof HudEditScreen;
        boolean hide = Modules.streamer.enabled;

        Module m = Modules.watermark;
        begin(c, m);
        if (m.enabled) {
            PlayerListEntry e = mc.player.networkHandler.getPlayerListEntry(mc.player.getUuid());
            String s = (hide ? "Player" : mc.player.getName().getString()) + "  |  "
                    + (e == null ? 0 : e.getLatency()) + " ms  |  " + mc.getCurrentFps() + " FPS  |  "
                    + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            int w = Ui.width("✦ Aurora  " + s) + 18;
            if (m.x < 0) m.x = (c.getScaledWindowWidth() - w) / 2;
            panel(c, m, w, 18);
            Ui.text(c, "✦ Aurora", m.x + 8, m.y + 5, m.getColor());
            Ui.text(c, s, m.x + 8 + Ui.width("✦ Aurora  "), m.y + 5, TEXT);
        }

        m = Modules.info;
        begin(c, m);
        if (m.enabled) {
            String s = hide ? "XYZ скрыто"
                    : "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
            panel(c, m, Ui.width(s) + 14, 18);
            Ui.text(c, s, m.x + 7, m.y + 5, TEXT);
        }

        m = Modules.targetHud;
        begin(c, m);
        LivingEntity t = Effects.target;
        if (m.enabled && (editing || t != null && t.isAlive() && Effects.visible(t) && System.currentTimeMillis() - Effects.lastHit < 3000)) {
            LivingEntity e = t != null && Effects.visible(t) ? t : mc.player;
            String name = hide && e == mc.player ? "Player" : e.getName().getString();
            int w = Math.max(130, Ui.width(name) + 80);
            float hp = e.getHealth();
            float shown = Ui.anim("targetHp", hp, hp);
            float fraction = Math.max(0, Math.min(1, shown / e.getMaxHealth()));
            panel(c, m, w, 40);
            if (e instanceof AbstractClientPlayerEntity p) {
                PlayerSkinDrawer.draw(c, p.getSkinTextures(), m.x + 6, m.y + 6, 28);
            } else {
                rounded(c, m.x + 6, m.y + 6, 28, 28, 0xFF26262F);
                Ui.center(c, "?", m.x + 20, m.y + 16, DIM);
            }
            Ui.text(c, name, m.x + 40, m.y + 8, TEXT);
            Ui.text(c, String.format("%.1f м", mc.player.distanceTo(e)), m.x + 40, m.y + 21, DIM);
            int color = Ui.mix(0xFFFF4A4A, m.getColor(), fraction * 1.5f);
            // кольцо вздрагивает, пока полоса догоняет здоровье
            float bump = Math.min(1.5f, Math.abs(shown - hp) * 0.4f);
            Ui.arc(c, m.x + w - 21, m.y + 20, 14 + bump, 3, 1, 0xFF30303C);
            Ui.arc(c, m.x + w - 21, m.y + 20, 14 + bump, 3, fraction, color);
            Ui.center(c, String.valueOf((int) Math.ceil(hp)), m.x + w - 21, m.y + 16, TEXT);
        }

        m = Modules.potions;
        begin(c, m);
        if (m.enabled && (editing || !mc.player.getStatusEffects().isEmpty())) {
            java.util.List<String[]> rows = new java.util.ArrayList<>();
            for (StatusEffectInstance s : mc.player.getStatusEffects()) {
                int sec = s.getDuration() / 20;
                rows.add(new String[]{s.getEffectType().value().getName().getString() + " " + (s.getAmplifier() + 1),
                        s.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60)});
            }
            list(c, f, m, "Potions", rows);
        }

        m = Modules.cooldowns;
        begin(c, m);
        if (m.enabled) {
            java.util.List<String[]> rows = new java.util.ArrayList<>();
            for (Item item : new Item[]{Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.GOLDEN_APPLE,
                    Items.ENCHANTED_GOLDEN_APPLE, Items.SHIELD, Items.WIND_CHARGE}) {
                ItemStack stack = new ItemStack(item);
                float p = mc.player.getItemCooldownManager().getCooldownProgress(stack, 0);
                if (p > 0) rows.add(new String[]{stack.getName().getString(), (int) (p * 100) + "%"});
            }
            if (editing || !rows.isEmpty()) list(c, f, m, "Cooldowns", rows);
        }

        m = Modules.totems;
        begin(c, m);
        if (m.enabled) {
            int count = 0;
            for (int i = 0; i < mc.player.getInventory().size(); i++) {
                ItemStack s = mc.player.getInventory().getStack(i);
                if (s.isOf(Items.TOTEM_OF_UNDYING)) count += s.getCount();
            }
            if (editing || count > 0) {
                panel(c, m, 40, 22);
                c.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), m.x + 3, m.y + 3);
                Ui.text(c, "x" + count, m.x + 22, m.y + 7, m.getColor());
            }
        }

        m = Modules.keys;
        begin(c, m);
        if (m.enabled) {
            m.w = 62;
            m.h = 58;
            GameOptions o = mc.options;
            key(c, m, o.forwardKey, "W", 21, 0, 20);
            key(c, m, o.leftKey, "A", 0, 20, 20);
            key(c, m, o.backKey, "S", 21, 20, 20);
            key(c, m, o.rightKey, "D", 42, 20, 20);
            key(c, m, o.attackKey, "ЛКМ", 0, 40, 30);
            key(c, m, o.useKey, "ПКМ", 32, 40, 30);
        }

        m = Modules.armor;
        begin(c, m);
        if (m.enabled) {
            boolean column = m.get("Вид") == 1;
            panel(c, m, column ? 52 : 100, column ? 82 : 32);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                ItemStack stack = mc.player.getEquippedStack(slots[i]);
                int sx = m.x + 4 + (column ? 0 : i * 24), sy = m.y + 3 + (column ? i * 20 : 0);
                c.drawItem(stack, sx, sy);
                c.drawStackOverlay(f, stack, sx, sy);
                if (!stack.isEmpty() && stack.isDamageable()) {
                    int left = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    int tint = Ui.mix(0xFFFF4A4A, 0xFF5CFF8A, left / 100f);
                    if (column) Ui.text(c, left + "%", sx + 20, sy + 4, tint);
                    else Ui.center(c, left + "%", sx + 8, sy + 17, tint);
                }
            }
        }

        end(c);
        int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
        m = Modules.crosshair;
        if (m.enabled && mc.options.getPerspective().isFirstPerson()) {
            int s = (int) m.get("Размер"), color = m.getColor();
            switch ((int) m.get("Форма")) {
                case 0 -> {
                    c.fill(cx - s - 2, cy, cx - 2, cy + 1, color);
                    c.fill(cx + 3, cy, cx + s + 3, cy + 1, color);
                    c.fill(cx, cy - s - 2, cx + 1, cy - 2, color);
                    c.fill(cx, cy + 3, cx + 1, cy + s + 3, color);
                }
                case 1 -> rounded(c, cx - 3, cy - 3, 6, 6, color);
                default -> {
                    for (int i = 0; i < 36; i++) {
                        int x = cx + (int) Math.round(Math.cos(i * Math.PI / 18) * s);
                        int y = cy + (int) Math.round(Math.sin(i * Math.PI / 18) * s);
                        c.fill(x, y, x + 1, y + 1, color);
                    }
                }
            }
        }

        m = Modules.marker;
        long age = System.currentTimeMillis() - Effects.lastHit;
        if (m.enabled && age < 250) {
            int color = Module.alpha(m.getColor(), (int) (255 * (1 - age / 250f)));
            for (int i = 3; i < 3 + (int) m.get("Размер"); i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        c.fill(cx + i * sx, cy + i * sy, cx + i * sx + 1, cy + i * sy + 1, color);
                    }
                }
            }
        }
    }

    private static void key(DrawContext c, Module m, KeyBinding k, String label, int dx, int dy, int w) {
        TextRenderer f = MinecraftClient.getInstance().textRenderer;
        rounded(c, m.x + dx, m.y + dy, w, 18, k.isPressed() ? m.getColor() : BG);
        Ui.center(c, label, m.x + dx + w / 2, m.y + dy + 5, TEXT);
    }
}
