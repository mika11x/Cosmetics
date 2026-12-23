package de.meinmod.cosmetics;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.text.Text;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;

/** Komplett selbst gezeichnetes Menü (keine Minecraft-Buttons). */
public class ShopScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private static Cosmetic.Category category = Cosmetic.Category.WINGS;
    private static int filter = -1; // -1 = Originalfarben
    static Cosmetic hovered;
    private String query = "";
    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private int page, maxPage;
    private float yaw = 25; // Rückansicht, damit man Flügel und Cape sieht
    private boolean saving;
    private float tilt; // Neigung: von oben oder unten ansehen

    public ShopScreen(Screen parent) {
        super(Text.literal("Cosmetics"));
        this.parent = parent;
    }

    private int boxW() { return Math.min(width - 8, 540); }
    private int boxH() { return Math.min(height - 8, 310); }
    private int previewW() { return boxW() > 400 ? 140 : 90; }

    @Override
    protected void init() {
        TextFieldWidget search = new TextFieldWidget(textRenderer, (width - boxW()) / 2 + 10,
                (height - boxH()) / 2 + 9, 90, 12, Text.literal("Suche"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Suchen..."));
        search.setText(query);
        search.setChangedListener(text -> { query = text; page = 0; });
        addDrawableChild(search);
    }

    private void frame(DrawContext context, int x, int y, int w, int h, int fill, int border) {
        context.fill(x, y, x + w, y + h, border);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        hits.clear();
        hovered = null;
        float time = (System.currentTimeMillis() % 1_000_000) / 50F;
        int w = boxW(), h = boxH(), left = (width - w) / 2, top = (height - h) / 2, preview = previewW();

        // Grauer, durchscheinender Kasten wie in einem Client-Shop
        frame(context, left, top, w, h, 0xD8202329, 0xFF5A5E66);
        context.fill(left + 1, top + 25, left + w - 1, top + 26, 0xFF5A5E66);
        context.fill(left + 66, top + 26, left + 67, top + h - 1, 0xFF5A5E66);
        context.fill(left + w - preview, top + 26, left + w - preview + 1, top + h - 1, 0xFF5A5E66);
        frame(context, left + 6, top + 5, 98, 16, 0x60000000, 0xFF8A8E96);
        super.render(context, mouseX, mouseY, delta); // Suchfeld

        // Farbfilter ("O" = Originalfarben)
        for (int i = -1; i < 9; i++) {
            int fx = left + 112 + (i + 1) * 14, value = i;
            int color = i < 0 ? 0xFF555A66 : new Cosmetic(category, 0, i).color(1, time);
            frame(context, fx, top + 7, 12, 12, color, filter == i ? 0xFFFFFFFF : 0xFF000000);
            if (i < 0) context.drawCenteredTextWithShadow(textRenderer, "O", fx + 6, top + 9, 0xFFFFFFFF);
            hits.add(new Hit(fx, top + 7, 12, 12, () -> { filter = value; page = 0; }));
        }
        if (w >= 350) {
            button(context, left + w - 92, top + 6, 68, 14, Cosmetic.fast ? "FPS: An" : "FPS: Aus", Cosmetic.fast,
                    mouseX, mouseY, Cosmetic::toggleFast);
        }
        button(context, left + w - 20, top + 6, 14, 14, "x", false, mouseX, mouseY, this::close);

        // Seitenleiste
        int y = top + 32;
        for (Cosmetic.Category c : Cosmetic.Category.values()) {
            if (c == category) context.fill(left + 5, y, left + 8, y + 18, 0xFFFFFFFF);
            button(context, left + 9, y, 54, 18, c.title, c == category, mouseX, mouseY, () -> { category = c; page = 0; });
            y += 22;
        }

        String q = query.toLowerCase();
        List<Cosmetic> shown = Cosmetic.ALL.stream()
                .filter(c -> c.category() == category && c.title().toLowerCase().contains(q))
                .filter(c -> !q.isEmpty() || c.theme() == (filter < 0 ? c.naturalTheme() : filter)).toList();
        int gridX = left + 72, gridW = w - 72 - preview;
        int cols = Math.max(1, gridW / 68), rows = Math.max(1, (h - 52) / 96), per = cols * rows;
        maxPage = Math.max(0, (shown.size() - 1) / per);
        page = Math.min(page, maxPage);

        for (int i = 0; i < per && page * per + i < shown.size(); i++) {
            Cosmetic c = shown.get(page * per + i);
            int x = gridX + i % cols * 68, cy = top + 30 + i / cols * 96;
            boolean on = c.equals(Cosmetic.EQUIPPED.get(c.category()));
            boolean over = inside(mouseX, mouseY, x, cy, 64, 92);
            if (over) hovered = c;
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(c.title(), 64), x, cy, 0xFFFFFFFF);
            frame(context, x, cy + 10, 64, 64, 0xFF26262E, on ? 0xFF3BFF8B : over ? 0xFFFFFFFF : 0xFF77736A);
            context.fillGradient(x + 1, cy + 11, x + 63, cy + 73, 0x202A2A33, (c.color(1, time) & 0xFFFFFF) | 0x80000000);
            context.enableScissor(x + 1, cy + 11, x + 63, cy + 73);
            thumbnail(context, c, x, cy + 10, time);
            context.disableScissor();
            // Knopf an der Stelle, wo im Kaufshop der Preis steht
            frame(context, x + 4, cy + 76, 56, 14, on ? 0xFF1F7A45 : 0xFF4A4A52, on ? 0xFF3BFF8B : 0xFF9A968A);
            context.drawCenteredTextWithShadow(textRenderer, on ? "An" : "Gratis", x + 32, cy + 79,
                    on ? 0xFFFFFFFF : 0xFFFFE27A);
            hits.add(new Hit(x, cy + 10, 64, 80, () -> Cosmetic.toggle(c)));
        }

        // Fußzeile
        int fy = top + h - 20;
        button(context, gridX, fy, 14, 14, "<", false, mouseX, mouseY, () -> page = Math.max(0, page - 1));
        context.drawCenteredTextWithShadow(textRenderer, (page + 1) + "/" + (maxPage + 1), gridX + 30, fy + 3, 0xFFFFFFFF);
        button(context, gridX + 46, fy, 14, 14, ">", false, mouseX, mouseY, () -> page = Math.min(maxPage, page + 1));
        button(context, left + 6, fy, 56, 14, saving ? "Wohin?" : "Speichern", saving, mouseX, mouseY, () -> saving = !saving);
        for (int slot = 0; slot < 5; slot++) {
            int s = slot;
            button(context, gridX + 66 + slot * 16, fy, 14, 14, String.valueOf(slot + 1), Cosmetic.hasOutfit(slot),
                    mouseX, mouseY, () -> {
                        if (saving) Cosmetic.saveOutfit(s); else Cosmetic.loadOutfit(s);
                        saving = false;
                    });
        }

        // Große Vorschau, mit der Maus drehbar
        int px = left + w - preview + 1, bottom = top + h - 36;
        if (client.player != null) {
            var renderer = client.getEntityRenderDispatcher().getRenderer(client.player);
            var state = renderer.getAndUpdateRenderState(client.player, 1.0F);
            state.light = 0xF000F0;
            state.outlineColor = 0;
            if (state instanceof LivingEntityRenderState living) {
                living.bodyYaw = yaw;
                living.relativeHeadYaw = 0;
                living.pitch = 0;
            }
            Quaternionf camera = new Quaternionf().rotateX((float) Math.toRadians(tilt));
            Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(camera);
            // Um die Körpermitte drehen, damit die Figur im Bild bleibt
            Vector3f offset = rotation.transform(new Vector3f(0, state.height / 2 + 0.1F, 0)).negate();
            context.addEntity(state, Math.min(preview * 0.4F, (h - 80) / 2.7F), offset, rotation, camera,
                    px, top + 28, left + w - 2, bottom);
        }
        context.drawCenteredTextWithShadow(textRenderer, "< ziehen >", px + preview / 2, bottom + 4, 0xFFBBBBCC);
        if (category == Cosmetic.Category.BAND || category == Cosmetic.Category.HAT) {
            button(context, px + 8, bottom + 16, 14, 14, "-", false, mouseX, mouseY, () -> Cosmetic.changeHeadSize(-0.15F));
            context.drawCenteredTextWithShadow(textRenderer, "Abstand", px + preview / 2, bottom + 19, 0xFFFFFFFF);
            button(context, px + preview - 24, bottom + 16, 14, 14, "+", false, mouseX, mouseY, () -> Cosmetic.changeHeadSize(0.15F));
        }
    }

    private void button(DrawContext context, int x, int y, int w, int h, String label, boolean active,
                        int mouseX, int mouseY, Runnable action) {
        boolean over = inside(mouseX, mouseY, x, y, w, h);
        context.fill(x, y, x + w, y + h, active ? 0xFF6C4CFF : over ? 0xFF3D3760 : 0xFF232036);
        context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, action));
    }

    // Vorschaubild auf der Kachel (64 x 64), aus denselben Formen wie im Spiel
    private void thumbnail(DrawContext context, Cosmetic c, int x, int y, float time) {
        switch (c.category()) {
            case WINGS -> {
                for (int side : new int[]{-1, 1})
                    Shapes.wing(flat(context, x + 32 + side * 2, y + 30, 1.3F), c, side, time);
            }
            case CAPE -> {
                int[] image = CapeArt.frame(c);
                int step = Cosmetic.fast ? 2 : 1;
                for (int j = 0; j < CapeArt.H; j += step) {
                    int start = 0, color = image[j * CapeArt.W];
                    for (int i = step; i <= CapeArt.W; i += step) { // gleiche Farben zusammenfassen
                        int next = i < CapeArt.W ? image[j * CapeArt.W + i] : 0;
                        if (next == color) continue;
                        context.fill(x + 12 + start, y + j, x + 12 + i, y + j + step, color);
                        start = i;
                        color = next;
                    }
                }
            }
            case BAND -> Shapes.band(flat(context, x + 32, y + 50, 4.6F), c, 5.2F, time, 0);
            case HAT -> Shapes.hat(flat(context, x + 32, y + 78, 5), c, 5.2F, time);
            case AURA -> {
                context.fill(x + 29, y + 22, x + 35, y + 50, 0x90000000); // Spielerschatten
                Shapes.aura(flat(context, x + 32, y + 25, 1.5F), c, time);
            }
        }
    }

    // Zeichnet 3D-Formen flach ins Menü, Zeile für Zeile
    private Shapes.Sink flat(DrawContext context, float cx, float cy, float scale) {
        return (a, b, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4) -> {
            float[] xs = {cx + x1 * scale, cx + x2 * scale, cx + x3 * scale, cx + x4 * scale};
            float[] ys = {cy + (y1 + z1 * 0.2F) * scale, cy + (y2 + z2 * 0.2F) * scale,
                    cy + (y3 + z3 * 0.2F) * scale, cy + (y4 + z4 * 0.2F) * scale};
            float minY = Math.min(Math.min(ys[0], ys[1]), Math.min(ys[2], ys[3]));
            float maxY = Math.max(Math.max(ys[0], ys[1]), Math.max(ys[2], ys[3]));
            int first = (int) Math.floor(minY), last = Math.max(first + 1, Math.round(maxY));
            int step = Cosmetic.fast ? 2 : 1;
            for (int row = first; row < last; row += step) {
                float line = Math.max(minY, Math.min(maxY, row + step / 2F));
                float from = Float.MAX_VALUE, to = -Float.MAX_VALUE;
                for (int i = 0; i < 4; i++) {
                    int j = (i + 1) % 4;
                    if (line < Math.min(ys[i], ys[j]) || line > Math.max(ys[i], ys[j])) continue;
                    float x = ys[i] == ys[j] ? xs[i] : xs[i] + (xs[j] - xs[i]) * (line - ys[i]) / (ys[j] - ys[i]);
                    float other = ys[i] == ys[j] ? xs[j] : x;
                    from = Math.min(from, Math.min(x, other));
                    to = Math.max(to, Math.max(x, other));
                }
                if (from > to) continue;
                int start = Math.round(from);
                context.fill(start, row, Math.max(start + 1, Math.round(to)), Math.min(last, row + step), row - first < (last - first) / 2 ? a : b);
            }
        };
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (Hit hit : List.copyOf(hits)) {
            if (inside(click.x(), click.y(), hit.x, hit.y, hit.w, hit.h)) {
                hit.action.run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        yaw += (float) offsetX * 2;
        tilt = Math.max(-85, Math.min(85, tilt + (float) offsetY * 2));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical != 0) page = Math.max(0, Math.min(maxPage, page + (vertical > 0 ? -1 : 1)));
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
