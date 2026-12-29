package com.aurora.visuals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;

/** Клавиша выбирает предмет в хотбаре. Инвентарь мод не перекладывает и ничего не использует. */
public class Binds {
    record Entry(String name, Item item, RegistryEntry<StatusEffect> effect) {
    }

    static final List<Entry> ENTRIES = List.of(
            new Entry("Элитры", Items.ELYTRA, null),
            new Entry("Гэпл", Items.GOLDEN_APPLE, null),
            new Entry("Зачарованное яблоко", Items.ENCHANTED_GOLDEN_APPLE, null),
            new Entry("Булава", Items.MACE, null),
            new Entry("Заряд ветра", Items.WIND_CHARGE, null),
            new Entry("Эндер-перл", Items.ENDER_PEARL, null),
            new Entry("Зелье лечения", null, StatusEffects.INSTANT_HEALTH),
            new Entry("Зелье регенерации", null, StatusEffects.REGENERATION),
            new Entry("Зелье силы", null, StatusEffects.STRENGTH),
            new Entry("Зелье скорости", null, StatusEffects.SPEED));

    static final int[] KEYS = new int[ENTRIES.size()];
    private static final boolean[] DOWN = new boolean[ENTRIES.size()];
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aurora-binds.txt");

    static void load() {
        java.util.Arrays.fill(KEYS, -1);
        try {
            if (!Files.exists(FILE)) return;
            List<String> lines = Files.readAllLines(FILE);
            for (int i = 0; i < Math.min(KEYS.length, lines.size()); i++) KEYS[i] = Integer.parseInt(lines.get(i).trim());
        } catch (IOException | NumberFormatException e) {
            System.err.println("[Aurora] бинды не прочитаны: " + e);
        }
    }

    static void save() {
        try {
            Files.write(FILE, java.util.Arrays.stream(KEYS).mapToObj(String::valueOf).toList());
        } catch (IOException e) {
            System.err.println("[Aurora] бинды не сохранены: " + e);
        }
    }

    private static boolean matches(ItemStack s, Entry e) {
        if (e.item() != null) return s.isOf(e.item());
        if (!s.isOf(Items.POTION) && !s.isOf(Items.SPLASH_POTION)) return false;
        PotionContentsComponent potion = s.get(DataComponentTypes.POTION_CONTENTS);
        if (potion == null) return false;
        for (StatusEffectInstance effect : potion.getEffects()) {
            if (effect.getEffectType().equals(e.effect())) return true;
        }
        return false;
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        for (int i = 0; i < KEYS.length; i++) {
            boolean down = KEYS[i] >= 0 && mc.currentScreen == null
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), KEYS[i]);
            if (down && !DOWN[i]) select(mc, ENTRIES.get(i));
            DOWN[i] = down;
        }
    }

    private static void select(MinecraftClient mc, Entry e) {
        for (int slot = 0; slot < 9; slot++) {
            if (matches(mc.player.getInventory().getStack(slot), e)) {
                mc.player.getInventory().selectedSlot = slot;
                return;
            }
        }
        mc.player.sendMessage(Text.literal(e.name() + ": нет в хотбаре"), true);
    }
}
