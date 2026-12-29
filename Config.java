package com.aurora.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aurora.json");
    /** Сюда можно класть готовые конфиги других игроков. */
    static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("aurora-configs");

    static void load() {
        try {
            Files.createDirectories(FOLDER);
        } catch (IOException e) {
            System.err.println("[Aurora] не создана папка конфигов: " + e);
        }
        if (Files.exists(FILE)) load(FILE);
    }

    static boolean load(Path file) {
        try {
            JsonObject root = new Gson().fromJson(Files.readString(file), JsonObject.class);
            for (Module m : Module.ALL) {
                JsonObject o = root.getAsJsonObject(m.id);
                if (o == null) continue;
                if (o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
                if (o.has("x")) m.x = o.get("x").getAsInt();
                if (o.has("y")) m.y = o.get("y").getAsInt();
                if (o.has("scale")) m.scale = o.get("scale").getAsFloat();
                for (Module.Setting s : m.settings) if (o.has(s.name)) s.set(o.get(s.name).getAsFloat());
            }
            return true;
        } catch (Exception e) {
            System.err.println("[Aurora] конфиг не прочитан: " + e);
            return false;
        }
    }

    static void save() {
        save(FILE);
    }

    static void save(Path file) {
        JsonObject root = new JsonObject();
        for (Module m : Module.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            o.addProperty("x", m.x);
            o.addProperty("y", m.y);
            o.addProperty("scale", m.scale);
            for (Module.Setting s : m.settings) o.addProperty(s.name, s.value);
            root.add(m.id, o);
        }
        try {
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(root));
        } catch (Exception e) {
            System.err.println("[Aurora] конфиг не сохранён: " + e);
        }
    }

    static List<Path> list() {
        try (Stream<Path> files = Files.list(FOLDER)) {
            return files.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }
}
