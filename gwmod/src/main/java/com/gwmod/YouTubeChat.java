package com.gwmod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Reads the live chat of a public YouTube stream using the YouTube Data API (free API key needed). */
public final class YouTubeChat {
    volatile boolean connected;
    private volatile int gen;
    private final HttpClient http = HttpClient.newHttpClient();

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private JsonObject get(String url) throws IOException, InterruptedException {
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString());
        JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
        if (r.statusCode() != 200) {
            String msg = o.has("error") && o.getAsJsonObject("error").has("message")
                ? o.getAsJsonObject("error").get("message").getAsString() : r.body();
            throw new IOException("HTTP " + r.statusCode() + ": " + msg);
        }
        return o;
    }

    public void connect(String videoId, String apiKey, BiConsumer<String, String> onMessage, Consumer<String> status) {
        disconnect();
        final int my = ++gen;
        Thread t = new Thread(() -> {
            try {
                JsonObject v = get("https://www.googleapis.com/youtube/v3/videos?part=liveStreamingDetails&id=" + enc(videoId) + "&key=" + enc(apiKey));
                JsonArray items = v.getAsJsonArray("items");
                if (items == null || items.isEmpty()) { status.accept("YouTube: video not found - check the link."); return; }
                JsonObject det = items.get(0).getAsJsonObject().getAsJsonObject("liveStreamingDetails");
                if (det == null || !det.has("activeLiveChatId")) { status.accept("YouTube: that video isn't live right now."); return; }
                String chatId = det.get("activeLiveChatId").getAsString();
                if (gen == my) { connected = true; status.accept("Connected to your YouTube live chat"); }
                String token = null; boolean first = true;
                while (gen == my) {
                    String url = "https://www.googleapis.com/youtube/v3/liveChat/messages?liveChatId=" + enc(chatId)
                        + "&part=snippet,authorDetails&key=" + enc(apiKey) + (token != null ? "&pageToken=" + enc(token) : "");
                    JsonObject r = get(url);
                    if (!first && r.has("items")) {
                        for (JsonElement el : r.getAsJsonArray("items")) {
                            JsonObject it = el.getAsJsonObject();
                            JsonObject sn = it.getAsJsonObject("snippet"), au = it.getAsJsonObject("authorDetails");
                            if (sn != null && au != null && sn.has("displayMessage") && au.has("displayName"))
                                onMessage.accept(au.get("displayName").getAsString(), sn.get("displayMessage").getAsString().trim());
                        }
                    }
                    first = false;
                    token = r.has("nextPageToken") ? r.get("nextPageToken").getAsString() : token;
                    long wait = r.has("pollingIntervalMillis") ? r.get("pollingIntervalMillis").getAsLong() : 6000;
                    Thread.sleep(Math.max(6000, wait)); // slow polling keeps you inside the free daily quota
                }
            } catch (InterruptedException ignored) {
            } catch (Exception e) {
                if (gen == my) status.accept("YouTube error: " + e.getMessage());
            }
            if (gen == my) connected = false;
        }, "gwmod-youtube");
        t.setDaemon(true);
        t.start();
    }

    public void disconnect() { gen++; connected = false; }
}
