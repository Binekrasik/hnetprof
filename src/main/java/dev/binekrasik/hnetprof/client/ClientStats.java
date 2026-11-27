package dev.binekrasik.hnetprof.client;

import dev.binekrasik.hnetprof.network.StatsPayload;
import dev.binekrasik.hnetprof.stats.NetStats;
import java.util.concurrent.TimeUnit;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;

/** The latest statistics the server sent about this client. Accessed on the client thread only. */
public final class ClientStats {
    /** Statistics older than this are treated as missing, for example after the server stops sending them. */
    private static final long STALE_AFTER_NANOS = TimeUnit.SECONDS.toNanos(15);

    private static @Nullable NetStats latest;
    private static long receivedAt;

    private ClientStats() {
    }

    public static void handle(StatsPayload payload, IPayloadContext context) {
        latest = payload.stats();
        receivedAt = System.nanoTime();
    }

    /** @return the server's latest statistics, or {@code null} if the server doesn't send any */
    public static @Nullable NetStats current() {
        if (latest != null && System.nanoTime() - receivedAt > STALE_AFTER_NANOS) {
            latest = null;
        }
        return latest;
    }

    public static void reset() {
        latest = null;
    }
}
