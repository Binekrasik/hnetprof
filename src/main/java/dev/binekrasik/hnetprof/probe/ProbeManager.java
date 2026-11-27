package dev.binekrasik.hnetprof.probe;

import com.mojang.logging.LogUtils;
import dev.binekrasik.hnetprof.ServerConfig;
import dev.binekrasik.hnetprof.stats.NetStats;
import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

/** Installs a {@link ProbeHandler} on every player's connection and keeps track of them. */
public final class ProbeManager {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PACKET_HANDLER = "packet_handler";
    private static final Map<UUID, ProbeHandler> HANDLERS = new ConcurrentHashMap<>();

    private ProbeManager() {
    }

    public static void attach(ServerPlayer player) {
        Channel channel = player.connection.getConnection().channel();
        if (channel == null) {
            return;
        }
        ProbeHandler handler = new ProbeHandler(ServerConfig.probeSettings());
        try {
            ChannelPipeline pipeline = channel.pipeline();
            if (pipeline.get(ProbeHandler.NAME) != null) {
                pipeline.remove(ProbeHandler.NAME);
            }
            pipeline.addBefore(PACKET_HANDLER, ProbeHandler.NAME, handler);
            HANDLERS.put(player.getUUID(), handler);
        } catch (RuntimeException e) {
            LOGGER.warn("Couldn't attach the network probe to {}'s connection", player.getScoreboardName(), e);
        }
    }

    public static void detach(ServerPlayer player) {
        ProbeHandler handler = HANDLERS.remove(player.getUUID());
        if (handler == null) {
            return;
        }
        Channel channel = player.connection.getConnection().channel();
        if (channel != null && channel.isOpen()) {
            try {
                channel.pipeline().remove(handler);
            } catch (RuntimeException ignored) {
                // Already removed with the channel.
            }
        }
    }

    public static Optional<NetStats> stats(UUID player) {
        ProbeHandler handler = HANDLERS.get(player);
        return handler == null ? Optional.empty() : Optional.of(handler.snapshot());
    }

    public static void reconfigureAll() {
        ServerConfig.ProbeSettings settings = ServerConfig.probeSettings();
        HANDLERS.values().forEach(handler -> handler.reconfigure(settings));
    }

    public static void clear() {
        HANDLERS.clear();
    }
}
