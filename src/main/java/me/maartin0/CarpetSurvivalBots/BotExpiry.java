package me.maartin0.CarpetSurvivalBots;

import carpet.patches.EntityPlayerMPFake;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kicks a bot once its owner hasn't been online for {@code expiry_hours} (see {@link Config}).
 * Kept in memory only: Carpet bots don't survive a server restart.
 */
public class BotExpiry {
    private static final int CHECK_INTERVAL_TICKS = 20 * 60;

    // bot name -> when its owner was last seen online
    private static final Map<String, Long> lastSeen = new HashMap<>();

    public static void markSeen(String botName) {
        lastSeen.put(botName, System.currentTimeMillis());
    }

    public static void tick(MinecraftServer server) {
        if (Config.expiryHours == 0 || server.getTickCount() % CHECK_INTERVAL_TICKS != 0) return;
        long now = System.currentTimeMillis();
        long maxAgeMs = (long) (Config.expiryHours * 3_600_000);
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            String name = player.getGameProfile().name();
            if (!(player instanceof EntityPlayerMPFake bot)) {
                markSeen(BotCommand.botNameFor(name));
                continue;
            }
            Long seen = lastSeen.get(name);
            if (seen != null && now - seen > maxAgeMs) {
                lastSeen.remove(name);
                String reason = "Owner hasn't been online for " + Config.formatHours() + " hours";
                Main.LOGGER.info("Removing bot {}: {}", name, reason);
                bot.kill(Component.literal(reason));
            }
        }
    }
}
