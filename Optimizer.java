package com.aurora.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;

/** Подбирает настройки по памяти и числу потоков процессора. Видеокарту не измеряет. */
public class Optimizer {
    static String apply() {
        MinecraftClient mc = MinecraftClient.getInstance();
        GameOptions o = mc.options;
        int cores = Runtime.getRuntime().availableProcessors();
        long gb = Runtime.getRuntime().maxMemory() / (1L << 30);
        int level = cores <= 4 || gb < 3 ? 0 : cores <= 8 || gb < 6 ? 1 : 2;

        o.getViewDistance().setValue(new int[]{6, 10, 16}[level]);
        o.getSimulationDistance().setValue(new int[]{5, 8, 10}[level]);
        o.getGraphicsMode().setValue(level == 0 ? GraphicsMode.FAST : GraphicsMode.FANCY);
        o.getCloudRenderMode().setValue(level == 0 ? CloudRenderMode.OFF : CloudRenderMode.FAST);
        o.getEntityShadows().setValue(level > 0);
        o.getBiomeBlendRadius().setValue(level);
        o.getEntityDistanceScaling().setValue(new double[]{0.75, 1.0, 1.0}[level]);
        o.getEnableVsync().setValue(false);
        o.getMaxFps().setValue(new int[]{90, 165, 260}[level]);
        o.write();

        if (level == 0) {
            Modules.ambient.enabled = false;
            Modules.trail.enabled = false;
            Modules.weather.enabled = false;
            Config.save();
        }
        return new String[]{"Слабый ПК", "Средний ПК", "Мощный ПК"}[level] + ": настройки применены";
    }
}
