package de.meinmod.cosmetics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import java.util.Random;

public class CosmeticRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    public CosmeticRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack m, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
                       float limbAngle, float limbDistance) {
        var self = MinecraftClient.getInstance().player;
        if (self == null || state.id != self.getId() || state.invisible) return;

        float time = state.age;
        float speed = state.limbSwingAmplitude;
        for (Cosmetic c : Cosmetic.EQUIPPED.values()) {
            switch (c.category()) {
                case WINGS -> wings(m, queue, c, time);
                case CAPE -> cape(m, queue, c, time, speed);
                case BAND -> headband(m, queue, c, time, speed);
                case HAT -> hat(m, queue, c, time);
                case AURA -> aura(m, queue, c, time);
            }
        }
    }

    // Alle Maße in Minecraft-Pixeln, y zeigt nach unten, +z nach hinten
    private void wings(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time) {
        float flap = 28 + MathHelper.sin(time * 0.12F) * 16;
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        int glow = (main & 0xFFFFFF) | 0x50000000;
        for (int side : new int[]{-1, 1}) {
            m.push();
            getContextModel().body.applyTransform(m);
            m.scale(1 / 16F, 1 / 16F, 1 / 16F);
            m.translate(side * 1.5F, 3, 3.2F);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * flap));
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
                Matrix4f mat = entry.getPositionMatrix();
                switch (c.style()) {
                    case 0 -> { // Flamme
                        feathers(mat, vc, side, time, 11, 17, 0.0F, dark, main);
                        feathers(mat, vc, side, time, 9, 11, 0.25F, main, main);
                        feathers(mat, vc, side, time, 7, 6, 0.5F, main, light);
                    }
                    case 1 -> { // Engel: runde Federn in drei Reihen
                        for (int layer = 0; layer < 3; layer++) {
                            for (int i = 0; i < 9 - layer; i++) {
                                float x = side * i * 2F, y = -MathHelper.sin(i * 0.35F) * 7;
                                float len = 13 - layer * 3.5F - Math.abs(i - 4) * 0.6F, z = layer * 0.25F;
                                gradient(mat, vc, layer == 2 ? light : main, light, x, y, z,  x + side * 2.6F, y, z,
                                        x + side * 3, y + len, z,  x + side, y + len + 1.2F, z);
                            }
                        }
                    }
                    case 2 -> { // Drache: Haut und Knochen
                        float[][] tips = {{19, -8}, {18, 3}, {12, 8}, {5, 10}, {0, 6}};
                        for (int i = 0; i < 4; i++) {
                            float[] p = tips[i], q = tips[i + 1];
                            gradient(mat, vc, main, dark, 0, 0, 0,  side * 8, -7, 0,
                                    side * p[0], p[1], 0,  side * (p[0] + q[0]) / 2, (p[1] + q[1]) / 2 - 2.5F, 0);
                            gradient(mat, vc, main, dark, 0, 0, 0,  0, 0, 0,
                                    side * (p[0] + q[0]) / 2, (p[1] + q[1]) / 2 - 2.5F, 0,  side * q[0], q[1], 0);
                        }
                        for (int i = 0; i < 4; i++) bone(mat, vc, light, side * 8, -7, side * tips[i][0], tips[i][1]);
                        bone(mat, vc, light, 0, 0, side * 8, -7);
                    }
                    case 3 -> { // Kristall: schwebende Splitter
                        for (int i = 0; i < 7; i++) {
                            float x = side * (3 + i * 2.5F), y = -7 + i * 0.4F + MathHelper.sin(time * 0.15F + i) * 0.8F;
                            float len = 14 - Math.abs(i - 3) * 2;
                            gradient(mat, vc, light, main, x, y - 2, 0,  x + side * 1.4F, y + 1, 0,
                                    x + side * 2.5F, y + len, 0,  x - side * 0.6F, y + 2, 0);
                        }
                    }
                    default -> { // Falter
                        gradient(mat, vc, dark, main, 0, -1, 0,  side * 7, -11, 0,  side * 17, -9, 0,  side * 13, 1, 0);
                        gradient(mat, vc, dark, main, 0, -1, 0,  0, -1, 0,  side * 13, 1, 0,  side * 3, 2, 0);
                        gradient(mat, vc, dark, main, 0, 2, 0,  side * 11, 3, 0,  side * 10, 11, 0,  side * 4, 10, 0);
                        gradient(mat, vc, light, light, side * 10, -6, 0.1F,  side * 13, -8, 0.1F,
                                side * 14, -5, 0.1F,  side * 11, -3, 0.1F);
                        gradient(mat, vc, light, light, side * 6, 5, 0.1F,  side * 8, 5, 0.1F,
                                side * 8, 8, 0.1F,  side * 6, 7, 0.1F);
                    }
                }
            });
            queue.submitCustom(m, RenderLayers.lightning(), (entry, vc) -> {
                Matrix4f mat = entry.getPositionMatrix();
                feathers(mat, vc, side, time, 8, 15, -0.3F, glow & 0x20FFFFFF, glow);
            });
            m.pop();
        }
    }

    private void bone(Matrix4f mat, VertexConsumer vc, int color, float x1, float y1, float x2, float y2) {
        gradient(mat, vc, color, color, x1, y1 - 0.7F, 0.15F,  x1, y1 + 0.7F, 0.15F,
                x2, y2 + 0.2F, 0.15F,  x2, y2 - 0.2F, 0.15F);
    }

    // Geschwungene Flammenfedern entlang eines Bogens
    private void feathers(Matrix4f mat, VertexConsumer vc, int side, float time, int count,
                          float length, float z, int base, int tip) {
        for (int i = 0; i < count; i++) {
            float p = i / (float) (count - 1);
            float x = side * (p * 17);
            float y = -MathHelper.sin(p * 2.6F) * 9;
            float len = length * (0.45F + 0.55F * MathHelper.sin(0.4F + p * 2.2F));
            float tx = x + side * (2 + p * len * 0.7F) + MathHelper.sin(time * 0.2F + i) * 0.5F;
            float ty = y + len * (1 - p * 0.55F);
            float mx = (x + tx) / 2 + side * 1.8F, my = (y + ty) / 2;
            gradient(mat, vc, base, tip, x, y, z,  x + side * 2, y - 0.5F, z,  mx, my, z,  mx - side * 2.4F, my + 1, z);
            gradient(mat, vc, tip, tip, mx - side * 2.4F, my + 1, z,  mx, my, z,  tx, ty, z,  tx, ty, z);
        }
    }

    private void cape(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time, float speed) {
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        m.push();
        getContextModel().body.applyTransform(m);
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        m.translate(0, 0, 2.6F);
        float angle = 6 + Math.min(speed, 1) * 55 + MathHelper.sin(time * 0.1F) * 2;
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(angle));
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            gradient(mat, vc, 0xFF0C0C12, dark, -5, 0, 0,  5, 0, 0,  5, 16, 0,  -5, 16, 0);
            float z = 0.08F;
            switch (c.style()) {
                case 0 -> { // Phönix
                    diamond(mat, vc, light, 0, 8, 1.2F, 4, z);
                    for (int side : new int[]{-1, 1})
                        gradient(mat, vc, main, light, side, 7, z,  side * 4.5F, 3, z,  side * 3.5F, 7, z,  side, 9, z);
                }
                case 1 -> { diamond(mat, vc, main, 0, 8, 1, 6, z); diamond(mat, vc, main, 0, 8, 4.5F, 1.2F, z);
                            diamond(mat, vc, light, 0, 8, 1.5F, 1.5F, z + 0.02F); }
                case 2 -> {
                    gradient(mat, vc, light, light, 0, 2, z,  3, 2, z,  0.5F, 9, z,  -2, 9, z);
                    gradient(mat, vc, main, main, -1, 8, z,  2.5F, 8, z,  -2.5F, 15, z,  -1, 9.5F, z);
                }
                case 3 -> { diamond(mat, vc, main, -1.6F, 6.5F, 2.4F, 2.4F, z); diamond(mat, vc, main, 1.6F, 6.5F, 2.4F, 2.4F, z);
                            gradient(mat, vc, main, light, -4, 6.5F, z,  4, 6.5F, z,  0, 12, z,  0, 12, z); }
                case 4 -> {
                    for (int row = 0; row < 4; row++)
                        for (int i = 0; i < 10; i++) {
                            float x = -5 + i, y = 4 + row * 3 + MathHelper.sin(i * 0.8F + time * 0.15F + row);
                            float ny = 4 + row * 3 + MathHelper.sin((i + 1) * 0.8F + time * 0.15F + row);
                            gradient(mat, vc, light, main, x, y, z,  x + 1, ny, z,  x + 1, ny + 1, z,  x, y + 1, z);
                        }
                }
                case 5 -> {
                    for (int i = 0; i < 22; i++) {
                        float x = -4.3F + (i * 37 % 86) / 10F, y = 0.8F + (i * 53 % 144) / 10F;
                        float size = 0.25F + 0.3F * Math.abs(MathHelper.sin(time * 0.08F + i));
                        diamond(mat, vc, i % 3 == 0 ? light : main, x, y, size, size, z);
                    }
                }
                default -> {
                    for (int i = 0; i < 4; i++)
                        gradient(mat, vc, i % 2 == 0 ? main : light, main, -5, 2 + i * 3, z,  5, i * 3, z,
                                5, 1.5F + i * 3, z,  -5, 3.5F + i * 3, z);
                }
            }
            gradient(mat, vc, main, main, -5, 15, z,  5, 15, z,  5, 16, z,  -5, 16, z);
        });
        queue.submitCustom(m, RenderLayers.lightning(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            for (int i = 0; i < 10; i++) { // aufsteigende Funken
                float x = -4.5F + (i * 37 % 90) / 10F, y = 16 - (time * 0.15F + i * 5.3F) % 15;
                diamond(mat, vc, (light & 0xFFFFFF) | 0x99000000, x, y, 0.3F, 0.6F, 0.15F);
            }
        });
        m.pop();
    }

    private void diamond(Matrix4f mat, VertexConsumer vc, int color, float x, float y, float w, float h, float z) {
        gradient(mat, vc, color, color, x, y - h, z,  x + w, y, z,  x, y + h, z,  x - w, y, z);
    }

    private void headband(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time, float speed) {
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        m.push();
        getContextModel().head.applyTransform(m);
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            float r = 4.65F;
            ring(mat, vc, dark, r, -6.6F, -5);
            ring(mat, vc, main, r + 0.04F, -6.6F, -6.3F);
            ring(mat, vc, main, r + 0.04F, -5.3F, -5);
            diamond(mat, vc, light, 0, -5.8F, 1.2F, 1.4F, -4.75F);
            for (int side : new int[]{-1, 1}) {
                float x = side * 0.3F, y = -6.3F, z = r + 0.05F;
                for (int i = 1; i <= 6; i++) {
                    float nx = x + side * 0.4F;
                    float ny = y + 1.3F - Math.min(speed, 1) + MathHelper.sin(time * 0.3F - i + side) * 0.5F;
                    float nz = z + 0.5F + Math.min(speed, 1) * 1.2F;
                    gradient(mat, vc, dark, i > 4 ? main : dark, x, y, z,  x, y + 1.3F, z,  nx, ny + 1.3F, nz,  nx, ny, nz);
                    x = nx; y = ny; z = nz;
                }
            }
        });
        m.pop();
    }

    private void ring(Matrix4f mat, VertexConsumer vc, int color, float r, float top, float bottom) {
        gradient(mat, vc, color, color, -r, top, -r,  r, top, -r,  r, bottom, -r,  -r, bottom, -r);
        gradient(mat, vc, color, color, -r, top, r,   r, top, r,   r, bottom, r,   -r, bottom, r);
        gradient(mat, vc, color, color, -r, top, -r,  -r, top, r,  -r, bottom, r,  -r, bottom, -r);
        gradient(mat, vc, color, color, r, top, -r,   r, top, r,   r, bottom, r,   r, bottom, -r);
    }

    private void hat(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time) {
        int dark = c.color(0, time), main = c.color(1, time), light = c.color(2, time);
        m.push();
        getContextModel().head.applyTransform(m);
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            if (c.style() == 0) { // Halo
                float y = -11.5F + MathHelper.sin(time * 0.1F) * 0.5F;
                for (int i = 0; i < 20; i++) {
                    float a = i * MathHelper.TAU / 20 + time * 0.03F, b = a + MathHelper.TAU / 20;
                    gradient(mat, vc, light, main,
                            MathHelper.cos(a) * 3, y, MathHelper.sin(a) * 3,  MathHelper.cos(b) * 3, y, MathHelper.sin(b) * 3,
                            MathHelper.cos(b) * 4.5F, y, MathHelper.sin(b) * 4.5F,  MathHelper.cos(a) * 4.5F, y, MathHelper.sin(a) * 4.5F);
                }
            } else if (c.style() == 1) { // Hörner
                for (int side : new int[]{-1, 1}) {
                    gradient(mat, vc, dark, main, side * 2, -8, -2,  side * 4, -8, -2,  side * 5.5F, -11, -2,  side * 3.8F, -11, -2);
                    gradient(mat, vc, main, light, side * 3.8F, -11, -2,  side * 5.5F, -11, -2,  side * 5, -13.5F, -2,  side * 5, -13.5F, -2);
                }
            } else { // Krone
                ring(mat, vc, main, 4.7F, -9.2F, -7.6F);
                for (float x = -3.5F; x <= 3.6F; x += 3.5F) {
                    for (float z : new float[]{-4.72F, 4.72F}) {
                        gradient(mat, vc, main, light, x - 1.2F, -9.2F, z,  x + 1.2F, -9.2F, z,  x, -11.5F, z,  x, -11.5F, z);
                        gradient(mat, vc, main, light, z, -9.2F, x - 1.2F,  z, -9.2F, x + 1.2F,  z, -11.5F, x,  z, -11.5F, x);
                    }
                }
                diamond(mat, vc, light, 0, -8.4F, 0.7F, 0.7F, -4.75F);
            }
        });
        m.pop();
    }

    private void aura(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time) {
        int main = (c.color(1, time) & 0xFFFFFF) | 0x99000000, light = c.color(2, time);
        m.push();
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        queue.submitCustom(m, RenderLayers.lightning(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            if (c.style() == 0) { // Blitze
                Random random = new Random((long) (time / 2));
                for (int bolt = 0; bolt < 4; bolt++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    float x = (float) Math.cos(a) * 10, z = (float) Math.sin(a) * 10;
                    float y = -8 + random.nextFloat() * 14;
                    for (int i = 0; i < 6; i++) {
                        float nx = x + (random.nextFloat() - 0.5F) * 6, nz = z + (random.nextFloat() - 0.5F) * 6, ny = y + 3;
                        glow(mat, vc, main, x, y, z, nx, ny, nz, 0.8F);
                        glow(mat, vc, light, x, y, z, nx, ny, nz, 0.25F);
                        x = nx; y = ny; z = nz;
                    }
                }
            } else if (c.style() == 1) { // Ringe, die auf und ab wandern
                for (int r = 0; r < 3; r++) {
                    float y = 9 + MathHelper.sin(time * 0.08F + r * 2.1F) * 14;
                    for (int i = 0; i < 24; i++) {
                        float a = i * MathHelper.TAU / 24, b = a + MathHelper.TAU / 24;
                        gradient(mat, vc, main, main, MathHelper.cos(a) * 11, y, MathHelper.sin(a) * 11,
                                MathHelper.cos(b) * 11, y, MathHelper.sin(b) * 11,
                                MathHelper.cos(b) * 11, y + 0.8F, MathHelper.sin(b) * 11,
                                MathHelper.cos(a) * 11, y + 0.8F, MathHelper.sin(a) * 11);
                    }
                }
            } else if (c.style() == 2) { // Orbit mit Schweif
                for (int orb = 0; orb < 3; orb++) {
                    for (int t = 0; t < 8; t++) {
                        float a = time * 0.12F + orb * MathHelper.TAU / 3 - t * 0.14F;
                        float y = 7 + MathHelper.sin(a * 1.5F + orb) * 7, s = 1.3F - t * 0.14F;
                        float x = MathHelper.cos(a) * 11, z = MathHelper.sin(a) * 11;
                        glow(mat, vc, t == 0 ? light : main, x, y - s, z, x, y + s, z, s);
                    }
                }
            } else { // Funken
                for (int i = 0; i < 40; i++) {
                    float a = i * 2.4F + time * 0.02F, radius = 7 + i % 5;
                    float y = 24 - (time * 0.3F + i * 7.3F) % 34;
                    float x = MathHelper.cos(a) * radius, z = MathHelper.sin(a) * radius;
                    glow(mat, vc, i % 2 == 0 ? light : main, x, y, z, x, y + 1.2F, z, 0.35F);
                }
            }
        });
        m.pop();
    }

    // Die ersten zwei Ecken bekommen Farbe a, die letzten zwei Farbe b
    private void gradient(Matrix4f mat, VertexConsumer vc, int a, int b,
                          float x1, float y1, float z1, float x2, float y2, float z2,
                          float x3, float y3, float z3, float x4, float y4, float z4) {
        vc.vertex(mat, x1, y1, z1).color(a);
        vc.vertex(mat, x2, y2, z2).color(a);
        vc.vertex(mat, x3, y3, z3).color(b);
        vc.vertex(mat, x4, y4, z4).color(b);
        // Rückseite
        vc.vertex(mat, x4, y4, z4).color(b);
        vc.vertex(mat, x3, y3, z3).color(b);
        vc.vertex(mat, x2, y2, z2).color(a);
        vc.vertex(mat, x1, y1, z1).color(a);
    }

    // Ein Blitzstück als Kreuz aus zwei Flächen, beidseitig sichtbar
    private void glow(Matrix4f mat, VertexConsumer vc, int c, float x, float y, float z,
                      float nx, float ny, float nz, float w) {
        gradient(mat, vc, c, c, x - w, y, z,  x + w, y, z,  nx + w, ny, nz,  nx - w, ny, nz);
        gradient(mat, vc, c, c, x + w, y, z,  x - w, y, z,  nx - w, ny, nz,  nx + w, ny, nz);
        gradient(mat, vc, c, c, x, y, z - w,  x, y, z + w,  nx, ny, nz + w,  nx, ny, nz - w);
        gradient(mat, vc, c, c, x, y, z + w,  x, y, z - w,  nx, ny, nz - w,  nx, ny, nz + w);
    }

}
