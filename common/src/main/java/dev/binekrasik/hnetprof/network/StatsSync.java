package dev.binekrasik.hnetprof.network;

import dev.binekrasik.hnetprof.ServerConfig;
import dev.binekrasik.hnetprof.probe.ProbeManager;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Periodically sends each player who has the mod installed their own statistics. */
public final class StatsSync {
    private static long nextSyncAt;

    private StatsSync() {
    }

    public static void tick(MinecraftServer server) {
        long now = System.nanoTime();
        if (now - nextSyncAt < 0) {
            return;
        }
        nextSyncAt = now + TimeUnit.MILLISECONDS.toNanos(ServerConfig.CLIENT_SYNC_INTERVAL_MS.getAsInt());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.connection.hasChannel(StatsPayload.TYPE)) {
                continue;
            }
            ProbeManager.stats(player.getUUID())
                    .ifPresent(stats -> PacketDistributor.sendToPlayer(player, new StatsPayload(stats)));
        }
    }
}
