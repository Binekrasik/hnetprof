package dev.binekrasik.hnetprof.stats;

/** Rates a statistic as good, fair, poor or bad, so the chat report and the HUD color it the same way. */
public enum Quality {
    GOOD(0x55FF55),
    FAIR(0xFFFF55),
    POOR(0xFFAA00),
    BAD(0xFF5555);

    private final int rgb;

    Quality(int rgb) {
        this.rgb = rgb;
    }

    public int rgb() {
        return rgb;
    }

    public static Quality ofPing(float ms) {
        return grade(ms, 80, 150, 300);
    }

    public static Quality ofJitter(float ms) {
        return grade(ms, 10, 30, 60);
    }

    public static Quality ofLoss(float percent) {
        if (percent <= 0f) {
            return GOOD;
        }
        return grade(percent, 0, 2, 5);
    }

    public static Quality ofRetransmits(int count) {
        if (count <= 0) {
            return GOOD;
        }
        return grade(count, 0, 10, 50);
    }

    private static Quality grade(float value, float good, float fair, float poor) {
        if (value <= good) {
            return GOOD;
        }
        if (value <= fair) {
            return FAIR;
        }
        if (value <= poor) {
            return POOR;
        }
        return BAD;
    }
}
