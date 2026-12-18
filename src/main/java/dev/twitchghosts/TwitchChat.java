package dev.twitchghosts;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/** Anonymous, read-only connection to Twitch chat (no login needed). */
public final class TwitchChat {
    private static final AtomicInteger GEN = new AtomicInteger();
    private static volatile Socket socket;
    private static final int[] PALETTE = {0xFF7F7F, 0x7FFF9F, 0x7FBFFF, 0xFFDF7F, 0xDF7FFF, 0x7FFFFF, 0xFFA07F, 0xBFFF7F};

    private TwitchChat() {}

    public static synchronized void connect(String channel) {
        disconnect();
        final String ch = channel.toLowerCase().replace("#", "").trim();
        if (ch.isEmpty()) return;
        final int gen = GEN.incrementAndGet();
        Thread t = new Thread(() -> loop(ch, gen), "TwitchGhosts-IRC");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized void disconnect() {
        GEN.incrementAndGet();
        Socket s = socket;
        socket = null;
        if (s != null) {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    private static void loop(String ch, int gen) {
        long backoff = 2000;
        while (GEN.get() == gen) {
            try {
                run(ch, gen);
                backoff = 2000;
            } catch (Exception e) {
                if (GEN.get() == gen) TwitchGhostsClient.LOG.warn("Twitch connection lost: {}", e.toString());
            }
            if (GEN.get() != gen) return;
            try { Thread.sleep(backoff); } catch (InterruptedException e) { return; }
            backoff = Math.min(backoff * 2, 30000);
        }
    }

    private static void run(String ch, int gen) throws Exception {
        Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697);
        s.setSoTimeout(330_000);
        socket = s;
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));

        send(out, "CAP REQ :twitch.tv/tags");
        send(out, "PASS SCHMOOPIIE");
        send(out, "NICK justinfan" + (10000 + ThreadLocalRandom.current().nextInt(80000)));
        send(out, "JOIN #" + ch);

        String line;
        while (GEN.get() == gen && (line = in.readLine()) != null) {
            if (line.startsWith("PING")) {
                send(out, "PONG :tmi.twitch.tv");
            } else if (line.contains(" ROOMSTATE ")) {
                notifyChat("[GhostChat] Connected to #" + ch + ". Chat will now haunt you.");
            } else if (line.contains(" PRIVMSG ")) {
                handle(line);
            } else if (line.contains("RECONNECT")) {
                break;
            }
        }
        try { s.close(); } catch (Exception ignored) {}
    }

    private static void send(BufferedWriter out, String line) throws Exception {
        out.write(line + "\r\n");
        out.flush();
    }

    private static void handle(String line) {
        String tags = "";
        String rest = line;
        if (line.startsWith("@")) {
            int sp = line.indexOf(' ');
            if (sp < 0) return;
            tags = line.substring(1, sp);
            rest = line.substring(sp + 1);
        }
        String name = null;
        int color = -1;
        for (String tag : tags.split(";")) {
            int eq = tag.indexOf('=');
            if (eq < 0) continue;
            String k = tag.substring(0, eq);
            String v = tag.substring(eq + 1);
            if (k.equals("display-name")) name = v;
            else if (k.equals("color") && v.matches("#[0-9A-Fa-f]{6}")) color = Integer.parseInt(v.substring(1), 16);
        }
        if (name == null || name.isEmpty()) {
            if (rest.startsWith(":")) {
                int ex = rest.indexOf('!');
                if (ex > 0) name = rest.substring(1, ex);
            }
        }
        if (name == null || name.isEmpty()) name = "someone";

        int p = rest.indexOf(" PRIVMSG ");
        if (p < 0) return;
        int m = rest.indexOf(" :", p + 9);
        if (m < 0) return;
        String msg = rest.substring(m + 2).trim();
        if (msg.startsWith("\u0001ACTION ")) msg = msg.substring(8).replace("\u0001", "");
        if (msg.isEmpty()) return;

        if (color < 0) color = PALETTE[Math.floorMod(name.hashCode(), PALETTE.length)];

        final String fName = name;
        final int fColor = color;
        final String fMsg = msg;
        Minecraft.getInstance().execute(() -> GhostManager.spawn(fName, fColor, fMsg));
    }

    private static void notifyChat(String text) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), false);
        });
    }
}
