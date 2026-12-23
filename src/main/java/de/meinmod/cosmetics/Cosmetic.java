package de.meinmod.cosmetics;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.*;

public enum Cosmetic {
    WINGS("Flügel"), CAPE("Cape"), HEADBAND("Stirnband"), LIGHTNING("Blitz-Aura");

    public final String title;
    public boolean equipped;

    Cosmetic(String title) { this.title = title; }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cosmetics.txt");
    }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            var lines = Files.readAllLines(file());
            for (Cosmetic c : values()) c.equipped = lines.contains(c.name());
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static void save() {
        try {
            var lines = java.util.Arrays.stream(values()).filter(c -> c.equipped).map(Enum::name).toList();
            Files.write(file(), lines);
        } catch (IOException e) { e.printStackTrace(); }
    }
}
