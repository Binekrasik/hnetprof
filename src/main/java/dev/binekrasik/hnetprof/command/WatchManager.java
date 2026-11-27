package dev.binekrasik.hnetprof.command;

import dev.binekrasik.hnetprof.ServerConfig;
import dev.binekrasik.hnetprof.probe.ProbeManager;
import dev.binekrasik.hnetprof.stats.NetStats;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the active {@code /netprof watch} subscriptions and sends their reports.
 *
 * <p>A watcher is either a player, identified by UUID, or the server console ({@code null}).
 * All methods run on the server thread.
 */
public final class WatchManager {
    private static final List<Watch> WATCHES = new ArrayList<>();

    private WatchManager() {
    }

    /** @return {@code false} if the watcher was already watching the target */
    public static boolean start(@Nullable UUID watcher, ServerPlayer target) {
        for (Watch watch : WATCHES) {
            if (watch.matches(watcher, target.getUUID())) {
                return false;
            }
        }
        WATCHES.add(new Watch(watcher, target.getUUID(), target.getScoreboardName()));
        return true;
    }

    /** Stops every watch the watcher has and returns how many there were. */
    public static int stopAll(@Nullable UUID watcher) {
        int before = WATCHES.size();
        WATCHES.removeIf(watch -> Objects.equals(watch.watcher, watcher));
        return before - WATCHES.size();
    }

    public static boolean stop(@Nullable UUID watcher, UUID target) {
        return WATCHES.removeIf(watch -> watch.matches(watcher, target));
    }

    public static void clear() {
        WATCHES.clear();
    }

    public static void tick(MinecraftServer server) {
        if (WATCHES.isEmpty()) {
            return;
        }
        long now = System.nanoTime();
        long interval = TimeUnit.SECONDS.toNanos(ServerConfig.WATCH_INTERVAL_SECONDS.getAsInt());
        Iterator<Watch> iterator = WATCHES.iterator();
        while (iterator.hasNext()) {
            Watch watch = iterator.next();
            if (now - watch.nextReportAt < 0) {
                continue;
            }
            watch.nextReportAt = now + interval;

            ServerPlayer watcherPlayer = null;
            if (watch.watcher != null) {
                watcherPlayer = server.getPlayerList().getPlayer(watch.watcher);
                if (watcherPlayer == null) {
                    iterator.remove();
                    continue;
                }
            }

            ServerPlayer target = server.getPlayerList().getPlayer(watch.target);
            NetStats stats = target == null ? null : ProbeManager.stats(watch.target).orElse(null);
            if (stats == null) {
                send(server, watcherPlayer, StatsReport.message(watch.targetName + " disconnected. Stopped watching."));
                iterator.remove();
                continue;
            }
            send(server, watcherPlayer, StatsReport.report(target.getScoreboardName(), stats));
        }
    }

    private static void send(MinecraftServer server, @Nullable ServerPlayer watcher, Component message) {
        if (watcher != null) {
            watcher.sendSystemMessage(message);
        } else {
            server.sendSystemMessage(message);
        }
    }

    private static final class Watch {
        final @Nullable UUID watcher;
        final UUID target;
        final String targetName;
        long nextReportAt = System.nanoTime();

        Watch(@Nullable UUID watcher, UUID target, String targetName) {
            this.watcher = watcher;
            this.target = target;
            this.targetName = targetName;
        }

        boolean matches(@Nullable UUID watcher, UUID target) {
            return Objects.equals(this.watcher, watcher) && this.target.equals(target);
        }
    }
}
