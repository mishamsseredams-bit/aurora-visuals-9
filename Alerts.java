package com.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Только предупреждает: сам ничего не ест и не пьёт. */
public class Alerts {
    private static String shown = "";

    private static ItemStack find(ClientPlayerEntity pl, Item item) {
        for (int i = 0; i < pl.getInventory().size(); i++) {
            ItemStack s = pl.getInventory().getStack(i);
            if (s.isOf(item)) return s;
        }
        return null;
    }

    private static ItemStack findRegenPotion(ClientPlayerEntity pl) {
        for (int i = 0; i < pl.getInventory().size(); i++) {
            ItemStack s = pl.getInventory().getStack(i);
            if (!s.isOf(Items.POTION) && !s.isOf(Items.SPLASH_POTION)) continue;
            PotionContentsComponent potion = s.get(DataComponentTypes.POTION_CONTENTS);
            if (potion == null) continue;
            for (StatusEffectInstance e : potion.getEffects()) {
                if (e.getEffectType().equals(StatusEffects.REGENERATION)) return s;
            }
        }
        return null;
    }

    static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Module m = Modules.alerts;
        ClientPlayerEntity pl = mc.player;
        if (pl == null || mc.options.hudHidden || !m.enabled
                || !pl.isAlive() || pl.isCreative() || pl.isSpectator()) {
            shown = "";
            return;
        }
        boolean editing = mc.currentScreen instanceof MenuScreen || mc.currentScreen instanceof HudEditScreen;
        float hp = pl.getHealth();
        String text = "";
        ItemStack icon = null;
        if (hp <= m.get("Зач. яблоко HP") && (icon = find(pl, Items.ENCHANTED_GOLDEN_APPLE)) != null) {
            text = "Съешьте зачарованное яблоко!";
        } else if (hp <= m.get("Гэпл HP") && (icon = find(pl, Items.GOLDEN_APPLE)) != null) {
            text = "Съешьте гэпл!";
        } else if (hp <= m.get("Зелье HP") && !pl.hasStatusEffect(StatusEffects.REGENERATION)
                && (icon = findRegenPotion(pl)) != null) {
            text = "Используйте зелье регенерации!";
        }

        boolean preview = text.isEmpty() && editing;
        // звук только когда появляется новое предупреждение
        if (!text.equals(shown) && !text.isEmpty() && m.get("Звук") == 1) {
            mc.getSoundManager().play(PositionedSoundInstance.master(
                    SoundEvent.of(Identifier.of("aurora", "bell")), 1f, 1f));
        }
        shown = text;
        if (preview) {
            text = "Уведомление о лечении";
            icon = new ItemStack(Items.GOLDEN_APPLE);
        }
        if (text.isEmpty() || icon == null) return;

        int w = Ui.width(text) + 34;
        boolean auto = m.x <= 0 && m.y <= 0; // пока не переместили: под прицелом
        int x = auto ? (c.getScaledWindowWidth() - w) / 2 : m.x;
        int y = auto ? c.getScaledWindowHeight() / 2 + 24 : m.y;
        m.w = w;
        m.h = 22;
        if (auto && editing) {
            m.x = x;
            m.y = y;
        }
        Hud.rounded(c, x, y, w, 22, Hud.BG);
        c.drawItem(icon, x + 5, y + 3);
        Ui.text(c, text, x + 26, y + 7, m.getColor());
    }
}
