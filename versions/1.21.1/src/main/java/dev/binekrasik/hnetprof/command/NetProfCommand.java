package dev.binekrasik.hnetprof.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * {@code /netprof watch <player>} and {@code /netprof stop [player]}. Requires operator permission
 * level 2, the same as {@code /gamemode}.
 */
public final class NetProfCommand {
    private NetProfCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("netprof")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("watch")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(NetProfCommand::watch)))
                .then(Commands.literal("stop")
                        .executes(NetProfCommand::stopAll)
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(NetProfCommand::stop))));
    }

    private static int watch(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        if (!WatchManager.start(watcherId(source), target)) {
            source.sendFailure(StatsReport.message("You are already watching " + target.getScoreboardName() + "."));
            return 0;
        }
        source.sendSuccess(() -> StatsReport.message("Watching " + target.getScoreboardName()
                + ". Use /netprof stop to end."), false);
        return 1;
    }

    private static int stop(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        if (!WatchManager.stop(watcherId(source), target.getUUID())) {
            source.sendFailure(StatsReport.message("You aren't watching " + target.getScoreboardName() + "."));
            return 0;
        }
        source.sendSuccess(() -> StatsReport.message("Stopped watching " + target.getScoreboardName() + "."), false);
        return 1;
    }

    private static int stopAll(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int stopped = WatchManager.stopAll(watcherId(source));
        if (stopped == 0) {
            source.sendFailure(StatsReport.message("You aren't watching anyone."));
            return 0;
        }
        source.sendSuccess(() -> StatsReport.message("Stopped watching " + stopped
                + (stopped == 1 ? " player." : " players.")), false);
        return stopped;
    }

    /** Players are tracked by UUID; every other source reports to the server console. */
    private static @Nullable UUID watcherId(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player == null ? null : player.getUUID();
    }
}
