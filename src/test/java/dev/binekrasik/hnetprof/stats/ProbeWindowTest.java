package dev.binekrasik.hnetprof.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ProbeWindowTest {
    private static final long MS = 1_000_000L;
    private static final long TIMEOUT = 1000 * MS;

    @Test
    void computesPingAndJitter() {
        ProbeWindow window = new ProbeWindow(10, TIMEOUT);
        long[] rtts = {40, 50, 30, 60};
        long t = 0;
        for (long rtt : rtts) {
            int seq = window.begin(t, -1);
            assertTrue(window.complete(seq & ProbeWindow.WIRE_MASK, t + rtt * MS));
            t += 500 * MS;
        }

        NetStats stats = window.snapshot(t);
        assertEquals(4, stats.received());
        assertEquals(0, stats.lost());
        assertEquals(45f, stats.pingMs(), 1e-3);
        assertEquals(30f, stats.minMs(), 1e-3);
        assertEquals(60f, stats.maxMs(), 1e-3);
        assertEquals(60f, stats.lastMs(), 1e-3);
        // |50-40| + |30-50| + |60-30| = 60 over 3 pairs
        assertEquals(20f, stats.jitterMs(), 1e-3);
        assertEquals(0f, stats.lossPercent());
        assertFalse(stats.hasTcpRetransmits());
    }

    @Test
    void unansweredProbesCountAsLostOnlyAfterTimeout() {
        ProbeWindow window = new ProbeWindow(10, TIMEOUT);
        window.begin(0, -1);

        NetStats pending = window.snapshot(500 * MS);
        assertEquals(0, pending.resolved());

        NetStats expired = window.snapshot(1001 * MS);
        assertEquals(1, expired.lost());
        assertEquals(100f, expired.lossPercent());
    }

    @Test
    void lateRepliesAreLost() {
        ProbeWindow window = new ProbeWindow(10, TIMEOUT);
        int seq = window.begin(0, -1);
        assertFalse(window.complete(seq, 1500 * MS));

        NetStats stats = window.snapshot(1500 * MS);
        assertEquals(0, stats.received());
        assertEquals(1, stats.lost());
    }

    @Test
    void duplicateAndUnknownRepliesAreIgnored() {
        ProbeWindow window = new ProbeWindow(10, TIMEOUT);
        int seq = window.begin(0, -1);
        assertTrue(window.complete(seq, 10 * MS));
        assertFalse(window.complete(seq, 20 * MS));
        assertFalse(window.complete(1234, 20 * MS));
        assertEquals(1, window.snapshot(20 * MS).received());
    }

    @Test
    void cancelledProbesAreNotCounted() {
        ProbeWindow window = new ProbeWindow(10, TIMEOUT);
        int seq = window.begin(0, -1);
        window.cancel(seq);
        assertEquals(0, window.snapshot(5000 * MS).resolved());
    }

    @Test
    void oldProbesFallOutOfTheWindow() {
        ProbeWindow window = new ProbeWindow(4, TIMEOUT);
        long t = 0;
        // Two lost probes, then four answered ones push them out.
        window.begin(t, -1);
        window.begin(t, -1);
        t += 2000 * MS;
        for (int i = 0; i < 4; i++) {
            int seq = window.begin(t, -1);
            window.complete(seq & ProbeWindow.WIRE_MASK, t + 10 * MS);
            t += 100 * MS;
        }
        NetStats stats = window.snapshot(t);
        assertEquals(4, stats.received());
        assertEquals(0, stats.lost());
    }

    @Test
    void matchesRepliesAcrossWireSequenceWraparound() {
        ProbeWindow window = new ProbeWindow(8, TIMEOUT);
        long t = 0;
        for (int i = 0; i < ProbeWindow.WIRE_MASK + 5; i++) {
            int seq = window.begin(t, -1);
            assertTrue(window.complete(seq & ProbeWindow.WIRE_MASK, t + 5 * MS), "probe " + i);
            t += 10 * MS;
        }
        assertEquals(8, window.snapshot(t).received());
    }

    @Test
    void reportsRetransmitsAcrossTheWindow() {
        ProbeWindow window = new ProbeWindow(10, TIMEOUT);
        long[] counters = {100, 100, 103, 107};
        long t = 0;
        for (long counter : counters) {
            int seq = window.begin(t, counter);
            window.complete(seq, t + MS);
            t += 100 * MS;
        }
        NetStats stats = window.snapshot(t);
        assertTrue(stats.hasTcpRetransmits());
        assertEquals(7, stats.tcpRetransmits());
    }
}
