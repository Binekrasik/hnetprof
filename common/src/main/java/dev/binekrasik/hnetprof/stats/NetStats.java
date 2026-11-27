package dev.binekrasik.hnetprof.stats;

/**
 * Connection statistics for one player over the sampling window.
 *
 * @param received       probes answered within the loss timeout
 * @param lost           probes not answered within the loss timeout
 * @param pingMs         mean round-trip time of the answered probes
 * @param minMs          lowest round-trip time in the window
 * @param maxMs          highest round-trip time in the window
 * @param lastMs         round-trip time of the most recent answered probe
 * @param jitterMs       mean absolute difference between consecutive round-trip times
 * @param tcpRetransmits TCP segments the server's kernel retransmitted during the window,
 *                       or {@code -1} when the transport doesn't expose it
 */
public record NetStats(
        int received,
        int lost,
        float pingMs,
        float minMs,
        float maxMs,
        float lastMs,
        float jitterMs,
        int tcpRetransmits
) {
    public static final NetStats EMPTY = new NetStats(0, 0, 0, 0, 0, 0, 0, -1);

    public int resolved() {
        return received + lost;
    }

    /** Share of resolved probes that were lost, from 0 to 100. */
    public float lossPercent() {
        int total = resolved();
        return total == 0 ? 0f : lost * 100f / total;
    }

    public boolean hasSamples() {
        return received > 0;
    }

    public boolean hasTcpRetransmits() {
        return tcpRetransmits >= 0;
    }
}
