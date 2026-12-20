package com.gwmod;

import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Read-only anonymous Twitch chat (no login/token needed). */
public final class TwitchChat {
    volatile boolean connected;
    volatile String channel = "";
    private volatile boolean running;
    private volatile int gen;
    private Socket socket;

    public void connect(String ch, BiConsumer<String, String> onMessage, Consumer<String> status) {
        disconnect();
        final int my = ++gen;
        running = true;
        channel = ch;
        Thread t = new Thread(() -> {
            try {
                socket = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697);
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out.write("NICK justinfan" + (10000 + (int) (Math.random() * 80000)) + "\r\n");
                out.write("JOIN #" + ch.toLowerCase() + "\r\n");
                out.flush();
                if (gen == my) { connected = true; status.accept("Connected to twitch.tv/" + ch); }
                String line;
                while (running && gen == my && (line = in.readLine()) != null) {
                    if (line.startsWith("PING")) {
                        out.write("PONG :tmi.twitch.tv\r\n");
                        out.flush();
                    } else if (line.contains(" PRIVMSG #")) {
                        int bang = line.indexOf('!');
                        int msgStart = line.indexOf(" :", line.indexOf("PRIVMSG"));
                        if (line.startsWith(":") && bang > 1 && msgStart > 0) {
                            onMessage.accept(line.substring(1, bang), line.substring(msgStart + 2).trim());
                        }
                    }
                }
            } catch (IOException e) {
                if (gen == my && running) status.accept("Twitch chat error: " + e.getMessage());
            }
            if (gen == my) {
                boolean wasRunning = running;
                connected = false;
                if (wasRunning) status.accept("Twitch chat disconnected.");
            }
        }, "gwmod-twitch");
        t.setDaemon(true);
        t.start();
    }

    public void disconnect() {
        running = false;
        connected = false;
        gen++;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }
}
