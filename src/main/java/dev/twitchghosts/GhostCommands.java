package dev.twitchghosts;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class GhostCommands {
    private GhostCommands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(literal("ghostchat")
            .then(literal("join")
                .then(argument("channel", StringArgumentType.word()).executes(ctx -> {
                    String ch = StringArgumentType.getString(ctx, "channel");
                    Config.get().channel = ch.toLowerCase().replace("#", "");
                    Config.save();
                    TwitchChat.connect(ch);
                    ctx.getSource().sendFeedback(Component.literal("[GhostChat] Connecting to #" + Config.get().channel + "..."));
                    return 1;
                })))
            .then(literal("leave").executes(ctx -> {
                TwitchChat.disconnect();
                ctx.getSource().sendFeedback(Component.literal("[GhostChat] Disconnected."));
                return 1;
            }))
            .then(literal("test")
                .then(argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                    GhostManager.spawn("TestGhost", 0xB48CFF, StringArgumentType.getString(ctx, "message"));
                    return 1;
                })))
            .then(literal("clear").executes(ctx -> {
                GhostManager.clear();
                return 1;
            }))
            .then(literal("lifetime")
                .then(argument("seconds", IntegerArgumentType.integer(2, 120)).executes(ctx -> {
                    Config.get().lifetimeSeconds = IntegerArgumentType.getInteger(ctx, "seconds");
                    Config.save();
                    ctx.getSource().sendFeedback(Component.literal("[GhostChat] Ghosts now last " + Config.get().lifetimeSeconds + "s."));
                    return 1;
                })))
            .then(literal("scale")
                .then(argument("scale", FloatArgumentType.floatArg(0.5f, 5f)).executes(ctx -> {
                    Config.get().scale = FloatArgumentType.getFloat(ctx, "scale");
                    Config.save();
                    ctx.getSource().sendFeedback(Component.literal("[GhostChat] Scale set to " + Config.get().scale + " (applies to new ghosts)."));
                    return 1;
                })))
        );
    }
}
