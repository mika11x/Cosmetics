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
                bend = time;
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
                bend = -1;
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
            int rim = 0xFF000000 | (base >> 1 & 0x7F7F7F);
            // dunkler Rand
            gradient(mat, vc, rim, rim, x - side * 0.3F, y - 0.4F, z - 0.03F,  x + side * 2.4F, y - 0.9F, z - 0.03F,
                    mx + side * 0.5F, my, z - 0.03F,  mx - side * 2.9F, my + 1.2F, z - 0.03F);
            gradient(mat, vc, rim, tip, mx - side * 2.9F, my + 1.2F, z - 0.03F,  mx + side * 0.5F, my, z - 0.03F,
                    tx + side * 0.5F, ty + 0.7F, z - 0.03F,  tx + side * 0.5F, ty + 0.7F, z - 0.03F);
            // Federblatt
            gradient(mat, vc, base, tip, x, y, z,  x + side * 2, y - 0.5F, z,  mx, my, z,  mx - side * 2.4F, my + 1, z);
            gradient(mat, vc, tip, tip, mx - side * 2.4F, my + 1, z,  mx, my, z,  tx, ty, z,  tx, ty, z);
            // heller Kiel
            gradient(mat, vc, tip, base, x + side, y, z + 0.05F,  x + side * 1.35F, y, z + 0.05F,
                    tx, ty, z + 0.05F,  tx, ty, z + 0.05F);
        }
    }

    private void cape(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time, float speed) {
        m.push();
        getContextModel().body.applyTransform(m);
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        m.translate(0, 0, 2.6F);
        float angle = 6 + Math.min(speed, 1) * 55 + MathHelper.sin(time * 0.1F) * 2;
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(angle));
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            float wind = 0.025F + Math.min(speed, 1) * 0.05F;
            for (int j = 0; j < CapeArt.H; j++) {
                float y = j * 0.5F, ny = y + 0.5F;
                float z = MathHelper.sin(time * 0.2F - y * 0.4F) * y * wind;
                float nz = MathHelper.sin(time * 0.2F - ny * 0.4F) * ny * wind;
                for (int i = 0; i < CapeArt.W; i++) {
                    float x = -5 + i * 0.5F;
                    int color = CapeArt.pixel(c, i, j, time);
                    gradient(mat, vc, color, color, x, y, z,  x + 0.5F, y, z,  x + 0.5F, ny, nz,  x, ny, nz);
                }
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
    // Solange bend >= 0 ist, schwingen weiter außen liegende Punkte stärker nach
    private float bend = -1;

    private void vertex(Matrix4f mat, VertexConsumer vc, int color, float x, float y, float z) {
        if (bend >= 0) z += MathHelper.sin(bend * 0.12F - Math.abs(x) * 0.18F) * Math.abs(x) * 0.12F;
        vc.vertex(mat, x, y, z).color(color);
    }

    // Die ersten zwei Ecken bekommen Farbe a, die letzten zwei Farbe b
    private void gradient(Matrix4f mat, VertexConsumer vc, int a, int b,
                          float x1, float y1, float z1, float x2, float y2, float z2,
                          float x3, float y3, float z3, float x4, float y4, float z4) {
        vertex(mat, vc, a, x1, y1, z1);
        vertex(mat, vc, a, x2, y2, z2);
        vertex(mat, vc, b, x3, y3, z3);
        vertex(mat, vc, b, x4, y4, z4);
        // Rückseite
        vertex(mat, vc, b, x4, y4, z4);
        vertex(mat, vc, b, x3, y3, z3);
        vertex(mat, vc, a, x2, y2, z2);
        vertex(mat, vc, a, x1, y1, z1);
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
