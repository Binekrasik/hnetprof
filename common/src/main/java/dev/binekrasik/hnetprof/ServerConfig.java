package dev.binekrasik.hnetprof;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-side settings, stored in {@code config/hnetprof-server.toml}. The file isn't synced to
 * clients, so players without the mod can join.
 */
public final class ServerConfig {
    public static final String FILE_NAME = HNetProf.MOD_ID + "-server.toml";
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue PROBE_INTERVAL_MS;
    public static final ModConfigSpec.IntValue LOSS_TIMEOUT_MS;
    public static final ModConfigSpec.IntValue WINDOW_SECONDS;
    public static final ModConfigSpec.IntValue WATCH_INTERVAL_SECONDS;
    public static final ModConfigSpec.IntValue CLIENT_SYNC_INTERVAL_MS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("probing");
        PROBE_INTERVAL_MS = builder
                .comment("How often each player is sent a latency probe, in milliseconds.")
                .defineInRange("probeIntervalMs", 500, 100, 5000);
        LOSS_TIMEOUT_MS = builder
                .comment("A probe that isn't answered within this many milliseconds counts as lost.")
                .defineInRange("lossTimeoutMs", 3000, 250, 30000);
        WINDOW_SECONDS = builder
                .comment("Length of the window that ping, jitter and loss are computed over, in seconds.")
                .defineInRange("windowSeconds", 30, 5, 600);
        builder.pop();

        builder.push("reporting");
        WATCH_INTERVAL_SECONDS = builder
                .comment("How often /netprof watch sends a report, in seconds.")
                .defineInRange("watchIntervalSeconds", 2, 1, 60);
        CLIENT_SYNC_INTERVAL_MS = builder
                .comment("How often players who have the mod installed receive their own statistics, in milliseconds.")
                .defineInRange("clientSyncIntervalMs", 1000, 250, 10000);
        builder.pop();

        SPEC = builder.build();
    }

    private ServerConfig() {
    }

    /** Probe settings derived from the current config values. */
    public static ProbeSettings probeSettings() {
        int intervalMs = PROBE_INTERVAL_MS.getAsInt();
        int timeoutMs = LOSS_TIMEOUT_MS.getAsInt();
        long windowMs = WINDOW_SECONDS.getAsInt() * 1000L;
        // The window has to outlast the loss timeout, or pending probes would be overwritten before
        // they could be counted as lost.
        long probes = Math.max(windowMs / intervalMs, timeoutMs / intervalMs + 2);
        int capacity = (int) Math.max(2, Math.min(4096, probes));
        return new ProbeSettings(intervalMs, timeoutMs, capacity);
    }

    public record ProbeSettings(int intervalMs, int timeoutMs, int capacity) {
    }
}
