package dev.binekrasik.hnetprof.client;

public enum HudCorner {
    TOP_LEFT(false, false),
    TOP_RIGHT(true, false),
    BOTTOM_LEFT(false, true),
    BOTTOM_RIGHT(true, true);

    private final boolean right;
    private final boolean bottom;

    HudCorner(boolean right, boolean bottom) {
        this.right = right;
        this.bottom = bottom;
    }

    public boolean right() {
        return right;
    }

    public boolean bottom() {
        return bottom;
    }

    public String translationKey() {
        return "hnetprof.options.corner." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
