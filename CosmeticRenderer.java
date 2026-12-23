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
import java.util.EnumMap;

public class CosmeticRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    public CosmeticRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack m, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
                       float limbAngle, float limbDistance) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || state.id != client.player.getId() || state.invisible) return;

        // Im Shop wird das Cosmetic unter der Maus anprobiert
        var worn = new EnumMap<Cosmetic.Category, Cosmetic>(Cosmetic.Category.class);
        worn.putAll(Cosmetic.EQUIPPED);
        if (client.currentScreen instanceof ShopScreen && ShopScreen.hovered != null) {
            worn.put(ShopScreen.hovered.category(), ShopScreen.hovered);
        }

        float time = state.age;
        float speed = state.limbSwingAmplitude;
        for (Cosmetic c : worn.values()) {
            switch (c.category()) {
                case WINGS -> wings(m, queue, c, time);
                case CAPE -> cape(m, queue, c, time, speed);
                case BAND, HAT -> {
                    m.push();
                    getContextModel().head.applyTransform(m);
                    m.scale(1 / 16F, 1 / 16F, 1 / 16F);
                    queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
                        Shapes.Sink sink = sink(entry.getPositionMatrix(), vc, -1);
                        if (c.category() == Cosmetic.Category.BAND) Shapes.band(sink, c, Cosmetic.headSize, time, speed);
                        else Shapes.hat(sink, c, Cosmetic.headSize, time);
                    });
                    m.pop();
                }
                case AURA -> {
                    m.push();
                    m.scale(1 / 16F, 1 / 16F, 1 / 16F);
                    // Schatten braucht normales Zeichnen, alles andere leuchtet
                    var layer = c.style() == 5 ? RenderLayers.debugQuads() : RenderLayers.lightning();
                    queue.submitCustom(m, layer, (entry, vc) ->
                            Shapes.aura(sink(entry.getPositionMatrix(), vc, -1), c, time));
                    m.pop();
                }
            }
        }
    }

    private void wings(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time) {
        float flap = 28 + MathHelper.sin(time * 0.12F) * 17;
        for (int side : new int[]{-1, 1}) {
            m.push();
            getContextModel().body.applyTransform(m);
            m.scale(1 / 16F, 1 / 16F, 1 / 16F);
            m.translate(side * 1.5F, 3, 3.2F);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * flap));
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) ->
                    Shapes.wing(Shapes.thick(sink(entry.getPositionMatrix(), vc, time), 0.3F), c, side, time));
            m.pop();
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
            Shapes.Sink sink = sink(entry.getPositionMatrix(), vc, -1);
            float wind = 0.025F + Math.min(speed, 1) * 0.05F;
            int edge = c.color(0, time), lining = CapeArt.mix(edge, 0xFF000000, 0.45F);
            float cell = 10F / CapeArt.W, d = 0.7F; // d = Dicke
            for (int j = 0; j < CapeArt.H; j++) {
                float y = j * cell, ny = y + cell;
                float z = MathHelper.sin(time * 0.2F - y * 0.4F) * y * wind + d;
                float nz = MathHelper.sin(time * 0.2F - ny * 0.4F) * ny * wind + d;
                // Innenseite und Seitenkanten
                sink.quad(lining, lining, -5, y, z - d, 5, y, z - d, 5, ny, nz - d, -5, ny, nz - d);
                for (float x : new float[]{-5, 5})
                    sink.quad(edge, edge, x, y, z - d, x, y, z, x, ny, nz, x, ny, nz - d);
                // Außenseite mit dem Bild
                for (int i = 0; i < CapeArt.W; i++) {
                    float x = -5 + i * cell;
                    int color = CapeArt.pixel(c, i, j, time);
                    sink.quad(color, color, x, y, z, x + cell, y, z, x + cell, ny, nz, x, ny, nz);
                }
                if (j == 0 || j == CapeArt.H - 1) {
                    float ey = j == 0 ? y : ny, ez = j == 0 ? z : nz;
                    sink.quad(edge, edge, -5, ey, ez - d, 5, ey, ez - d, 5, ey, ez, -5, ey, ez);
                }
            }
        });
        m.pop();
    }

    // bend >= 0: weiter außen liegende Punkte schwingen nach (für Flügel)
    private static Shapes.Sink sink(Matrix4f mat, VertexConsumer vc, float bend) {
        return (a, b, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4) -> {
            vertex(mat, vc, a, x1, y1, z1, bend);
            vertex(mat, vc, a, x2, y2, z2, bend);
            vertex(mat, vc, b, x3, y3, z3, bend);
            vertex(mat, vc, b, x4, y4, z4, bend);
            // Rückseite
            vertex(mat, vc, b, x4, y4, z4, bend);
            vertex(mat, vc, b, x3, y3, z3, bend);
            vertex(mat, vc, a, x2, y2, z2, bend);
            vertex(mat, vc, a, x1, y1, z1, bend);
        };
    }

    private static void vertex(Matrix4f mat, VertexConsumer vc, int color, float x, float y, float z, float bend) {
        if (bend >= 0) z += MathHelper.sin(bend * 0.12F - Math.abs(x) * 0.18F) * Math.abs(x) * 0.12F;
        vc.vertex(mat, x, y, z).color(color);
    }
}
