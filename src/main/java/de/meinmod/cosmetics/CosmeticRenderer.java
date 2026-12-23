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
        if (Cosmetic.WINGS.equipped) wings(m, queue, time);
        if (Cosmetic.CAPE.equipped) cape(m, queue, time, speed);
        if (Cosmetic.HEADBAND.equipped) headband(m, queue, time, speed);
        if (Cosmetic.LIGHTNING.equipped) lightning(m, queue, time);
    }

    // Alle Maße in Minecraft-Pixeln, y zeigt nach unten, +z nach hinten
    private void wings(MatrixStack m, OrderedRenderCommandQueue queue, float time) {
        float flap = 30 + MathHelper.sin(time * 0.15F) * 18;
        for (int side : new int[]{-1, 1}) {
            m.push();
            getContextModel().body.applyTransform(m);
            m.scale(1 / 16F, 1 / 16F, 1 / 16F);
            m.translate(side, 3, 3.2F);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * flap));
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            // Oberer Knochen
            quad(mat, vc, 0xFF5B2A86, 0, 0, 0,  side * 9, -7, 0,  side * 9, -5, 0,  0, 2, 0);
            quad(mat, vc, 0xFF5B2A86, side * 9, -7, 0,  side * 18, -4, 0,  side * 17, -3, 0,  side * 9, -5, 0);
            // Federn
            for (int i = 0; i < 7; i++) {
                float x = 1 + i * 2.4F;
                float top = i < 4 ? -i * 1.4F : -5 + (i - 4) * 0.8F;
                float len = 9 + (i < 4 ? i * 1.2F : (6 - i) * 1.8F);
                int color = i % 2 == 0 ? 0xFF9B5DE5 : 0xFFB983FF;
                quad(mat, vc, color, side * x, top, 0.05F * i,
                        side * (x + 2.6F), top - 0.5F, 0.05F * i,
                        side * (x + 3.5F), top + len, 0.05F * i,
                        side * (x + 2), top + len - 2, 0.05F * i);
            }
            });
            m.pop();
        }
    }

    private void cape(MatrixStack m, OrderedRenderCommandQueue queue, float time, float speed) {
        m.push();
        getContextModel().body.applyTransform(m);
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        m.translate(0, 0, 2.6F);
        float angle = 6 + Math.min(speed, 1) * 55 + MathHelper.sin(time * 0.1F) * 2;
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(angle));
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
        Matrix4f mat = entry.getPositionMatrix();
        quad(mat, vc, 0xFFB3001B, -5, 0, 0,  5, 0, 0,  5, 16, 0,  -5, 16, 0);
        // Goldener Stern als Raute, plus Saum
        quad(mat, vc, 0xFFFFC83D, 0, 4, 0.05F,  3, 7, 0.05F,  0, 10, 0.05F,  -3, 7, 0.05F);
        quad(mat, vc, 0xFFFFC83D, -5, 14.5F, 0.05F,  5, 14.5F, 0.05F,  5, 16, 0.05F,  -5, 16, 0.05F);
        });
        m.pop();
    }

    private void headband(MatrixStack m, OrderedRenderCommandQueue queue, float time, float speed) {
        m.push();
        getContextModel().head.applyTransform(m);
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
        Matrix4f mat = entry.getPositionMatrix();
        float r = 4.65F, t = -6.5F, b = -5;
        int red = 0xFFE01E37;
        quad(mat, vc, red, -r, t, -r,  r, t, -r,  r, b, -r,  -r, b, -r);
        quad(mat, vc, red, -r, t, r,   r, t, r,   r, b, r,   -r, b, r);
        quad(mat, vc, red, -r, t, -r,  -r, t, r,  -r, b, r,  -r, b, -r);
        quad(mat, vc, red, r, t, -r,   r, t, r,   r, b, r,   r, b, -r);
        // Zwei flatternde Bänder hinten
        for (int side : new int[]{-1, 1}) {
            float x = side * 0.3F, y = -6, z = r + 0.05F;
            for (int i = 1; i <= 5; i++) {
                float nx = x + side * 0.35F;
                float ny = y + 1.4F - Math.min(speed, 1) * 1.1F + MathHelper.sin(time * 0.3F - i + side) * 0.4F;
                float nz = z + 0.5F + Math.min(speed, 1) * 1.2F;
                quad(mat, vc, red, x, y, z,  nx, ny, nz,  nx, ny + 1.2F, nz,  x, y + 1.2F, z);
                x = nx; y = ny; z = nz;
            }
        }
        });
        m.pop();
    }

    private void lightning(MatrixStack m, OrderedRenderCommandQueue queue, float time) {
        m.push();
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        queue.submitCustom(m, RenderLayers.lightning(), (entry, vc) -> {
        Matrix4f mat = entry.getPositionMatrix();
        Random random = new Random((long) (time / 2)); // neue Form alle 2 Ticks
        for (int bolt = 0; bolt < 4; bolt++) {
            double a = random.nextDouble() * Math.PI * 2;
            float x = (float) Math.cos(a) * 10, z = (float) Math.sin(a) * 10;
            float y = -8 + random.nextFloat() * 14;
            for (int i = 0; i < 6; i++) {
                float nx = x + (random.nextFloat() - 0.5F) * 6;
                float nz = z + (random.nextFloat() - 0.5F) * 6;
                float ny = y + 3;
                glow(mat, vc, 0x6630A0FF, x, y, z, nx, ny, nz, 0.8F);
                glow(mat, vc, 0xFFD8F4FF, x, y, z, nx, ny, nz, 0.25F);
                x = nx; y = ny; z = nz;
            }
        }
        });
        m.pop();
    }

    // Ein Blitzstück als Kreuz aus zwei Flächen, beidseitig sichtbar
    private void glow(Matrix4f mat, VertexConsumer vc, int c, float x, float y, float z,
                      float nx, float ny, float nz, float w) {
        quad(mat, vc, c, x - w, y, z,  x + w, y, z,  nx + w, ny, nz,  nx - w, ny, nz);
        quad(mat, vc, c, x + w, y, z,  x - w, y, z,  nx - w, ny, nz,  nx + w, ny, nz);
        quad(mat, vc, c, x, y, z - w,  x, y, z + w,  nx, ny, nz + w,  nx, ny, nz - w);
        quad(mat, vc, c, x, y, z + w,  x, y, z - w,  nx, ny, nz - w,  nx, ny, nz + w);
    }

    private void quad(Matrix4f mat, VertexConsumer vc, int color,
                      float x1, float y1, float z1, float x2, float y2, float z2,
                      float x3, float y3, float z3, float x4, float y4, float z4) {
        vc.vertex(mat, x1, y1, z1).color(color);
        vc.vertex(mat, x2, y2, z2).color(color);
        vc.vertex(mat, x3, y3, z3).color(color);
        vc.vertex(mat, x4, y4, z4).color(color);
    }
}
