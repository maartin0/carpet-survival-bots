package me.maartin0.CarpetSurvivalBots;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads config/carpet-survival-bots.toml once at startup.
 * Only flat {@code key = value} lines are supported, which is all this mod needs.
 */
public class Config {
    private static final double DEFAULT_EXPIRY_HOURS = 0;
    private static final String DEFAULT_FILE = """
            # Hours a player can be offline before their /bot is removed.
            # Decimals are allowed (e.g. 0.5). 0 (the default) never removes bots.
            expiry_hours = 0
            """;

    static double expiryHours = DEFAULT_EXPIRY_HOURS;

    static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(Main.MOD_ID + ".toml");
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Files.writeString(path, DEFAULT_FILE);
            } else {
                for (String line : Files.readAllLines(path)) {
                    line = line.strip();
                    int eq = line.indexOf('=');
                    if (line.isEmpty() || line.startsWith("#") || eq < 0) continue;
                    String key = line.substring(0, eq).strip();
                    String value = line.substring(eq + 1).split("#", 2)[0].strip();
                    if (key.equals("expiry_hours")) expiryHours = parseHours(value);
                    else Main.LOGGER.warn("Unknown key '{}' in {}", key, path);
                }
            }
        } catch (IOException e) {
            Main.LOGGER.warn("Couldn't read {}, using defaults", path, e);
            expiryHours = DEFAULT_EXPIRY_HOURS;
        }
        if (expiryHours == 0) Main.LOGGER.info("Bot expiry: disabled");
        else Main.LOGGER.info("Bot expiry: {} hours", expiryHours);
    }

    private static double parseHours(String value) {
        try {
            double hours = Double.parseDouble(value);
            if (Double.isFinite(hours) && hours >= 0) return hours;
        } catch (NumberFormatException ignored) {
        }
        Main.LOGGER.warn("Invalid expiry_hours '{}', using {}", value, DEFAULT_EXPIRY_HOURS);
        return DEFAULT_EXPIRY_HOURS;
    }

    /** "24" for whole hours, "0.5" otherwise. */
    static String formatHours() {
        return expiryHours == Math.rint(expiryHours) ? String.valueOf((long) expiryHours) : String.valueOf(expiryHours);
    }
}
