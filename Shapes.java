package de.meinmod.cosmetics;

import net.minecraft.util.math.MathHelper;

/** Alle 3D-Formen in Minecraft-Pixeln. Wird im Spiel und für die Vorschaubilder benutzt. */
public final class Shapes {
    public interface Sink {
        /** Farbe a für die ersten zwei Ecken, Farbe b für die letzten zwei. */
        void quad(int a, int b, float x1, float y1, float z1, float x2, float y2, float z2,
                  float x3, float y3, float z3, float x4, float y4, float z4);
    }

    private static float sin(float a) { return MathHelper.sin(a); }
    private static float cos(float a) { return MathHelper.cos(a); }
    private static int alpha(int color, int a) { return (color & 0xFFFFFF) | a << 24; }

    // Flache Formen (z gemeinsam), 8 Zahlen: x1 y1 x2 y2 x3 y3 x4 y4
    private static void flat(Sink s, int a, int b, float z, float... p) {
        s.quad(a, b, p[0], p[1], z, p[2], p[3], z, p[4], p[5], z, p[6], p[7], z);
    }

    private static void diamond(Sink s, int color, float x, float y, float w, float h, float z) {
        flat(s, color, color, z, x, y - h, x + w, y, x, y + h, x - w, y);
    }

    private static void line(Sink s, int a, int b, float x1, float y1, float x2, float y2, float w1, float w2, float z) {
        float dx = x2 - x1, dy = y2 - y1, len = Math.max(0.01F, MathHelper.sqrt(dx * dx + dy * dy));
        float nx = -dy / len, ny = dx / len;
        flat(s, a, b, z, x1 + nx * w1, y1 + ny * w1, x1 - nx * w1, y1 - ny * w1,
                x2 - nx * w2, y2 - ny * w2, x2 + nx * w2, y2 + ny * w2);
    }

    // Eine Feder: dunkler Rand, Farbverlauf und heller Kiel
    private static void feather(Sink s, int rim, int base, int tip, int shaft,
                                float x, float y, float tx, float ty, float width, float z) {
        float mx = x + (tx - x) * 0.55F, my = y + (ty - y) * 0.55F;
        line(s, rim, rim, x, y, mx, my, width * 0.7F, width + 0.45F, z - 0.04F);
        line(s, rim, rim, mx, my, tx, ty, width + 0.45F, 0.15F, z - 0.04F);
        line(s, base, tip, x, y, mx, my, width * 0.5F, width, z);
        line(s, tip, tip, mx, my, tx, ty, width, 0, z);
        line(s, shaft, tip, x, y, mx, my, 0.22F, 0.12F, z + 0.04F);
    }

    /** Ein Flügel; side ist -1 oder 1. */
    public static void wing(Sink s, Cosmetic c, int side, float time) {
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        float k = side;
        switch (c.style()) {
            case 0, 1 -> { // Flamme (spitz) und Engel (weich), mit vielen Federn
                boolean angel = c.style() == 1;
                for (int layer = 0; layer < 3; layer++) {
                    int count = 14 - layer * 3;
                    for (int i = 0; i < count; i++) {
                        float p = i / (count - 1F), reach = 17 - layer * 3;
                        float x = k * p * reach, y = -sin(p * 2.5F) * (9 - layer * 1.5F) + layer;
                        float len = (angel ? 13 : 16) * (1 - layer * 0.27F) * (0.55F + 0.45F * sin(0.4F + p * 2.2F));
                        float tx = x + k * (1 + p * p * len * (angel ? 0.55F : 0.9F)) + sin(time * 0.2F + i) * 0.4F;
                        float ty = y + len * (1 - p * (angel ? 0.45F : 0.65F));
                        feather(s, dark, layer == 2 ? light : main, layer == 0 && !angel ? main : light,
                                light, x, y, tx, ty, angel ? 1.35F : 1.05F, layer * 0.2F);
                    }
                }
                line(s, dark, main, 0, 0, k * 8, -8.5F, 1.2F, 0.9F, 0.7F);
                line(s, main, dark, k * 8, -8.5F, k * 17, -4, 0.9F, 0.2F, 0.7F);
            }
            case 2 -> { // Drache mit Adern und Krallen
                float[][] tips = {{21, -9}, {20, 3}, {14, 9}, {7, 11}, {1, 7}};
                for (int i = 0; i < 4; i++) {
                    float[] p = tips[i], q = tips[i + 1];
                    float mx = k * (p[0] + q[0]) * 0.46F, my = (p[1] + q[1]) / 2 - 2.5F;
                    flat(s, main, dark, 0, k * 9, -8, k * p[0], p[1], mx, my, mx, my);
                    flat(s, main, dark, 0, k * 9, -8, mx, my, k * q[0], q[1], k * q[0], q[1]);
                    flat(s, main, main, 0, 0, 0, k * 9, -8, k * q[0], q[1], k * q[0], q[1]);
                    line(s, dark, main, k * 9, -8, mx, my, 0.25F, 0.1F, 0.08F);
                }
                for (int i = 0; i < 4; i++) line(s, light, dark, k * 9, -8, k * tips[i][0], tips[i][1], 0.6F, 0.15F, 0.15F);
                line(s, dark, light, 0, 0, k * 9, -8, 1.3F, 0.8F, 0.2F);
                line(s, light, light, k * 9, -8, k * 8, -12.5F, 0.7F, 0, 0.2F);
            }
            case 3 -> { // Kristall
                for (int i = 0; i < 9; i++) {
                    float x = k * (2 + i * 2.2F), y = -8 + Math.abs(i - 4) * 0.5F + sin(time * 0.15F + i) * 0.9F;
                    float len = 17 - Math.abs(i - 3) * 2.2F, tx = x + k * len * 0.35F;
                    flat(s, light, main, 0, x, y - 3, x + k * 1.3F, y, tx, y + len, x - k * 1.1F, y + 1);
                    flat(s, main, dark, 0.05F, x, y - 3, x, y - 3, tx, y + len, x - k * 1.1F, y + 1);
                    diamond(s, 0xFFFFFFFF, x, y + (time * 0.2F + i * 3) % len * 0.7F, 0.3F, 0.7F, 0.1F);
                }
            }
            case 4 -> { // Falter
                flat(s, dark, dark, -0.05F, 0, -1, k * 7, -13, k * 20, -11, k * 15, 2);
                flat(s, main, light, 0, k, -1.5F, k * 7.5F, -11.5F, k * 18.5F, -10, k * 14, 0.5F);
                flat(s, dark, dark, -0.05F, 0, 1, k * 14, 3, k * 12, 14, k * 3, 12);
                flat(s, light, main, 0, k, 2, k * 12.5F, 4, k * 11, 12.5F, k * 3.5F, 11);
                for (int i = 0; i < 4; i++) line(s, dark, main, 0, 0, k * (18 - i * 2), -9 + i * 3, 0.35F, 0.1F, 0.1F);
                float pulse = 1 + sin(time * 0.2F) * 0.35F;
                diamond(s, 0xFFFFFFFF, k * 14, -7, 1.6F * pulse, 1.6F * pulse, 0.15F);
                diamond(s, 0xFFFFFFFF, k * 8.5F, 8, 1.3F * pulse, 1.3F * pulse, 0.15F);
            }
            case 5 -> { // Feuer: Flammenzungen flackern
                for (int layer = 0; layer < 3; layer++) {
                    int color = layer == 0 ? dark : layer == 1 ? main : light;
                    for (int i = 0; i < 9; i++) {
                        float x = k * i * 2F, y = -sin(i * 0.36F) * 9 + layer * 1.3F;
                        float flicker = sin(time * 0.6F + i * 2.3F + layer) * 2;
                        float len = (13 - layer * 3.5F) + flicker;
                        float mx = x + k * (2 + flicker * 0.5F), my = y + len * 0.5F;
                        line(s, color, color, x, y - 1, mx, my, 1.8F - layer * 0.35F, 1.2F - layer * 0.25F, layer * 0.15F);
                        line(s, color, alpha(color, 0x40), mx, my, x + k * (len * 0.55F) + sin(time * 0.4F + i), y + len,
                                1.2F - layer * 0.25F, 0, layer * 0.15F);
                    }
                }
            }
            case 6 -> { // Wasser: fließende Bänder mit Tropfen
                for (int band = 0; band < 7; band++) {
                    float px = 0, py = band * 0.6F;
                    for (int i = 1; i <= 10; i++) {
                        float p = i / 10F, x = k * p * (21 - band * 2);
                        float y = band * 2.4F * p - sin(p * 2.6F) * (10 - band) + sin(time * 0.25F - i * 0.7F + band) * p * 1.6F;
                        line(s, band % 2 == 0 ? main : dark, i > 7 ? light : main, px, py, x, y,
                                1.3F * (1.05F - p), 1.3F * (0.95F - p * 0.9F), band * 0.06F);
                        px = x; py = y;
                    }
                    diamond(s, light, px, py + (time * 0.3F + band * 2) % 7, 0.45F, 0.8F, 0.5F);
                }
            }
            case 7 -> { // Sturm: Knochen aus zuckenden Blitzen
                java.util.Random random = new java.util.Random((long) (time / 3) * 7 + side);
                float[][] tips = {{21, -10}, {20, -1}, {16, 6}, {10, 10}, {4, 9}};
                for (float[] tip : tips) {
                    float px = 0, py = 0;
                    for (int i = 1; i <= 7; i++) {
                        float p = i / 7F;
                        float x = k * (tip[0] * p + (random.nextFloat() - 0.5F) * 1.8F);
                        float y = tip[1] * p - sin(p * 3.14F) * 5 + (random.nextFloat() - 0.5F) * 1.8F;
                        line(s, alpha(main, 0x70), alpha(main, 0x70), px, py, x, y, 1.2F, 1, 0);
                        line(s, light, 0xFFFFFFFF, px, py, x, y, 0.4F, 0.3F, 0.1F);
                        px = x; py = y;
                    }
                }
            }
            default -> { // Klingen mit Lauflicht
                for (int i = 0; i < 6; i++) {
                    float a = -0.75F + i * 0.36F + sin(time * 0.1F - i * 0.5F) * 0.07F;
                    float x = k * cos(a) * 3, y = sin(a) * 3;
                    float len = 20 - i * 1.8F, tx = k * cos(a) * len, ty = sin(a) * len;
                    line(s, 0xFF15151F, 0xFF34344A, x, y, tx, ty, 1.5F, 0, 0);
                    line(s, main, light, x, y, x + (tx - x) * 0.85F, y + (ty - y) * 0.85F, 0.45F, 0.1F, 0.1F);
                    float p = (time * 0.03F + i * 0.15F) % 1;
                    diamond(s, 0xFFFFFFFF, x + (tx - x) * p, y + (ty - y) * p, 0.8F, 0.8F, 0.2F);
                }
                diamond(s, light, k * 2.5F, 0, 2, 2, 0.3F);
            }
        }
    }

    private static void ringBand(Sink s, int a, int b, float r, float top, float bottom) {
        s.quad(a, b, -r, top, -r, r, top, -r, r, bottom, -r, -r, bottom, -r);
        s.quad(a, b, -r, top, r, r, top, r, r, bottom, r, -r, bottom, r);
        s.quad(a, b, -r, top, -r, -r, top, r, -r, bottom, r, -r, bottom, -r);
        s.quad(a, b, r, top, -r, r, top, r, r, bottom, r, r, bottom, -r);
    }

    // Punkt p (0..1) läuft einmal rund um das Stirnband
    private static float[] around(float p, float r) {
        float q = (p % 1) * 4;
        int face = (int) q;
        float v = (q - face) * 2 * r - r;
        return face == 0 ? new float[]{v, -r} : face == 1 ? new float[]{r, v}
                : face == 2 ? new float[]{-v, r} : new float[]{-r, -v};
    }

    public static void band(Sink s, Cosmetic c, float r, float time, float speed) {
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        int base = c.style() == 1 && sin(time * 0.25F) > 0 ? main : dark;
        ringBand(s, base, base, r, -6.7F, -4.9F);
        ringBand(s, main, main, r + 0.03F, -6.7F, -6.35F);
        ringBand(s, main, main, r + 0.03F, -5.25F, -4.9F);
        float o = r + 0.12F;
        diamond(s, light, 0, -5.8F, 1.3F, 1.5F, -o);
        diamond(s, 0xFFFFFFFF, 0, -5.8F, 0.45F, 0.55F, -o - 0.02F);
        if (c.style() == 1) {
            float grow = (time * 0.08F) % 1;
            diamond(s, alpha(light, (int) (200 * (1 - grow))), 0, -5.8F, 1 + grow * 3, 1 + grow * 2, -o + 0.03F);
        }
        if (c.style() >= 2) {
            int count = c.style() == 2 ? 14 : 24;
            for (int i = 0; i < count; i++) {
                float p = c.style() == 2 ? time * 0.015F + i * 0.012F : i / (float) count;
                float[] a = around(p, o), b = around(p + 0.02F, o);
                if (c.style() == 2) { // Lauflicht
                    int col = alpha(light, 40 + i * 15);
                    s.quad(col, col, a[0], -6.2F, a[1], b[0], -6.2F, b[1], b[0], -5.4F, b[1], a[0], -5.4F, a[1]);
                } else if (c.style() == 3) { // Flammen
                    float up = 1.5F + sin(time * 0.7F + i * 2.1F) * 1.1F;
                    s.quad(main, light, a[0], -6.6F, a[1], b[0], -6.6F, b[1],
                            b[0], -6.6F - up, b[1], b[0], -6.6F - up, b[1]);
                } else { // Funken
                    float rise = (time * 0.12F + i * 0.37F) % 1;
                    diamond(s, alpha(light, (int) (255 * (1 - rise))), a[0], -6.7F - rise * 4, 0.35F, 0.5F, a[1]);
                }
            }
        }
        float wind = Math.min(speed, 1);
        for (int side : new int[]{-1, 1}) {
            float x = side * 0.3F, y = -6.4F, z = r + 0.1F;
            for (int i = 1; i <= 9; i++) {
                float nx = x + side * 0.38F;
                float ny = y + 1.25F - wind + sin(time * 0.3F - i * 0.8F + side) * 0.55F;
                float nz = z + 0.4F + wind * 1.1F;
                s.quad(dark, i > 6 ? light : main, x, y, z, x, y + 1.4F, z, nx, ny + 1.4F, nz, nx, ny, nz);
                x = nx; y = ny; z = nz;
            }
        }
    }

    private static int shade(int color, float f) {
        return (color & 0xFF000000) | (int) ((color >> 16 & 255) * f) << 16
                | (int) ((color >> 8 & 255) * f) << 8 | (int) ((color & 255) * f);
    }

    /** Macht aus flachen Formen echte 3D-Körper mit Vorderseite, Rückseite und Kanten. */
    public static Sink thick(Sink s, float d) {
        return (a, b, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4) -> {
            if ((a >>> 24) < 255 || (b >>> 24) < 255) {
                s.quad(a, b, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4);
                return;
            }
            int sa = shade(a, 0.55F), sb = shade(b, 0.55F);
            s.quad(shade(a, 0.75F), shade(b, 0.75F), x1, y1, z1 - d, x2, y2, z2 - d, x3, y3, z3 - d, x4, y4, z4 - d);
            s.quad(sa, sa, x1, y1, z1 - d, x2, y2, z2 - d, x2, y2, z2 + d, x1, y1, z1 + d);
            s.quad(sa, sb, x2, y2, z2 - d, x2, y2, z2 + d, x3, y3, z3 + d, x3, y3, z3 - d);
            s.quad(sb, sb, x3, y3, z3 - d, x4, y4, z4 - d, x4, y4, z4 + d, x3, y3, z3 + d);
            s.quad(sb, sa, x4, y4, z4 - d, x4, y4, z4 + d, x1, y1, z1 + d, x1, y1, z1 - d);
            s.quad(a, b, x1, y1, z1 + d, x2, y2, z2 + d, x3, y3, z3 + d, x4, y4, z4 + d);
        };
    }

    // Runder Körper (Zylinder, Kegel oder Scheibe) mit Licht und Schatten; y0 unten, y1 oben
    private static void round(Sink s, int color, float cx, float cz, float y0, float r0, float y1, float r1) {
        for (int i = 0; i < 20; i++) {
            float a = i * MathHelper.TAU / 20, b = (i + 1) * MathHelper.TAU / 20;
            int col = shade(color, 0.72F + 0.28F * cos(a - 0.8F));
            s.quad(col, col, cx + cos(a) * r0, y0, cz + sin(a) * r0, cx + cos(b) * r0, y0, cz + sin(b) * r0,
                    cx + cos(b) * r1, y1, cz + sin(b) * r1, cx + cos(a) * r1, y1, cz + sin(a) * r1);
        }
    }

    public static void hat(Sink s, Cosmetic c, float r, float time) {
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        float lift = r - 4.7F, top = -8.3F - lift;
        switch (c.style()) {
            case 0 -> { // Halo als dicker Ring
                float y = -12 - lift + sin(time * 0.1F) * 0.5F;
                round(s, main, 0, 0, y, 4.8F, y - 1, 4.8F);
                round(s, dark, 0, 0, y, 3.4F, y - 1, 3.4F);
                round(s, light, 0, 0, y - 1, 4.8F, y - 1, 3.4F);
                round(s, main, 0, 0, y, 4.8F, y, 3.4F);
                for (int i = 0; i < 3; i++) {
                    float a = time * 0.1F + i * MathHelper.TAU / 3;
                    spark(s, 0xFFFFFFFF, cos(a) * 4.9F, y - 0.5F, sin(a) * 4.9F, 0.5F, 0.9F);
                }
            }
            case 1 -> { // Gebogene Hörner aus Segmenten
                for (int k : new int[]{-1, 1}) {
                    float x = k * 3, y = top + 0.5F, radius = 1.4F;
                    for (int i = 0; i < 6; i++) {
                        float nx = x + k * (1.1F - i * 0.2F), ny = y - 1.1F, nr = radius - 0.22F;
                        int col = i < 2 ? dark : i < 4 ? main : light;
                        round(s, col, x, -1.5F, y, radius, (y + ny) / 2, (radius + nr) / 2 + 0.05F);
                        x = (x + nx) / 2; y = (y + ny) / 2;
                        round(s, col, x, -1.5F, y, (radius + nr) / 2, ny, Math.max(0, nr));
                        x = nx; y = ny; radius = nr;
                    }
                }
            }
            case 2 -> { // Krone mit Zacken und Edelsteinen
                Sink solid = thick(s, 0.35F);
                float base = top + 0.3F;
                ringBand(solid, main, dark, r, base - 1.5F, base);
                for (float x = -3.5F; x <= 3.6F; x += 3.5F) {
                    for (float z : new float[]{-r, r}) {
                        solid.quad(main, light, x - 1.3F, base - 1.5F, z, x + 1.3F, base - 1.5F, z, x, base - 4.2F, z, x, base - 4.2F, z);
                        solid.quad(main, light, z, base - 1.5F, x - 1.3F, z, base - 1.5F, x + 1.3F, z, base - 4.2F, x, z, base - 4.2F, x);
                        spark(s, 0xFFFFFFFF, x, base - 4.4F, z, 0.45F, 0.45F);
                    }
                }
                spark(s, light, 0, base - 0.75F, -r - 0.5F, 0.8F, 0.8F);
                spark(s, light, 0, base - 0.75F, r + 0.5F, 0.8F, 0.8F);
            }
            case 3 -> { // Zylinder
                round(s, dark, 0, 0, top, 6.2F, top, 0);
                round(s, dark, 0, 0, top, 6.2F, top - 0.7F, 6.2F);
                round(s, main, 0, 0, top - 0.7F, 6.2F, top - 0.7F, 3.8F);
                round(s, main, 0, 0, top - 0.7F, 3.9F, top - 2.2F, 3.9F);
                round(s, dark, 0, 0, top - 2.2F, 3.8F, top - 7.5F, 4.1F);
                round(s, main, 0, 0, top - 7.5F, 4.1F, top - 7.5F, 0);
                spark(s, light, 0, top - 1.45F, 4.2F, 0.8F, 0.8F);
            }
            default -> { // Zauberhut mit schwankender Spitze und Sternen
                round(s, dark, 0, 0, top, 7.5F, top - 0.5F, 7.2F);
                round(s, main, 0, 0, top - 0.5F, 7.2F, top - 0.5F, 4);
                float x = 0, y = top - 0.5F, radius = 4.5F;
                for (int i = 0; i < 6; i++) {
                    float nx = x + i * i * 0.07F + sin(time * 0.1F) * i * 0.07F, ny = y - 1.7F, nr = radius - 0.74F;
                    round(s, i == 0 ? light : i % 2 == 0 ? main : dark, x, 0, y, radius, ny, Math.max(0, nr));
                    x = nx; y = ny; radius = nr;
                }
                for (int i = 0; i < 4; i++) {
                    float a = time * 0.06F + i * MathHelper.TAU / 4;
                    spark(s, light, cos(a) * 6, top - 6 + sin(time * 0.15F + i) * 2, sin(a) * 6, 0.45F, 0.8F);
                }
            }
        }
    }

    // Kreisring am Boden oder in der Luft
    private static void circle(Sink s, int color, float y, float radius, float width) {
        for (int i = 0; i < 24; i++) {
            float a = i * MathHelper.TAU / 24, b = a + MathHelper.TAU / 24, in = radius - width;
            s.quad(color, color, cos(a) * radius, y, sin(a) * radius, cos(b) * radius, y, sin(b) * radius,
                    cos(b) * in, y, sin(b) * in, cos(a) * in, y, sin(a) * in);
        }
    }

    // Kleines Stück, das von vorne und von der Seite sichtbar ist
    private static void spark(Sink s, int color, float x, float y, float z, float w, float h) {
        s.quad(color, color, x, y - h, z, x + w, y, z, x, y + h, z, x - w, y, z);
        s.quad(color, color, x, y - h, z, x, y, z + w, x, y + h, z, x, y, z - w);
    }

    /** Aura rund um den Spieler; y = 24 ist der Boden. */
    public static void aura(Sink s, Cosmetic c, float time) {
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        switch (c.style()) {
            case 0 -> { // Feuer: Flammenkreis mit Glut
                circle(s, alpha(main, 0x90), 23.8F, 11, 2);
                for (int i = 0; i < 18; i++) {
                    float a = i * MathHelper.TAU / 18, x = cos(a) * 9.5F, z = sin(a) * 9.5F;
                    float h = 8 + sin(time * 0.55F + i * 2.7F) * 3 + sin(time * 0.31F + i) * 2;
                    float sway = sin(time * 0.4F + i) * 1.2F;
                    s.quad(alpha(main, 0xC0), alpha(dark, 0x10), x - 1.8F, 24, z, x + 1.8F, 24, z,
                            x + sway, 24 - h, z, x + sway, 24 - h, z);
                    s.quad(alpha(light, 0xE0), alpha(main, 0x20), x - 0.8F, 24, z, x + 0.8F, 24, z,
                            x + sway * 0.6F, 24 - h * 0.55F, z, x + sway * 0.6F, 24 - h * 0.55F, z);
                    float rise = (time * 0.04F + i * 0.29F) % 1;
                    spark(s, alpha(light, (int) (255 * (1 - rise))), x * 1.1F, 20 - rise * 28, z * 1.1F, 0.4F, 0.7F);
                }
            }
            case 1 -> { // Wasser: Doppelspirale, Wellenringe, Tropfen
                for (int stream = 0; stream < 2; stream++) {
                    for (int i = 0; i < 44; i++) {
                        float p = i / 44F, q = (i + 1) / 44F;
                        float a = p * 11 + time * 0.14F + stream * MathHelper.PI, b = q * 11 + time * 0.14F + stream * MathHelper.PI;
                        float y = 23 - p * 28, ny = 23 - q * 28, r = 10 + sin(p * 9 - time * 0.2F);
                        int col = alpha(i % 7 == 0 ? light : main, (int) (230 * (1 - p * 0.7F)));
                        s.quad(col, col, cos(a) * r, y, sin(a) * r, cos(b) * r, ny, sin(b) * r,
                                cos(b) * r, ny + 1.8F * (1 - p), sin(b) * r, cos(a) * r, y + 1.8F * (1 - p), sin(a) * r);
                    }
                }
                for (int i = 0; i < 3; i++) {
                    float p = (time * 0.025F + i / 3F) % 1;
                    circle(s, alpha(light, (int) (220 * (1 - p))), 23.8F, 4 + p * 11, 0.8F);
                }
                for (int i = 0; i < 14; i++) {
                    float a = i * 2.4F, p = (time * 0.035F + i * 0.21F) % 1;
                    float r = 7 + p * 6;
                    spark(s, alpha(light, 0xD0), cos(a) * r, 24 - sin(p * MathHelper.PI) * 14, sin(a) * r, 0.5F, 0.8F);
                }
            }
            case 2 -> { // Blitz
                java.util.Random random = new java.util.Random((long) (time / 2));
                for (int bolt = 0; bolt < 6; bolt++) {
                    float a = random.nextFloat() * MathHelper.TAU;
                    float x = cos(a) * 10, z = sin(a) * 10, y = -8 + random.nextFloat() * 16;
                    for (int i = 0; i < 7; i++) {
                        float nx = x + (random.nextFloat() - 0.5F) * 6, nz = z + (random.nextFloat() - 0.5F) * 6, ny = y + 2.8F;
                        s.quad(alpha(main, 0x70), alpha(main, 0x70), x - 0.9F, y, z, x + 0.9F, y, z, nx + 0.9F, ny, nz, nx - 0.9F, ny, nz);
                        s.quad(light, light, x - 0.25F, y, z, x + 0.25F, y, z, nx + 0.25F, ny, nz, nx - 0.25F, ny, nz);
                        x = nx; y = ny; z = nz;
                    }
                }
                circle(s, alpha(main, 0x80), 23.8F, 10, 1);
            }
            case 3 -> { // Eis: Kristalle am Boden und Schnee
                circle(s, alpha(main, 0x80), 23.8F, 12, 3);
                for (int i = 0; i < 10; i++) {
                    float a = i * MathHelper.TAU / 10, x = cos(a) * 11, z = sin(a) * 11;
                    float h = 5 + i % 3 * 2 + sin(time * 0.1F + i);
                    spark(s, alpha(i % 2 == 0 ? light : main, 0xD0), x, 24 - h / 2, z, 1.3F, h / 2);
                }
                for (int i = 0; i < 34; i++) {
                    float a = i * 2.4F + time * 0.03F, r = 6 + i % 7;
                    float y = -10 + (time * 0.18F + i * 5.1F) % 34;
                    spark(s, alpha(light, 0xE0), cos(a) * r, y, sin(a) * r, 0.45F, 0.45F);
                }
            }
            case 4 -> { // Natur: Blätter wirbeln nach oben
                circle(s, alpha(main, 0x70), 23.8F, 10, 1.5F);
                for (int i = 0; i < 26; i++) {
                    float p = (time * 0.012F + i / 26F) % 1, a = p * 9 + i * 2.4F;
                    float r = 9 + sin(i * 1.3F) * 2, y = 23 - p * 30, turn = sin(time * 0.3F + i);
                    spark(s, alpha(i % 3 == 0 ? light : main, 0xE0), cos(a) * r, y, sin(a) * r, 0.5F + Math.abs(turn), 0.7F);
                }
            }
            case 5 -> { // Schatten: dunkle Schwaden
                for (int i = 0; i < 16; i++) {
                    float a = i * MathHelper.TAU / 16 + time * 0.02F, x = cos(a) * 9, z = sin(a) * 9;
                    float h = 12 + sin(time * 0.18F + i * 1.9F) * 5;
                    float px = x, py = 24;
                    for (int j = 1; j <= 6; j++) {
                        float nx = x + sin(time * 0.2F - j + i) * j * 0.35F, ny = 24 - h * j / 6F;
                        int col = alpha(j > 4 ? light : main, 170 - j * 25);
                        s.quad(col, col, px - 1.2F, py, z, px + 1.2F, py, z, nx + 0.8F, ny, z, nx - 0.8F, ny, z);
                        px = nx; py = ny;
                    }
                }
            }
            case 6 -> { // Orbit mit Schweif
                for (int orb = 0; orb < 4; orb++) {
                    for (int t = 0; t < 10; t++) {
                        float a = time * 0.12F + orb * MathHelper.TAU / 4 - t * 0.13F;
                        float y = 7 + sin(a * 1.5F + orb) * 9, size = 1.5F - t * 0.13F;
                        spark(s, alpha(t == 0 ? light : main, 255 - t * 22), cos(a) * 11, y, sin(a) * 11, size, size);
                    }
                }
            }
            default -> { // Ringe
                for (int i = 0; i < 4; i++) {
                    float y = 9 + sin(time * 0.08F + i * 1.6F) * 15;
                    circle(s, alpha(i % 2 == 0 ? light : main, 0xC0), y, 11, 0.8F);
                    spark(s, light, cos(time * 0.2F + i) * 11, y, sin(time * 0.2F + i) * 11, 0.9F, 0.9F);
                }
            }
        }
    }
}
