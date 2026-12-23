package de.meinmod.cosmetics;

import net.minecraft.util.math.MathHelper;

/** Animierte Cape-Bilder in 40 x 64 Bildpunkten (viermal so fein wie ein normales Cape). */
public final class CapeArt {
    public static final int W = 40, H = 64;

    private static final class Frame {
        long time = -1;
        final int[] pixels = new int[W * H];
    }

    private static final java.util.Map<Cosmetic, Frame> CACHE = new java.util.HashMap<>();

    /** Ein Bild wird nur 15-mal pro Sekunde neu berechnet und von allen geteilt. */
    public static int[] frame(Cosmetic c) {
        Frame f = CACHE.computeIfAbsent(c, key -> new Frame());
        long now = System.currentTimeMillis() / 66;
        if (f.time != now) {
            f.time = now;
            float t = (now % 100_000) * 1.32F;
            for (int y = 0; y < H; y++)
                for (int x = 0; x < W; x++)
                    f.pixels[y * W + x] = pixel(c, x, y, t) & 0xFFF0F0F0; // ähnliche Farben zusammenlegen
        }
        return f.pixels;
    }

    public static int pixel(Cosmetic c, int px, int py, float t) {
        float x = px / 2F, y = py / 2F; // 0..20 und 0..32
        float dx = x - 9.75F, dy = y - 15.5F;
        float r = MathHelper.sqrt(dx * dx + dy * dy), angle = (float) Math.atan2(dy, dx);
        int dark = c.color(0, t), main = c.color(1, t), light = c.color(2, t);
        int night = mix(0xFF07070E, dark, 0.35F);
        if (px < 2 || px >= W - 2 || py >= H - 2) return mix(main, light, wave(y * 0.4F - t * 0.2F));
        return switch (c.style()) {
            case 0 -> { // Phönix mit schlagenden Schwingen
                int bg = mix(night, dark, y / 32F);
                float beat = MathHelper.sin(t * 0.12F) * 2.5F;
                float ax = Math.abs(dx);
                float top = 11 - ax * 0.55F - beat * ax / 9, thick = 4.5F - ax * 0.3F + wave(ax * 2.6F) * 1.4F;
                if (ax < 9 && y > top && y < top + thick) bg = mix(light, main, (y - top) / thick);
                if (dx * dx / 3 + (y - 13) * (y - 13) / 14 < 1 || dx * dx + (y - 8.5F) * (y - 8.5F) < 2) bg = light;
                for (int i = -1; i <= 1; i++) {
                    float tail = i * (y - 16) * 0.3F + MathHelper.sin(y * 0.7F - t * 0.3F + i) * 0.5F;
                    if (y > 16 && y < 26 - Math.abs(i) * 2 && Math.abs(dx - tail) < 0.55F) bg = mix(light, main, (y - 16) / 8);
                }
                yield bg;
            }
            case 1 -> { // Gewitter
                float cloud = wave(x * 0.55F + t * 0.06F) * 3 + wave(x * 0.23F - t * 0.04F) * 3 + wave(x * 1.7F) * 0.8F;
                int strike = (int) (t / 14);
                boolean flash = t % 14 < 4;
                float bolt = 4 + (strike * 7) % 12 + MathHelper.sin(y * 1.7F + strike) * 1.3F + MathHelper.sin(y * 4.3F) * 0.5F;
                if (y < 5 + cloud) yield mix(0xFF2A2A3A, flash ? light : dark, y / 12F);
                float d = Math.abs(x - bolt);
                if (flash && d < 0.4F) yield 0xFFFFFFFF;
                if (flash && d < 2.5F) yield mix(main, night, d / 2.5F);
                if (((px * 3 + py - (int) (t * 3)) & 31) == 0) yield mix(night, main, 0.55F);
                yield flash ? mix(night, dark, 0.7F) : night;
            }
            case 2 -> { // Lava
                float v = wave(x * 0.5F + wave(y * 0.3F - t * 0.07F) * 3) * wave(y * 0.35F - t * 0.12F + x * 0.2F);
                v += wave(x * 1.9F + y * 1.3F) * 0.08F;
                yield v > 0.55F ? mix(main, light, (v - 0.55F) * 2.2F) : mix(night, main, v * v * 2);
            }
            case 3 -> { // Galaxie
                float arm = wave(angle * 2 + r * 0.6F - t * 0.08F);
                int bg = mix(night, main, arm * arm - r / 18F);
                bg = mix(bg, light, 1 - r / 4);
                if ((px * 31 + py * 17) % 67 == 0) bg = mix(bg, 0xFFFFFFFF, wave(t * 0.2F + px + py));
                yield bg;
            }
            case 4 -> { // Matrix-Regen
                int column = px / 3;
                float head = (t * (0.3F + (column * 7 % 5) * 0.09F) + column * 13) % 44;
                float trail = head - y;
                boolean glyph = px % 3 != 2 && ((px * 5 + py * 3 + (int) (t / 4)) % 7) > 2 && py % 4 != 3;
                if (!glyph || trail < 0 || trail > 13) yield night;
                yield trail < 1 ? light : mix(main, night, trail / 13F);
            }
            case 5 -> { // Aurora
                int sky = night;
                for (int i = 0; i < 3; i++) {
                    float band = 6 + i * 4 + MathHelper.sin(x * 0.35F + t * 0.07F + i * 2) * 3 + MathHelper.sin(x * 0.8F - t * 0.05F);
                    float glow = y < band ? 1 - (band - y) / 7F : 1 - (y - band) / 1.5F;
                    sky = mix(sky, i == 1 ? light : main, glow * (0.4F + 0.4F * wave(x * 2.3F + t * 0.1F + i)));
                }
                if ((px * 13 + py * 29) % 101 == 0) sky = 0xFFFFFFFF;
                float hill = 26 + MathHelper.sin(x * 0.4F) * 2 + Math.abs(MathHelper.sin(x * 2.2F));
                yield y > hill ? 0xFF05050A : sky;
            }
            case 6 -> { // Neon-Sonne mit laufendem Gitter
                if (y < 19) {
                    float sun = MathHelper.sqrt(dx * dx + (y - 11) * (y - 11));
                    boolean cut = y > 10 && (y + t * 0.1F) % 2 < 0.6F;
                    int sky = mix(night, dark, y / 19F);
                    if (sun < 6.5F && !cut) yield mix(light, main, (y - 5) / 12F);
                    yield mix(sky, main, (1 - (sun - 6.5F) / 4) * 0.35F);
                }
                float depth = 40F / (y - 17.5F);
                boolean line = (depth + t * 0.12F) % 3 < 0.45F || Math.abs(dx * depth) % 9 < 0.9F;
                yield line ? mix(main, light, (y - 19) / 13) : night;
            }
            case 7 -> { // Ozean
                float surface = 12 + MathHelper.sin(x * 0.45F + t * 0.15F) * 1.8F + MathHelper.sin(x * 1.3F - t * 0.1F) * 0.6F;
                if (y < surface) yield mix(night, light, y / 30F);
                if (y < surface + 0.8F) yield 0xFFFFFFFF;
                int water = mix(main, night, (y - surface) / 20F);
                water = mix(water, light, (wave(x * 1.2F + wave(y + t * 0.1F) * 3) - 0.8F) * 2);
                for (int i = 0; i < 6; i++) {
                    float bx = 2 + i * 3.2F + MathHelper.sin(t * 0.1F + i), by = 31 - (t * 0.22F + i * 7) % 18;
                    float d = (x - bx) * (x - bx) + (y - by) * (y - by);
                    if (d < 0.9F && d > 0.3F) water = light;
                }
                yield water;
            }
            case 8 -> { // Schneefall mit Bergen
                int bg = mix(night, main, y / 40F);
                float peak = 19 + Math.abs((x * 1.3F) % 10 - 5) * 1.4F;
                if (y > peak) bg = y < peak + 1.5F ? light : mix(dark, night, 0.4F);
                for (int i = 0; i < 24; i++) {
                    float sx = (i * 7.3F) % 20 + MathHelper.sin(t * 0.08F + i), sy = (t * (0.12F + i % 3 * 0.06F) + i * 5.7F) % 32;
                    if ((x - sx) * (x - sx) + (y - sy) * (y - sy) < 0.2F + i % 3 * 0.12F) bg = 0xFFFFFFFF;
                }
                yield bg;
            }
            case 9 -> { // Portal
                float swirl = wave(angle * 3 + r - t * 0.25F);
                float edge = Math.abs(r - 9.5F);
                if (r > 9.5F) yield mix(night, main, 1 - edge / 2.5F);
                yield mix(mix(dark, main, swirl), light, (swirl - 0.6F) * 2 + 1 - r / 4);
            }
            case 10 -> { // Pulsierendes Herz
                float beat = wave(t * 0.3F);
                float size = 6 + beat * beat * 1.3F;
                float hx = dx / size, hy = -(y - 14) / size;
                float a = hx * hx + hy * hy - 0.6F;
                float inside = a * a * a - hx * hx * hy * hy * hy;
                int bg = mix(night, dark, beat * (1 - r / 16F));
                if (inside < 0) yield mix(main, light, (hy - 0.1F) * 1.5F);
                yield mix(bg, main, (1 - inside * 8) * 0.5F);
            }
            case 11 -> { // Inferno
                float flame = (32 - y) / 32F + wave(x * 0.9F + t * 0.25F) * 0.22F + wave(x * 2.1F - t * 0.4F + y * 0.5F) * 0.18F;
                yield flame < 0.55F ? mix(light, main, flame * 1.8F) : flame < 0.95F
                        ? mix(main, dark, (flame - 0.55F) * 2.5F) : mix(dark, night, (flame - 0.95F) * 4);
            }
            case 12 -> { // Kometen
                int sky = night;
                if ((px * 19 + py * 7) % 89 == 0) sky = mix(sky, light, wave(t * 0.15F + px));
                for (int i = 0; i < 5; i++) {
                    float head = (t * (0.35F + i * 0.07F) + i * 17) % 52 - 8;
                    float trail = head - y;
                    float cx = 2 + i * 4.3F - trail * 0.35F;
                    if (trail >= 0 && trail < 11) sky = mix(sky, main, (1 - trail / 11) * (1.3F - Math.abs(x - cx)));
                    if ((x - cx) * (x - cx) + trail * trail < 0.8F) sky = 0xFFFFFFFF;
                }
                yield sky;
            }
            default -> { // Wirbel
                float v = wave(angle * 4 + r * 0.8F - t * 0.2F);
                yield v > 0.7F ? mix(main, light, (v - 0.7F) * 3.3F) : mix(night, main, v * 1.4F);
            }
        };
    }

    private static float wave(float a) {
        return 0.5F + 0.5F * MathHelper.sin(a);
    }

    static int mix(int a, int b, float p) {
        p = MathHelper.clamp(p, 0, 1);
        int r = (int) MathHelper.lerp(p, a >> 16 & 255, b >> 16 & 255);
        int g = (int) MathHelper.lerp(p, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) MathHelper.lerp(p, a & 255, b & 255);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
}
