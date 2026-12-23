package de.meinmod.cosmetics;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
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
    private static int filter = -1; // -1 = alle Farben
    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private int page, maxPage;
    private float yaw = 25; // Rückansicht, damit man Flügel und Cape sieht
    private boolean saving;

    public ShopScreen(Screen parent) {
        super(Text.literal("Cosmetics"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        hits.clear();
        float time = (System.currentTimeMillis() % 1_000_000) / 50F;

        int w = Math.min(width - 12, 480), h = Math.min(height - 12, 280);
        int left = (width - w) / 2, top = (height - h) / 2;
        int preview = w > 380 ? 130 : 92;

        context.fill(left - 1, top - 1, left + w + 1, top + h + 1, 0xFF6C4CFF);
        context.fill(left, top, left + w, top + h, 0xF20E0E16);
        context.fill(left, top, left + w, top + 22, 0xFF1B1830);
        context.drawTextWithShadow(textRenderer, "COSMETICS", left + 8, top + 7, 0xFFFFFFFF);
        button(context, left + w - 18, top + 4, 14, 14, "x", false, mouseX, mouseY, this::close);

        // Farbfilter
        for (int i = -1; i < 9; i++) {
            int fx = left + 76 + (i + 1) * 13, value = i;
            int color = i < 0 ? 0xFF888899 : new Cosmetic(category, 0, i).color(1, time);
            context.fill(fx - 1, top + 5, fx + 11, top + 17, filter == i ? 0xFFFFFFFF : 0xFF000000);
            context.fill(fx, top + 6, fx + 10, top + 16, color);
            hits.add(new Hit(fx, top + 6, 10, 10, () -> { filter = value; page = 0; }));
        }

        // Kategorien
        int y = top + 28;
        for (Cosmetic.Category c : Cosmetic.Category.values()) {
            button(context, left + 5, y, 56, 18, c.title, c == category, mouseX, mouseY, () -> { category = c; page = 0; });
            y += 22;
        }

        // Karten
        List<Cosmetic> shown = Cosmetic.ALL.stream()
                .filter(c -> c.category() == category && (filter < 0 || c.theme() == filter)).toList();
        int gridX = left + 66, gridW = w - 66 - preview;
        int cols = Math.max(1, gridW / 52), rows = Math.max(1, (h - 56) / 82), per = cols * rows;
        maxPage = Math.max(0, (shown.size() - 1) / per);
        page = Math.min(page, maxPage);
        String hover = "";
        for (int i = 0; i < per && page * per + i < shown.size(); i++) {
            Cosmetic c = shown.get(page * per + i);
            int x = gridX + i % cols * 52, cy = top + 28 + i / cols * 82;
            boolean on = c.equals(Cosmetic.EQUIPPED.get(c.category()));
            boolean over = inside(mouseX, mouseY, x, cy, 48, 78);
            context.fill(x, cy, x + 48, cy + 78, on ? 0xFF3BFF8B : over ? 0xFF8C6CFF : 0xFF2A2740);
            context.fillGradient(x + 1, cy + 1, x + 47, cy + 77, 0xFF1C1A2C, (c.color(0, time) & 0xFFFFFF) | 0xFF000000);
            thumbnail(context, c, x + 4, cy + 3, time);
            context.drawCenteredTextWithShadow(textRenderer, c.category().styles[c.style()], x + 24, cy + 68, 0xFFFFFFFF);
            if (over) hover = c.title();
            hits.add(new Hit(x, cy, 48, 78, () -> Cosmetic.toggle(c)));
        }

        // Fußzeile: Seiten und gespeicherte Kombinationen
        int fy = top + h - 22;
        button(context, gridX, fy, 16, 16, "<", false, mouseX, mouseY, () -> page = Math.max(0, page - 1));
        context.drawCenteredTextWithShadow(textRenderer, (page + 1) + "/" + (maxPage + 1), gridX + 36, fy + 4, 0xFFFFFFFF);
        button(context, gridX + 56, fy, 16, 16, ">", false, mouseX, mouseY, () -> page = Math.min(maxPage, page + 1));
        button(context, left + 5, fy, 56, 16, saving ? "Wohin?" : "Speichern", saving, mouseX, mouseY, () -> saving = !saving);
        for (int slot = 0; slot < 5; slot++) {
            int s = slot;
            button(context, gridX + 80 + slot * 18, fy, 16, 16, String.valueOf(slot + 1), Cosmetic.hasOutfit(slot),
                    mouseX, mouseY, () -> {
                        if (saving) Cosmetic.saveOutfit(s); else Cosmetic.loadOutfit(s);
                        saving = false;
                    });
        }

        // Vorschau mit eigenem Skin, mit der Maus drehbar
        int px = left + w - preview + 2;
        context.fillGradient(px, top + 26, left + w - 4, top + h - 26, 0xFF1A1730, 0xFF2B2250);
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
            context.addEntity(state, Math.min(preview * 0.42F, (h - 60) / 2.6F),
                    new Vector3f(0, state.height / 2 + 0.1F, 0), new Quaternionf().rotateZ((float) Math.PI), null,
                    px, top + 26, left + w - 4, top + h - 26);
        }
        context.drawCenteredTextWithShadow(textRenderer, "< ziehen >", px + preview / 2 - 3, top + h - 18, 0xFF9999BB);
        context.drawCenteredTextWithShadow(textRenderer, hover, width / 2, top + h - 34, 0xFFFFE27A);
    }

    private void button(DrawContext context, int x, int y, int w, int h, String label, boolean active,
                        int mouseX, int mouseY, Runnable action) {
        boolean over = inside(mouseX, mouseY, x, y, w, h);
        context.fill(x, y, x + w, y + h, active ? 0xFF6C4CFF : over ? 0xFF3D3760 : 0xFF232036);
        context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, action));
    }

    private void thumbnail(DrawContext context, Cosmetic c, int x, int y, float time) {
        if (c.category() == Cosmetic.Category.CAPE) {
            for (int j = 0; j < CapeArt.H; j++)
                for (int i = 0; i < CapeArt.W; i++) {
                    int px = x + i * 2, py = y + j * 2;
                    context.fill(px, py, px + 2, py + 2, CapeArt.pixel(c, i, j, time));
                }
            return;
        }
        String[] art = switch (c.category()) {
            case WINGS -> new String[]{"+..........+", "++........++", "#++......++#", "##++....++##", "-##++..++##-",
                    "#-##++++##-#", ".#-##..##-#.", "..#-....-#..", "...#....#..."};
            case BAND -> new String[]{"............", "............", "++++++++++..", "#####++####.", "----------#.", "...........#"};
            case HAT -> new String[]{"............", "+....++....+", "#+..+##+..+#", "##++####++##", "############", "------------"};
            default -> new String[]{".....++.....", "..+..##..+..", "...#....#...", "+#...++...#+", "...#....#...", "..+..##..+..", ".....++....."};
        };
        // Sanfte Bewegung
        int bob = (int) Math.round(Math.sin(time * 0.15F) * 2);
        for (int row = 0; row < art.length; row++)
            for (int col = 0; col < art[row].length(); col++) {
                int shade = "-#+".indexOf(art[row].charAt(col));
                if (shade < 0) continue;
                int px = x + 2 + col * 3, py = y + 14 + bob + row * 4;
                context.fill(px, py, px + 3, py + 4, c.color(shade, time + col * 3));
            }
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
