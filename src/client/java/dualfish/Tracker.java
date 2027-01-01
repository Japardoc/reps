package dualfish;

import java.io.*;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.Properties;
import java.util.concurrent.*;
import java.util.regex.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.*;

public class Tracker {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static BigDecimal lastMoney, lastScales;
    private static String lastCatch = "";
    private static long lastTime, waitingUntil;

    public static void onText(String raw) {
        String text = raw.replaceAll("§.", "").trim();
        long now = System.currentTimeMillis();
        String lower = text.toLowerCase();

        if ((lower.contains("dualtoken") || lower.contains("dual token")) && !text.contains(":")) {
            String me = Minecraft.getInstance().getUser().getName().toLowerCase();
            if (lower.contains("you") || lower.contains(me)) send("🪙 " + text, true);
        }

        if (text.startsWith("CAUGHT!")) {
            String fish = text.substring(7).trim();
            if (fish.isEmpty()) waitingUntil = now + 1000;
            else caught(fish, now);
        } else if (now < waitingUntil && !text.isEmpty()) {
            waitingUntil = 0;
            caught(text, now);
        }
    }

    private static void caught(String fish, long now) {
        if (fish.equals(lastCatch) && now - lastTime < 3000) return;
        lastCatch = fish;
        lastTime = now;
        // wait a moment so the sidebar has updated
        CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS).execute(() -> Minecraft.getInstance().execute(() -> {
            BigDecimal money = sidebar("Money:"), scales = sidebar("Scales:");
            send("🎣 " + fish + "\n💰 " + show(money, lastMoney) + "\n⚓ " + show(scales, lastScales) + " scales", false);
            if (money != null) lastMoney = money;
            if (scales != null) lastScales = scales;
        }));
    }

    private static String show(BigDecimal now, BigDecimal before) {
        if (now == null) return "not found";
        if (before == null) return "total " + now.toPlainString();
        BigDecimal d = now.subtract(before);
        return (d.signum() >= 0 ? "+" : "") + d.toPlainString() + " (total " + now.toPlainString() + ")";
    }

    private static BigDecimal sidebar(String label) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        Scoreboard board = level.getScoreboard();
        Objective obj = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (obj == null) return null;
        for (PlayerScoreEntry e : board.listPlayerScores(obj)) {
            Component name = e.display() != null ? e.display()
                : PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), Component.literal(e.owner()));
            String line = name.getString().replaceAll("§.", "");
            int i = line.indexOf(label);
            if (i < 0) continue;
            Matcher m = Pattern.compile("[0-9][0-9,]*(\\.[0-9]+)?").matcher(line.substring(i));
            if (m.find()) return new BigDecimal(m.group().replace(",", ""));
        }
        return null;
    }

    private static void send(String message, boolean ping) {
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("dualfish.properties");
            if (!Files.exists(file)) Files.writeString(file, "webhook=\nuserId=\npingEveryCatch=false\n");
            Properties c = new Properties();
            try (Reader r = Files.newBufferedReader(file)) { c.load(r); }
            String url = c.getProperty("webhook", "").trim();
            if (url.isEmpty()) return;
            if (ping || Boolean.parseBoolean(c.getProperty("pingEveryCatch")))
                message = "<@" + c.getProperty("userId", "").trim() + "> " + message;
            String json = "{\"content\":\"" + message.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"}";
            HTTP.sendAsync(HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.discarding());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
