package de.meinmod.cosmetics;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class CosmeticsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Cosmetic.load();
        Online.register();

        // Cosmetics mit anderen Spielern austauschen
        String[] lastSent = {null};
        ClientPlayNetworking.registerGlobalReceiver(Sync.Payload.ID, (payload, context) ->
                Cosmetic.OTHERS.put(payload.player(), Cosmetic.parseLook(payload.look())));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> lastSent[0] = null);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Cosmetic.OTHERS.clear();
            Online.forget();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.player.age % 10 != 0) return;
            String look = Cosmetic.myLook();
            if (!look.equals(lastSent[0]) && ClientPlayNetworking.canSend(Sync.Payload.ID)) {
                ClientPlayNetworking.send(new Sync.Payload(client.player.getUuid(), look));
                lastSent[0] = look;
            }
        });

        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Cosmetics Shop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ShopScreen(null));
            }
        });

        // Glutpartikel um die Flügel (nicht in der Ich-Perspektive)
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var p = client.player;
            var wings = Cosmetic.EQUIPPED.get(Cosmetic.Category.WINGS);
            if (p == null || client.isPaused() || wings == null || p.isInvisible()
                    || client.options.getPerspective().isFirstPerson()) return;
            double yaw = Math.toRadians(p.bodyYaw);
            double side = (p.getRandom().nextDouble() - 0.5) * 2.2;
            double x = p.getX() + Math.cos(yaw) * side + Math.sin(yaw) * 0.45;
            double z = p.getZ() + Math.sin(yaw) * side - Math.cos(yaw) * 0.45;
            double y = p.getY() + 0.7 + p.getRandom().nextDouble();
            SimpleParticleType[] types = {ParticleTypes.SMALL_FLAME, ParticleTypes.SNOWFLAKE, ParticleTypes.HAPPY_VILLAGER,
                    ParticleTypes.WITCH, ParticleTypes.WAX_ON, ParticleTypes.HEART, ParticleTypes.SMOKE,
                    ParticleTypes.END_ROD, ParticleTypes.END_ROD};
            if (p.age % 2 != 0) return;
            client.particleManager.addParticle(types[wings.theme()], x, y, z, 0, 0.01, 0);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof GameMenuScreen) {
                // Unterster breiter Button (Speichern/Verlassen) rückt nach unten, der Shop nimmt seinen Platz ein
                var buttons = Screens.getButtons(screen);
                var last = buttons.stream().filter(w -> w.getWidth() >= 180)
                        .max(java.util.Comparator.comparingInt(w -> w.getY())).orElse(null);
                int x = width / 2 - 102, y = height - 28, w2 = 204;
                if (last != null) {
                    x = last.getX();
                    y = last.getY();
                    w2 = last.getWidth();
                    last.setY(y + 24);
                }
                buttons.add(ButtonWidget
                        .builder(Text.literal("Cosmetics Shop"), b -> client.setScreen(new ShopScreen(screen)))
                        .dimensions(x, y, w2, 20)
                        .build());
            }
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer<?> player) {
                helper.register(new CosmeticRenderer(player));
            }
        });
    }
}
