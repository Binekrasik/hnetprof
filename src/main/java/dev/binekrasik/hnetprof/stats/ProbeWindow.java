package dev.binekrasik.hnetprof.stats;

/**
 * Fixed-size ring buffer of latency probes for one connection.
 *
 * <p>Each probe is started with {@link #begin}, which hands out a sequence number, and resolved by
 * {@link #complete} when the reply arrives. A probe that is still unanswered once the loss timeout
 * has passed counts as lost, and a reply that arrives after that is ignored. Probes still waiting
 * for a reply are left out of the statistics.
 *
 * <p>All methods are synchronized: probes are written from the connection's event loop while
 * snapshots are taken from the server thread.
 */
public final class ProbeWindow {
    /** Number of low bits of the sequence number carried on the wire. */
    public static final int WIRE_BITS = 16;
    public static final int WIRE_MASK = (1 << WIRE_BITS) - 1;

    private static final byte EMPTY = 0;
    private static final byte PENDING = 1;
    private static final byte RECEIVED = 2;
    private static final byte LOST = 3;

    private final int capacity;
    private final long timeoutNanos;
    private final int[] seqs;
    private final byte[] states;
    private final long[] sentAt;
    private final long[] rtts;
    private final long[] retransmits;
    private int nextSeq;

    public ProbeWindow(int capacity, long timeoutNanos) {
        if (capacity < 2 || capacity > WIRE_MASK) {
            throw new IllegalArgumentException("capacity must be between 2 and " + WIRE_MASK + ": " + capacity);
        }
        if (timeoutNanos <= 0) {
            throw new IllegalArgumentException("timeout must be positive: " + timeoutNanos);
        }
        this.capacity = capacity;
        this.timeoutNanos = timeoutNanos;
        this.seqs = new int[capacity];
        this.states = new byte[capacity];
        this.sentAt = new long[capacity];
        this.rtts = new long[capacity];
        this.retransmits = new long[capacity];
    }

    public int capacity() {
        return capacity;
    }

    /**
     * Records a probe sent at {@code now} and returns its sequence number.
     *
     * @param tcpRetransmits the kernel's cumulative retransmission counter for the socket at send
     *                       time, or {@code -1} when unavailable
     */
    public synchronized int begin(long now, long tcpRetransmits) {
        expire(now);
        int seq = nextSeq++;
        int i = index(seq);
        seqs[i] = seq;
        states[i] = PENDING;
        sentAt[i] = now;
        rtts[i] = 0;
        retransmits[i] = tcpRetransmits;
        return seq;
    }

    /** Forgets a probe that never left the server, so it isn't counted as lost. */
    public synchronized void cancel(int seq) {
        int i = index(seq);
        if (seqs[i] == seq && states[i] == PENDING) {
            states[i] = EMPTY;
        }
    }

    /**
     * Resolves the probe whose sequence number ends in {@code wireSeq}.
     *
     * @return {@code true} if the reply matched a pending probe and arrived in time
     */
    public synchronized boolean complete(int wireSeq, long now) {
        if (nextSeq == 0) {
            return false;
        }
        int newest = nextSeq - 1;
        int seq = newest - ((newest - wireSeq) & WIRE_MASK);
        if (seq < 0 || newest - seq >= capacity) {
            return false;
        }
        int i = index(seq);
        if (seqs[i] != seq || states[i] != PENDING) {
            return false;
        }
        long rtt = now - sentAt[i];
        if (rtt > timeoutNanos) {
            states[i] = LOST;
            return false;
        }
        states[i] = RECEIVED;
        rtts[i] = Math.max(0, rtt);
        return true;
    }

    /** Computes statistics over every resolved probe in the window. */
    public synchronized NetStats snapshot(long now) {
        expire(now);
        int received = 0;
        int lost = 0;
        long sum = 0;
        long min = Long.MAX_VALUE;
        long max = 0;
        long last = 0;
        long previous = -1;
        long deltaSum = 0;
        int deltas = 0;
        long firstRetransmits = -1;
        long lastRetransmits = -1;

        int oldest = Math.max(0, nextSeq - capacity);
        for (int seq = oldest; seq < nextSeq; seq++) {
            int i = index(seq);
            if (seqs[i] != seq) {
                continue;
            }
            if (retransmits[i] >= 0 && states[i] != EMPTY) {
                if (firstRetransmits < 0) {
                    firstRetransmits = retransmits[i];
                }
                lastRetransmits = retransmits[i];
            }
            switch (states[i]) {
                case RECEIVED -> {
                    long rtt = rtts[i];
                    received++;
                    sum += rtt;
                    min = Math.min(min, rtt);
                    max = Math.max(max, rtt);
                    last = rtt;
                    if (previous >= 0) {
                        deltaSum += Math.abs(rtt - previous);
                        deltas++;
                    }
                    previous = rtt;
                }
                case LOST -> lost++;
                default -> {
                }
            }
        }

        int tcpRetransmits = firstRetransmits < 0
                ? -1
                : (int) Math.min(Integer.MAX_VALUE, Math.max(0, lastRetransmits - firstRetransmits));
        if (received == 0) {
            return new NetStats(0, lost, 0, 0, 0, 0, 0, tcpRetransmits);
        }
        return new NetStats(
                received,
                lost,
                toMillis((double) sum / received),
                toMillis(min),
                toMillis(max),
                toMillis(last),
                deltas == 0 ? 0f : toMillis((double) deltaSum / deltas),
                tcpRetransmits
        );
    }

    private void expire(long now) {
        int oldest = Math.max(0, nextSeq - capacity);
        for (int seq = oldest; seq < nextSeq; seq++) {
            int i = index(seq);
            if (seqs[i] == seq && states[i] == PENDING && now - sentAt[i] > timeoutNanos) {
                states[i] = LOST;
            }
        }
    }

    private int index(int seq) {
        return Math.floorMod(seq, capacity);
    }

    private static float toMillis(double nanos) {
        return (float) (nanos / 1_000_000.0);
    }
}
