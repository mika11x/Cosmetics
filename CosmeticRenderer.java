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
        if (client.player == null || client.world == null || state.invisible) return;

        double distance = state.squaredDistanceToCamera;
        if (distance > 48 * 48) return; // weit entfernte Spieler gar nicht zeichnen
        boolean near = distance < 16 * 16;

        var worn = new EnumMap<Cosmetic.Category, Cosmetic>(Cosmetic.Category.class);
        float headSize = Cosmetic.headSize;
        if (state.id == client.player.getId()) {
            worn.putAll(Cosmetic.EQUIPPED);
            // Im Shop wird das Cosmetic unter der Maus anprobiert
            if (client.currentScreen instanceof ShopScreen && ShopScreen.hovered != null) {
                worn.put(ShopScreen.hovered.category(), ShopScreen.hovered);
            }
        } else {
            var entity = client.world.getEntityById(state.id);
            var look = entity == null ? null : Cosmetic.OTHERS.get(entity.getUuid());
            if (look == null) return;
            for (Cosmetic c : look.items()) worn.put(c.category(), c);
            headSize = look.headSize();
        }
        float size = headSize;

        float time = state.age;
        float speed = state.limbSwingAmplitude;
        for (Cosmetic c : worn.values()) {
            switch (c.category()) {
                case WINGS -> wings(m, queue, c, time, near);
                case CAPE -> cape(m, queue, c, time, speed, near);
                case BAND, HAT -> {
                    m.push();
                    getContextModel().head.applyTransform(m);
                    m.scale(1 / 16F, 1 / 16F, 1 / 16F);
                    queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
                        Shapes.Sink sink = sink(entry.getPositionMatrix(), vc, -1, false);
                        if (c.category() == Cosmetic.Category.BAND) Shapes.band(sink, c, size, time, speed);
                        else Shapes.hat(sink, c, size, time);
                    });
                    m.pop();
                }
                case AURA -> {
                    m.push();
                    m.scale(1 / 16F, 1 / 16F, 1 / 16F);
                    // Schatten braucht normales Zeichnen, alles andere leuchtet
                    var layer = c.style() == 5 ? RenderLayers.debugQuads() : RenderLayers.lightning();
                    queue.submitCustom(m, layer, (entry, vc) ->
                            Shapes.aura(sink(entry.getPositionMatrix(), vc, -1, c.style() != 5), c, time));
                    m.pop();
                }
            }
        }
    }

    private void wings(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time, boolean near) {
        float flap = 28 + MathHelper.sin(time * 0.12F) * 17;
        for (int side : new int[]{-1, 1}) {
            m.push();
            getContextModel().body.applyTransform(m);
            m.scale(1 / 16F, 1 / 16F, 1 / 16F);
            m.translate(side * 1.5F, 3, 3.2F);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * flap));
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
                Shapes.Sink sink = sink(entry.getPositionMatrix(), vc, time, false);
                // 3D-Kanten nur aus der Nähe
                Shapes.wing(near && !Cosmetic.fast ? Shapes.thick(sink, 0.3F) : sink, c, side, time);
            });
            m.pop();
        }
    }

    private void cape(MatrixStack m, OrderedRenderCommandQueue queue, Cosmetic c, float time, float speed, boolean near) {
        m.push();
        getContextModel().body.applyTransform(m);
        m.scale(1 / 16F, 1 / 16F, 1 / 16F);
        m.translate(0, 0, 2.6F);
        float angle = 6 + Math.min(speed, 1) * 55 + MathHelper.sin(time * 0.1F) * 2;
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(angle));
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Shapes.Sink sink = sink(entry.getPositionMatrix(), vc, -1, false);
            float wind = 0.025F + Math.min(speed, 1) * 0.05F;
            int edge = c.color(0, time), lining = CapeArt.mix(edge, 0xFF000000, 0.45F);
            int[] image = CapeArt.frame(c);
            float cell = 10F / CapeArt.W, d = 0.7F; // d = Dicke
            int step = !near ? 4 : Cosmetic.fast ? 2 : 1; // weiter weg reicht weniger Auflösung
            for (int j = 0; j < CapeArt.H; j += step) {
                float y = j * cell, ny = y + step * cell;
                float z = MathHelper.sin(time * 0.2F - y * 0.4F) * y * wind + d;
                float nz = MathHelper.sin(time * 0.2F - ny * 0.4F) * ny * wind + d;
                sink.quad(lining, lining, -5, y, z - d, 5, y, z - d, 5, ny, nz - d, -5, ny, nz - d);
                for (float x : new float[]{-5, 5})
                    sink.quad(edge, edge, x, y, z - d, x, y, z, x, ny, nz, x, ny, nz - d);
                // Gleiche Farben nebeneinander werden zu einer Fläche
                int start = 0, color = image[j * CapeArt.W];
                for (int i = step; i <= CapeArt.W; i += step) {
                    int next = i < CapeArt.W ? image[j * CapeArt.W + i] : 0;
                    if (next == color) continue;
                    float x1 = -5 + start * cell, x2 = -5 + i * cell;
                    sink.quad(color, color, x1, y, z, x2, y, z, x2, ny, nz, x1, ny, nz);
                    start = i;
                    color = next;
                }
                if (j == 0) sink.quad(edge, edge, -5, y, z - d, 5, y, z - d, 5, y, z, -5, y, z);
                if (j + step >= CapeArt.H) sink.quad(edge, edge, -5, ny, nz - d, 5, ny, nz - d, 5, ny, nz, -5, ny, nz);
            }
        });
        m.pop();
    }

    // bend >= 0: Flügelspitzen schwingen nach. Rückseiten nur, wenn die Ebene sie nicht selbst zeichnet.
    private static Shapes.Sink sink(Matrix4f mat, VertexConsumer vc, float bend, boolean doubleSided) {
        return (a, b, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4) -> {
            vertex(mat, vc, a, x1, y1, z1, bend);
            vertex(mat, vc, a, x2, y2, z2, bend);
            vertex(mat, vc, b, x3, y3, z3, bend);
            vertex(mat, vc, b, x4, y4, z4, bend);
            if (!doubleSided) return;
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
