package dev.binekrasik.hnetprof.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Settings for the statistics widget, stored in {@code config/hnetprof-client.toml} and edited from
 * Sodium's video settings screen.
 */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue HIDE_WITH_DEBUG_SCREEN;

    public static final ModConfigSpec.EnumValue<HudCorner> CORNER;
    public static final ModConfigSpec.IntValue OFFSET_X;
    public static final ModConfigSpec.IntValue OFFSET_Y;
    public static final ModConfigSpec.IntValue SCALE_PERCENT;
    public static final ModConfigSpec.IntValue BACKGROUND_OPACITY;

    public static final ModConfigSpec.BooleanValue SHOW_PING;
    public static final ModConfigSpec.BooleanValue SHOW_RANGE;
    public static final ModConfigSpec.BooleanValue SHOW_JITTER;
    public static final ModConfigSpec.BooleanValue SHOW_LOSS;
    public static final ModConfigSpec.BooleanValue SHOW_RETRANSMITS;
    public static final ModConfigSpec.BooleanValue COLOR_VALUES;
    public static final ModConfigSpec.BooleanValue TEXT_SHADOW;

    public static final int MAX_OFFSET = 400;
    public static final int MIN_SCALE = 50;
    public static final int MAX_SCALE = 200;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("general");
        ENABLED = builder.comment("Show the connection statistics widget.")
                .define("enabled", true);
        HIDE_WITH_DEBUG_SCREEN = builder.comment("Hide the widget while the F3 debug screen is open.")
                .define("hideWithDebugScreen", true);
        builder.pop();

        builder.push("layout");
        CORNER = builder.comment("Screen corner the widget is anchored to.")
                .defineEnum("corner", HudCorner.TOP_LEFT);
        OFFSET_X = builder.comment("Horizontal distance from the corner, in GUI pixels.")
                .defineInRange("offsetX", 4, 0, MAX_OFFSET);
        OFFSET_Y = builder.comment("Vertical distance from the corner, in GUI pixels.")
                .defineInRange("offsetY", 4, 0, MAX_OFFSET);
        SCALE_PERCENT = builder.comment("Widget size, in percent of the GUI scale.")
                .defineInRange("scalePercent", 100, MIN_SCALE, MAX_SCALE);
        BACKGROUND_OPACITY = builder.comment("Opacity of the widget background, in percent.")
                .defineInRange("backgroundOpacity", 50, 0, 100);
        builder.pop();

        builder.push("contents");
        SHOW_PING = builder.comment("Show the average ping.")
                .define("showPing", true);
        SHOW_RANGE = builder.comment("Show the lowest and highest ping in the window.")
                .define("showRange", false);
        SHOW_JITTER = builder.comment("Show the jitter.")
                .define("showJitter", true);
        SHOW_LOSS = builder.comment("Show the packet loss.")
                .define("showLoss", true);
        SHOW_RETRANSMITS = builder.comment("Show TCP retransmissions, when the server can measure them.")
                .define("showRetransmits", false);
        COLOR_VALUES = builder.comment("Color values by connection quality.")
                .define("colorValues", true);
        TEXT_SHADOW = builder.comment("Draw text with a shadow.")
                .define("textShadow", true);
        builder.pop();

        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    public static void save() {
        SPEC.save();
    }
}
