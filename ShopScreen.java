package de.meinmod.cosmetics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;

public class ShopScreen extends Screen {
    private static Cosmetic.Category category = Cosmetic.Category.WINGS;
    private static final int TILE = 54, STEP = 58, LEFT = 86;

    private final Screen parent;
    private final List<ButtonWidget> tiles = new ArrayList<>();
    private List<Cosmetic> shown = new ArrayList<>();
    private String query = "";
    private int page, cols, rows, preview;

    public ShopScreen(Screen parent) {
        super(Text.literal("Cosmetics"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        tiles.clear();
        preview = width >= 380 ? 100 : 0;
        cols = Math.max(1, (width - LEFT - preview - 8) / STEP);
        rows = Math.max(1, (height - 68) / STEP);

        TextFieldWidget search = new TextFieldWidget(textRenderer, LEFT, 8, 130, 20, Text.literal("Suche"));
        search.setPlaceholder(Text.literal("Suchen..."));
        search.setText(query);
        search.setChangedListener(text -> { query = text; page = 0; refresh(); });
        addDrawableChild(search);

        int y = 34;
        for (Cosmetic.Category c : Cosmetic.Category.values()) {
            addDrawableChild(ButtonWidget.builder(Text.literal(c.title), b -> { category = c; page = 0; refresh(); })
                    .dimensions(8, y, 70, 20).build());
            y += 22;
        }

        for (int i = 0; i < cols * rows; i++) {
            int index = i;
            tiles.add(addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
                int n = page * cols * rows + index;
                if (n < shown.size()) Cosmetic.toggle(shown.get(n));
            }).dimensions(LEFT + i % cols * STEP, 34 + i / cols * STEP, TILE, TILE).build()));
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> turn(-1)).dimensions(LEFT, height - 28, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> turn(1)).dimensions(LEFT + 60, height - 28, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> close()).dimensions(8, height - 28, 70, 20).build());
        refresh();
    }

    private void refresh() {
        String q = query.toLowerCase();
        shown = Cosmetic.ALL.stream()
                .filter(c -> c.category() == category && c.title().toLowerCase().contains(q)).toList();
        page = Math.max(0, Math.min(page, pages() - 1));
        for (int i = 0; i < tiles.size(); i++) tiles.get(i).visible = page * cols * rows + i < shown.size();
    }

    private int pages() { return Math.max(1, (shown.size() + cols * rows - 1) / (cols * rows)); }

    private void turn(int direction) { page += direction; refresh(); }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical != 0) turn(vertical > 0 ? -1 : 1);
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        float time = (System.currentTimeMillis() % 1_000_000) / 50F;
        String hover = "";
        for (int i = 0; i < tiles.size() && tiles.get(i).visible; i++) {
            Cosmetic c = shown.get(page * cols * rows + i);
            int x = tiles.get(i).getX(), y = tiles.get(i).getY();
            boolean on = Cosmetic.EQUIPPED.get(c.category()) == c || c.equals(Cosmetic.EQUIPPED.get(c.category()));
            icon(context, c, x + 9, y + 6, time);
            context.drawCenteredTextWithShadow(textRenderer, c.category().styles[c.style()], x + TILE / 2, y + 40, 0xFFFFFFFF);
            if (on) { // grüner Rahmen
                context.fill(x, y, x + TILE, y + 2, 0xFF3BFF6B);
                context.fill(x, y + TILE - 2, x + TILE, y + TILE, 0xFF3BFF6B);
                context.fill(x, y, x + 2, y + TILE, 0xFF3BFF6B);
                context.fill(x + TILE - 2, y, x + TILE, y + TILE, 0xFF3BFF6B);
            }
            if (tiles.get(i).isHovered()) hover = c.title() + (on ? " - ausgerüstet" : " - kostenlos");
        }
        context.drawCenteredTextWithShadow(textRenderer, (page + 1) + "/" + pages(), LEFT + 40, height - 22, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, hover, LEFT + 90, height - 22, 0xFFFFE27A);
        if (preview > 0 && client.player != null) {
            InventoryScreen.drawEntity(context, width - preview, 40, width - 8, height - 40, 55,
                    0.0625F, mouseX, mouseY, client.player);
        }
    }

    // Kleine Pixel-Bilder für die Kacheln
    private void icon(DrawContext context, Cosmetic c, int x, int y, float time) {
        String[] art = switch (c.category()) {
            case WINGS -> new String[]{"+.........+", "++.......++", "#++.....++#", "##++...++##", "-##++.++##-", ".-##...##-.", "..-.....-.."};
            case CAPE -> new String[]{"..-######-.", "..##+++###.", "..###+####.", "..##+++###.", "..####+###.", "..##+++###.", "..-######-."};
            case BAND -> new String[]{"...........", "...........", "+++++++++..", "####+####..", "---------#.", "..........#", "..........."};
            case HAT -> new String[]{"...........", "+....+....+", "#+..+#+..+#", "##++###++##", "###########", "-----------", "..........."};
            case AURA -> new String[]{".....+.....", "..+..#..+..", "...#...#...", "+#...+...#+", "...#...#...", "..+..#..+..", ".....+....."};
        };
        for (int row = 0; row < art.length; row++) {
            for (int col = 0; col < art[row].length(); col++) {
                int shade = "-#+".indexOf(art[row].charAt(col));
                if (shade < 0) continue;
                int px = x + col * 3 + 1, py = y + row * 4 + 2;
                context.fill(px, py, px + 3, py + 4, c.color(shade, time));
            }
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
