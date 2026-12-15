package me.maartin0.CarpetSurvivalBots;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main implements ModInitializer {

    public final static String MOD_ID = "carpet-survival-bots";
    public static Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        Config.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> BotCommand.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(BotExpiry::tick);
        LOGGER.info("Carpet bots standing by!");
    }
}
