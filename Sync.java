package de.meinmod.cosmetics;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-Teil: gibt die ausgerüsteten Cosmetics an alle anderen mit der Mod weiter. */
public class Sync implements ModInitializer {
    public record Payload(UUID player, String look) implements CustomPayload {
        public static final CustomPayload.Id<Payload> ID = new CustomPayload.Id<>(Identifier.of("cosmetics", "sync"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, Payload::player, PacketCodecs.STRING, Payload::look, Payload::new);

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }

    private static final Map<UUID, String> LOOKS = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Payload.ID, Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Payload.ID, (payload, context) -> {
            var sender = context.player();
            UUID id = sender.getUuid(); // nie der UUID aus dem Paket vertrauen
            if (payload.look().length() > 500) return;
            boolean isNew = LOOKS.put(id, payload.look()) == null;
            for (var other : PlayerLookup.all(context.server())) {
                if (other == sender || !ServerPlayNetworking.canSend(other, Payload.ID)) continue;
                ServerPlayNetworking.send(other, new Payload(id, payload.look()));
                // Neue Spieler bekommen auch die Cosmetics der anderen
                String theirs = LOOKS.get(other.getUuid());
                if (isNew && theirs != null) ServerPlayNetworking.send(sender, new Payload(other.getUuid(), theirs));
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LOOKS.remove(handler.player.getUuid()));
    }
}
