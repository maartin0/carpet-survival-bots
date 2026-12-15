package me.maartin0.CarpetSurvivalBots;

import carpet.CarpetSettings;
import carpet.fakes.ServerPlayerInterface;
import carpet.helpers.EntityPlayerActionPack;
import carpet.helpers.EntityPlayerActionPack.ActionType;
import carpet.patches.EntityPlayerMPFake;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec2;

import java.util.function.Consumer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class BotCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> command = literal("bot")
            .then(literal("stop").executes(manipulation(EntityPlayerActionPack::stopAll)))
            .then(makeActionCommand("use", ActionType.USE))
            .then(makeActionCommand("jump", ActionType.JUMP))
            .then(makeActionCommand("attack", ActionType.ATTACK))
            .then(makeActionCommand("drop", ActionType.DROP_ITEM))
            .then(makeDropCommand("drop", false))
            .then(makeActionCommand("dropStack", ActionType.DROP_STACK))
            .then(makeDropCommand("dropStack", true))
            .then(makeActionCommand("swapHands", ActionType.SWAP_HANDS))
            .then(literal("hotbar")
                    .then(argument("slot", Args.integer(1, 9))
                            .executes(c -> manipulate(c, ap -> ap.setSlot(Args.getInteger(c, "slot"))))))
            .then(literal("mount").executes(manipulation(ap -> ap.mount(true)))
                    .then(literal("anything").executes(manipulation(ap -> ap.mount(false)))))
            .then(literal("dismount").executes(manipulation(EntityPlayerActionPack::dismount)))
            .then(literal("sneak").executes(manipulation(ap -> ap.setSneaking(true))))
            .then(literal("unsneak").executes(manipulation(ap -> ap.setSneaking(false))))
            .then(literal("sprint").executes(manipulation(ap -> ap.setSprinting(true))))
            .then(literal("unsprint").executes(manipulation(ap -> ap.setSprinting(false))))
            .then(literal("look")
                    .then(literal("north").executes(manipulation(ap -> ap.look(Direction.NORTH))))
                    .then(literal("south").executes(manipulation(ap -> ap.look(Direction.SOUTH))))
                    .then(literal("east").executes(manipulation(ap -> ap.look(Direction.EAST))))
                    .then(literal("west").executes(manipulation(ap -> ap.look(Direction.WEST))))
                    .then(literal("up").executes(manipulation(ap -> ap.look(Direction.UP))))
                    .then(literal("down").executes(manipulation(ap -> ap.look(Direction.DOWN))))
                    .then(literal("at").then(argument("position", Args.vec3())
                            .executes(c -> manipulate(c, ap -> ap.lookAt(Vec3Argument.getVec3(c, "position"))))))
                    .then(argument("direction", Args.rotation())
                            .executes(c -> manipulate(c, ap -> ap.look(RotationArgument.getRotation(c, "direction").getRotation(c.getSource())))))
            ).then(literal("turn")
                    .then(literal("left").executes(manipulation(ap -> ap.turn(-90, 0))))
                    .then(literal("right").executes(manipulation(ap -> ap.turn(90, 0))))
                    .then(literal("back").executes(manipulation(ap -> ap.turn(180, 0))))
                    .then(argument("rotation", Args.rotation())
                            .executes(c -> manipulate(c, ap -> ap.turn(RotationArgument.getRotation(c, "rotation").getRotation(c.getSource())))))
            ).then(literal("move").executes(manipulation(EntityPlayerActionPack::stopMovement))
                    .then(literal("forward").executes(manipulation(ap -> ap.setForward(1))))
                    .then(literal("backward").executes(manipulation(ap -> ap.setForward(-1))))
                    .then(literal("left").executes(manipulation(ap -> ap.setStrafing(1))))
                    .then(literal("right").executes(manipulation(ap -> ap.setStrafing(-1))))
            ).then(literal("spawn").executes(BotCommand::spawn));
        dispatcher.register(command);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> makeActionCommand(String actionName, ActionType type) {
        return literal(actionName)
                .executes(manipulation(ap -> ap.start(type, EntityPlayerActionPack.Action.once())))
                .then(literal("once").executes(manipulation(ap -> ap.start(type, EntityPlayerActionPack.Action.once()))))
                .then(literal("continuous").executes(manipulation(ap -> ap.start(type, EntityPlayerActionPack.Action.continuous()))))
                .then(literal("interval").then(argument("ticks", Args.integer(1, Integer.MAX_VALUE))
                        .executes(c -> manipulate(c, ap -> ap.start(type, EntityPlayerActionPack.Action.interval(Args.getInteger(c, "ticks")))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> makeDropCommand(String actionName, boolean dropAll) {
        return literal(actionName)
                .then(literal("all").executes(manipulation(ap -> ap.drop(-2, dropAll))))
                .then(literal("mainhand").executes(manipulation(ap -> ap.drop(-1, dropAll))))
                .then(literal("offhand").executes(manipulation(ap -> ap.drop(40, dropAll))))
                .then(argument("slot", Args.integer(0, 40)).
                        executes(c -> manipulate(c, ap -> ap.drop(Args.getInteger(c, "slot"), dropAll))));
    }

    public static String botNameFor(String playerName) {
        if (playerName.length() >= 16) return "#" + playerName.substring(1);
        else return "#" + playerName;
    }

    private static String getPlayerName(CommandContext<CommandSourceStack> context) {
        return botNameFor(context.getSource().getTextName());
    }

    private static ServerPlayer getPlayer(CommandContext<CommandSourceStack> context) {
        String playerName = getPlayerName(context);
        MinecraftServer server = context.getSource().getServer();
        return server.getPlayerList().getPlayerByName(playerName);
    }

    private static String formatLocation(ServerPlayer entity) {
        return String.format("%s %s %s in %s", entity.getBlockX(), entity.getBlockY(), entity.getBlockZ(), entity.level().dimension().identifier().toString());
    }

    private static void reply(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendSuccess(() -> Component.literal(message), false);
    }

    private static int spawn(CommandContext<CommandSourceStack> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayer player) || player.gameMode() != GameType.SURVIVAL) {
            context.getSource().sendFailure(Component.literal("You can only spawn your bot while in survival mode"));
            return 0;
        }
        ServerPlayer existing = getPlayer(context);
        if (existing != null) {
            reply(context, String.format("Your bot is already spawned! It's at %s", formatLocation(existing)));
            return 0;
        }
        CommandSourceStack source = context.getSource();
        Vec2 facing = source.getRotation();
        String botName = getPlayerName(context);
        BotExpiry.markSeen(botName);
        if (CarpetSettings.allowSpawningOfflinePlayers) {
            source.getServer().services().nameToIdCache().add(new NameAndId(UUIDUtil.createOfflinePlayerUUID(botName), botName));
        }
        EntityPlayerMPFake.createFake(
                botName,
                source.getServer(),
                source.getPosition(),
                facing.y, facing.x,
                source.getLevel().dimension(),
                GameType.SURVIVAL,
                false
        );
        return 1;
    }

    private static int manipulate(CommandContext<CommandSourceStack> context, Consumer<EntityPlayerActionPack> action) {
        ServerPlayer player = getPlayer(context);
        if (player == null) {
            reply(context, "Can't get player from context");
            return 0;
        }
        action.accept(((ServerPlayerInterface) player).getActionPack());
        return 1;
    }

    private static Command<CommandSourceStack> manipulation(Consumer<EntityPlayerActionPack> action) {
        return c -> manipulate(c, action);
    }
}
