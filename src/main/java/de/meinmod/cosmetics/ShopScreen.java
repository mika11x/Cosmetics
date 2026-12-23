package de.meinmod.cosmetics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ShopScreen extends Screen {
    private final Screen parent;

    public ShopScreen(Screen parent) {
        super(Text.literal("Cosmetics Shop"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 160;
        int y = 40;
        for (Cosmetic c : Cosmetic.values()) {
            addDrawableChild(ButtonWidget.builder(label(c), b -> {
                c.equipped = !c.equipped;
                b.setMessage(label(c));
                Cosmetic.save();
            }).dimensions(x, y, 200, 20).build());
            y += 24;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> close())
                .dimensions(width / 2 - 100, height - 28, 200, 20).build());
    }

    private Text label(Cosmetic c) {
        return Text.literal(c.title + (c.equipped ? ": §aAusgerüstet" : ": §7Kostenlos"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 16, 0xFFFFFFFF);
        if (client.player != null) {
            int left = width / 2 + 60;
            InventoryScreen.drawEntity(context, left, 40, left + 100, 180, 50,
                    0.0625F, mouseX, mouseY, client.player);
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
