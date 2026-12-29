package com.aurora.visuals;

import com.aurora.visuals.mixin.SessionAccessor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

/** Офлайн-ники. Работают только на серверах с online-mode=false; лицензию не заменяют. */
public class Profiles {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aurora-profiles.txt");
    private static Session original;

    static List<String> list() {
        try {
            return new ArrayList<>(Files.exists(FILE) ? Files.readAllLines(FILE) : List.of());
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    static void save(List<String> names) {
        try {
            Files.write(FILE, names);
        } catch (IOException e) {
            System.err.println("[Aurora] профили не сохранены: " + e);
        }
    }

    static void use(String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (original == null) original = mc.getSession();
        UUID id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        ((SessionAccessor) mc).aurora$setSession(new Session(name, id, "0", Optional.empty(), Optional.empty(),
                Session.AccountType.LEGACY));
    }

    static void restore() {
        if (original != null) ((SessionAccessor) MinecraftClient.getInstance()).aurora$setSession(original);
    }
}
