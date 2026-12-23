package de.meinmod.cosmetics;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.MathHelper;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public record Cosmetic(Category category, int style, int theme) {

    public enum Category {
        WINGS("Flügel", "Flamme", "Engel", "Drache", "Kristall", "Falter", "Feuer", "Wasser", "Sturm", "Klingen"),
        CAPE("Capes", "Phönix", "Gewitter", "Lava", "Galaxie", "Matrix", "Aurora", "Neon", "Ozean", "Schnee", "Portal", "Herz", "Inferno", "Komet", "Wirbel"),
        BAND("Bänder", "Ninja", "Puls", "Lauflicht", "Flammen", "Funken"),
        HAT("Hüte", "Halo", "Hörner", "Krone", "Zylinder", "Zauberhut"),
        AURA("Auren", "Feuer", "Wasser", "Blitz", "Eis", "Natur", "Schatten", "Orbit", "Ringe");

        public final String title;
        public final String[] styles;
        Category(String title, String... styles) { this.title = title; this.styles = styles; }
    }

    private static final String[] THEMES = {"Glut", "Frost", "Smaragd", "Amethyst", "Gold", "Rosen", "Schatten", "Himmel", "Regenbogen"};
    private static final int[][] COLORS = {
            {0x7A0C12, 0xFF5A14, 0xFFE27A}, {0x14508C, 0x49C4FF, 0xE8FBFF}, {0x0B5A32, 0x22D37A, 0xC8FFDD},
            {0x3B1466, 0x9B5DE5, 0xE6CCFF}, {0x8A5A00, 0xFFC22E, 0xFFF3B0}, {0x8C1B50, 0xFF5FA2, 0xFFD6E8},
            {0x0A0A10, 0x3A3A48, 0xB0B0C8}, {0x8FA8C8, 0xE6F0FF, 0xFFFFFF}};

    public static final List<Cosmetic> ALL = new ArrayList<>();
    public static final Map<Category, Cosmetic> EQUIPPED = new EnumMap<>(Category.class);

    static {
        for (Category c : Category.values())
            for (int s = 0; s < c.styles.length; s++)
                for (int t = 0; t < THEMES.length; t++) ALL.add(new Cosmetic(c, s, t));
    }

    /** Die passende Farbe, die im Filter "Original" gezeigt wird. */
    public int naturalTheme() {
        int[][] natural = {{0, 7, 6, 1, 3, 0, 1, 3, 2}, {0, 1, 0, 3, 2, 2, 5, 1, 1, 3, 5, 0, 4, 8},
                {0, 5, 1, 0, 4}, {4, 6, 4, 6, 3}, {0, 1, 1, 7, 2, 3, 4, 8}};
        return natural[category.ordinal()][style];
    }

    // Zusätzlicher Abstand für Stirnband und Hut, damit 3D-Skinlayer nichts verdecken
    public static float headSize = 5.2F;

    /** FPS-Modus: weniger Flächen, deutlich schneller. Standardmäßig an. */
    public static boolean fast = true;

    private static Path fastFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("cosmetics-fps.txt");
    }

    public static void toggleFast() {
        fast = !fast;
        try { Files.writeString(fastFile(), String.valueOf(fast)); }
        catch (IOException e) { e.printStackTrace(); }
    }

    private static Path sizeFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("cosmetics-size.txt");
    }

    public static void changeHeadSize(float amount) {
        headSize = MathHelper.clamp(headSize + amount, 4.7F, 6.2F);
        try { Files.writeString(sizeFile(), String.valueOf(headSize)); }
        catch (IOException e) { e.printStackTrace(); }
    }

    public String title() { return THEMES[theme] + " " + category.styles[style]; }

    public String id() { return category.name() + ":" + style + ":" + theme; }

    /** shade: 0 = dunkel, 1 = normal, 2 = hell */
    public int color(int shade, float time) {
        if (theme < COLORS.length) return 0xFF000000 | COLORS[theme][shade];
        float hue = (time * 0.006F + shade * 0.12F) % 1F;
        return 0xFF000000 | MathHelper.hsvToRgb(hue, shade == 2 ? 0.4F : 0.85F, shade == 0 ? 0.55F : 1F);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cosmetics.txt");
    }

    public static void load() {
        try {
            if (Files.exists(fastFile())) fast = Boolean.parseBoolean(Files.readString(fastFile()).trim());
            if (Files.exists(sizeFile())) headSize = Float.parseFloat(Files.readString(sizeFile()).trim());
            if (!Files.exists(file())) return;
            var lines = Files.readAllLines(file());
            for (Cosmetic c : ALL) if (lines.contains(c.id())) EQUIPPED.put(c.category, c);
        } catch (IOException | NumberFormatException e) { e.printStackTrace(); }
    }

    public static void toggle(Cosmetic c) {
        if (!EQUIPPED.remove(c.category, c)) EQUIPPED.put(c.category, c);
        try {
            Files.write(file(), EQUIPPED.values().stream().map(Cosmetic::id).toList());
        } catch (IOException e) { e.printStackTrace(); }
    }

    // Gespeicherte Kombinationen (Plätze 0 bis 4)
    private static Path outfit(int slot) {
        return FabricLoader.getInstance().getConfigDir().resolve("cosmetics-outfit" + slot + ".txt");
    }

    public static boolean hasOutfit(int slot) { return Files.exists(outfit(slot)); }

    public static void saveOutfit(int slot) {
        try {
            Files.write(outfit(slot), EQUIPPED.values().stream().map(Cosmetic::id).toList());
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static void loadOutfit(int slot) {
        if (!hasOutfit(slot)) return;
        try {
            var lines = Files.readAllLines(outfit(slot));
            EQUIPPED.clear();
            for (Cosmetic c : ALL) if (lines.contains(c.id())) EQUIPPED.put(c.category, c);
            Files.write(file(), lines);
        } catch (IOException e) { e.printStackTrace(); }
    }

    /** Das Aussehen eines anderen Spielers. */
    public record Look(List<Cosmetic> items, float headSize) {}

    public static final Map<UUID, Look> OTHERS = new HashMap<>();

    public static String myLook() {
        var parts = new ArrayList<>(EQUIPPED.values().stream().map(Cosmetic::id).toList());
        parts.add("size=" + headSize);
        return String.join(",", parts);
    }

    public static Look parseLook(String text) {
        var parts = Arrays.asList(text.split(","));
        float size = 5.2F;
        for (String part : parts) {
            if (!part.startsWith("size=")) continue;
            try { size = MathHelper.clamp(Float.parseFloat(part.substring(5)), 4.7F, 6.2F); }
            catch (NumberFormatException ignored) { }
        }
        return new Look(ALL.stream().filter(c -> parts.contains(c.id())).toList(), size);
    }
}
