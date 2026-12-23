package de.meinmod.cosmetics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.util.*;

/** Teilt die Cosmetics über deinen eigenen Online-Dienst, auch auf öffentlichen Servern. */
public final class Online {
    // HIER die Adresse deines Cloudflare Workers eintragen (ohne / am Ende)
    private static final String URL = "";

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final Map<UUID, Long> ASKED = new HashMap<>();
    private static String lastSent;
    private static String key;
    private static int ticks;

    /** Beim Verlassen eines Servers neu abfragen. */
    public static void forget() { ASKED.clear(); }

    public static void register() {
        if (URL.isEmpty()) return;
        key = loadKey();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null || ++ticks % 200 != 0) return; // alle 10 Sekunden

            UUID me = client.player.getUuid();
            String look = Cosmetic.myLook();
            if (!look.equals(lastSent)) {
                lastSent = look;
                JsonObject body = new JsonObject();
                body.addProperty("id", me.toString());
                body.addProperty("key", key);
                body.addProperty("look", look);
                HTTP.sendAsync(HttpRequest.newBuilder(URI.create(URL))
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(),
                        HttpResponse.BodyHandlers.discarding());
            }

            // Spieler in der Nähe abfragen, jeden höchstens einmal pro Minute (echte Konten haben UUID-Version 4)
            long now = System.currentTimeMillis();
            var ids = client.world.getPlayers().stream().map(p -> p.getUuid())
                    .filter(id -> !id.equals(me) && id.version() == 4 && now - ASKED.getOrDefault(id, 0L) > 60_000)
                    .limit(40).toList();
            if (ids.isEmpty()) return;
            ids.forEach(id -> ASKED.put(id, now));
            String query = String.join(",", ids.stream().map(UUID::toString).toList());
            HTTP.sendAsync(HttpRequest.newBuilder(URI.create(URL + "?ids=" + query)).build(),
                    HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
                if (response.statusCode() != 200) return;
                client.execute(() -> {
                    try {
                        for (var entry : JsonParser.parseString(response.body()).getAsJsonObject().entrySet()) {
                            Cosmetic.OTHERS.put(UUID.fromString(entry.getKey()),
                                    Cosmetic.parseLook(entry.getValue().getAsString()));
                        }
                    } catch (RuntimeException e) { e.printStackTrace(); }
                });
            });
        });
    }

    // Geheimer Schlüssel, damit niemand deine Cosmetics überschreiben kann
    private static String loadKey() {
        var file = FabricLoader.getInstance().getConfigDir().resolve("cosmetics-key.txt");
        try {
            if (!Files.exists(file)) Files.writeString(file, UUID.randomUUID().toString());
            return Files.readString(file).trim();
        } catch (java.io.IOException e) {
            return UUID.randomUUID().toString();
        }
    }
}
