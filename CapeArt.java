package de.meinmod.cosmetics;

import net.minecraft.util.math.MathHelper;

/** Animierte Cape-Bilder: liefert für jeden Bildpunkt (20 x 32) die Farbe zum Zeitpunkt t. */
public final class CapeArt {
    public static final int W = 20, H = 32;

    private static final String[] BIRD = {
            "#..........#", "##........##", "###..++..###", ".###++++###.", "..###++###..", "...######...",
            "....#++#....", "....####....", "...#.##.#...", "..#..##..#..", ".....#......"};
    private static final String[] HEART = {
            ".##....##.", "#++#..#++#", "#+++##+++#", "#++++++++#", ".#++++++#.", "..#++++#..", "...#++#...", "....##...."};

    public static int pixel(Cosmetic c, int x, int y, float t) {
        int dark = c.color(0, t), main = c.color(1, t), light = c.color(2, t);
        int night = mix(0xFF07070E, dark, 0.35F);
        if (x == 0 || x == W - 1 || y == H - 1) return mix(main, light, wave(y * 0.4F - t * 0.2F));
        return switch (c.style()) {
            case 0 -> { // Phönix
                int bg = mix(night, dark, y / (float) H);
                if (((x * 7 + 3) % 11 + y + (int) (t * 0.4F)) % 17 == 0) bg = mix(bg, main, 0.8F);
                yield sprite(BIRD, x - 4, y - 9 - (int) (wave(t * 0.08F) * 2), bg, main, light);
            }
            case 1 -> { // Gewitter
                float cloud = wave(x * 0.55F + t * 0.06F) * 3 + wave(x * 0.23F - t * 0.04F) * 3;
                int strike = (int) (t / 14);
                boolean flash = t % 14 < 4;
                int bolt = 4 + (strike * 7) % 12 + (int) (MathHelper.sin(y * 1.7F + strike) * 2);
                if (y < 5 + cloud) yield mix(0xFF2A2A3A, flash ? light : dark, y / 12F);
                if (flash && Math.abs(x - bolt) == 0) yield light;
                if (flash && Math.abs(x - bolt) == 1) yield main;
                if ((x * 5 + y - (int) (t * 1.5F) & 15) == 0) yield mix(night, main, 0.5F);
                yield flash ? mix(night, dark, 0.7F) : night;
            }
            case 2 -> { // Lava
                float v = wave(x * 0.5F + wave(y * 0.3F - t * 0.07F) * 3) * wave(y * 0.35F - t * 0.12F + x * 0.2F);
                yield v > 0.55F ? mix(main, light, (v - 0.55F) * 2.2F) : mix(night, main, v * v * 2);
            }
            case 3 -> { // Galaxie
                float dx = x - 9.5F, dy = (y - 15) * 0.75F;
                float r = MathHelper.sqrt(dx * dx + dy * dy);
                float arm = wave((float) Math.atan2(dy, dx) * 2 + r * 0.6F - t * 0.08F);
                int bg = mix(night, main, Math.max(0, arm - r / 16F));
                if ((x * 31 + y * 17) % 23 == 0) bg = mix(bg, 0xFFFFFFFF, wave(t * 0.2F + x + y));
                yield r < 2 ? light : bg;
            }
            case 4 -> { // Matrix-Regen
                float head = (t * (0.25F + (x * 7 % 5) * 0.08F) + x * 13) % (H + 10);
                float trail = head - y;
                if (trail < 0 || trail > 10 || x % 2 == 0) yield night;
                yield trail < 1 ? light : mix(main, night, trail / 10F);
            }
            case 5 -> { // Aurora
                float band = 9 + MathHelper.sin(x * 0.35F + t * 0.07F) * 4 + MathHelper.sin(x * 0.8F - t * 0.05F) * 2;
                float glow = Math.max(0, 1 - Math.abs(y - band) / 7F);
                int sky = mix(night, main, glow * (0.6F + 0.4F * wave(x * 1.3F + t * 0.1F)));
                if ((x * 13 + y * 29) % 41 == 0) sky = 0xFFFFFFFF;
                float hill = 26 + MathHelper.sin(x * 0.4F) * 2;
                yield y > hill ? 0xFF05050A : sky;
            }
            case 6 -> { // Synthwave: Sonne und laufendes Gitter
                if (y < 18) {
                    float dx = x - 9.5F, dy = y - 11;
                    boolean sun = dx * dx + dy * dy < 42 && !(y > 10 && (y + (int) (t * 0.2F)) % 3 == 0);
                    yield sun ? mix(light, main, (y - 4) / 13F) : mix(night, dark, y / 18F);
                }
                float depth = 40F / (y - 16);
                boolean line = (depth + t * 0.12F) % 3 < 0.6F || Math.abs((x - 9.5F) * depth) % 9 < 1.4F;
                yield line ? main : night;
            }
            case 7 -> { // Ozean
                float surface = 12 + MathHelper.sin(x * 0.45F + t * 0.15F) * 2;
                if (y < surface) yield mix(night, light, y / 30F);
                if (y < surface + 1.5F) yield light;
                int water = mix(main, night, (y - surface) / 22F);
                for (int i = 0; i < 5; i++) {
                    int bx = 3 + i * 3 + (int) (MathHelper.sin(t * 0.1F + i) * 1.5F);
                    int by = H - 2 - (int) ((t * 0.25F + i * 7) % 18);
                    if (x == bx && y == by) water = light;
                }
                yield water;
            }
            case 8 -> { // Schneefall
                int bg = mix(night, main, y / 40F);
                float fall = y - t * (0.12F + (x % 3) * 0.06F) + x * 5.7F;
                if (Math.floorMod((int) Math.floor(fall), 9) == 0 && x % 2 == 0) bg = 0xFFFFFFFF;
                yield y > 27 + MathHelper.sin(x * 0.5F) ? light : bg;
            }
            case 9 -> { // Portal
                float dx = x - 9.5F, dy = (y - 15.5F) * 0.65F;
                float r = MathHelper.sqrt(dx * dx + dy * dy);
                float swirl = wave((float) Math.atan2(dy, dx) * 3 + r - t * 0.25F);
                yield r > 9 ? night : mix(mix(dark, main, swirl), light, Math.max(0, swirl - 0.6F) * 2);
            }
            case 10 -> { // Pulsierendes Herz
                float beat = wave(t * 0.3F);
                int bg = mix(night, dark, beat * (1 - Math.abs(y - 15) / 16F));
                yield sprite(HEART, x - 5, y - 11, bg, main, mix(main, light, beat));
            }
            case 11 -> { // Inferno
                float flame = (H - y) / (float) H + wave(x * 0.9F + t * 0.25F) * 0.22F + wave(x * 2.1F - t * 0.4F + y * 0.5F) * 0.18F;
                yield flame < 0.5F ? light : flame < 0.75F ? main : flame < 0.95F ? dark : night;
            }
            case 12 -> { // Kometen
                int sky = night;
                for (int i = 0; i < 4; i++) {
                    float head = (t * (0.35F + i * 0.07F) + i * 17) % 52 - 8;
                    float trail = head - y;
                    int cx = (3 + i * 5) - (int) (trail * 0.35F);
                    if (trail >= 0 && trail < 9 && x == cx) sky = trail < 1.5F ? 0xFFFFFFFF : mix(main, night, trail / 9F);
                }
                if ((x * 19 + y * 7) % 37 == 0) sky = mix(sky, light, wave(t * 0.15F + x));
                yield sky;
            }
            default -> { // Wirbel
                float dx = x - 9.5F, dy = y - 15.5F;
                float v = wave((float) Math.atan2(dy, dx) * 4 + MathHelper.sqrt(dx * dx + dy * dy) * 0.8F - t * 0.2F);
                yield v > 0.7F ? light : mix(night, main, v);
            }
        };
    }

    private static int sprite(String[] art, int x, int y, int background, int main, int light) {
        if (y < 0 || y >= art.length || x < 0 || x >= art[y].length()) return background;
        char p = art[y].charAt(x);
        return p == '#' ? main : p == '+' ? light : background;
    }

    private static float wave(float a) {
        return 0.5F + 0.5F * MathHelper.sin(a);
    }

    private static int mix(int a, int b, float p) {
        p = MathHelper.clamp(p, 0, 1);
        int r = (int) MathHelper.lerp(p, a >> 16 & 255, b >> 16 & 255);
        int g = (int) MathHelper.lerp(p, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) MathHelper.lerp(p, a & 255, b & 255);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
}
