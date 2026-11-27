package dev.binekrasik.hnetprof.client;

import dev.binekrasik.hnetprof.stats.NetStats;
import dev.binekrasik.hnetprof.stats.Quality;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.GuiLayer;
import org.jspecify.annotations.Nullable;

/** Draws the player's own connection statistics in a corner of the screen. */
public final class StatsHud implements GuiLayer {
    private static final int PADDING = 3;
    private static final int COLUMN_GAP = 6;
    private static final int LINE_GAP = 1;
    private static final int LABEL_COLOR = 0xFFAAAAAA;
    private static final int VALUE_COLOR = 0xFFFFFFFF;
    private static final int NOTE_COLOR = 0xFF808080;

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientConfig.ENABLED.getAsBoolean()
                || minecraft.player == null
                || minecraft.gui.hud.isHidden()
                || (ClientConfig.HIDE_WITH_DEBUG_SCREEN.getAsBoolean() && minecraft.getDebugOverlay().showDebugScreen())) {
            return;
        }

        List<Row> rows = buildRows(minecraft);
        if (rows.isEmpty()) {
            return;
        }
        draw(graphics, minecraft.font, rows);
    }

    private static List<Row> buildRows(Minecraft minecraft) {
        List<Row> rows = new ArrayList<>();
        boolean color = ClientConfig.COLOR_VALUES.getAsBoolean();
        NetStats stats = ClientStats.current();

        if (stats == null) {
            Integer latency = vanillaLatency(minecraft);
            if (ClientConfig.SHOW_PING.getAsBoolean() && latency != null) {
                rows.add(new Row(Component.translatable("hnetprof.hud.ping"),
                        Component.literal(latency + " ms"), colorOf(color, Quality.ofPing(latency))));
                rows.add(Row.note(Component.translatable("hnetprof.hud.server_unsupported")));
            }
            return rows;
        }

        if (!stats.hasSamples() && stats.lost() == 0) {
            rows.add(Row.note(Component.translatable("hnetprof.hud.waiting")));
            return rows;
        }

        if (ClientConfig.SHOW_PING.getAsBoolean()) {
            rows.add(stats.hasSamples()
                    ? new Row(Component.translatable("hnetprof.hud.ping"), Component.literal(ms(stats.pingMs())),
                            colorOf(color, Quality.ofPing(stats.pingMs())))
                    : new Row(Component.translatable("hnetprof.hud.ping"), Component.translatable("hnetprof.hud.no_replies"),
                            colorOf(color, Quality.BAD)));
        }
        if (ClientConfig.SHOW_RANGE.getAsBoolean() && stats.hasSamples()) {
            rows.add(new Row(Component.translatable("hnetprof.hud.range"),
                    Component.literal(String.format(Locale.ROOT, "%.0f - %.0f ms", stats.minMs(), stats.maxMs())), VALUE_COLOR));
        }
        if (ClientConfig.SHOW_JITTER.getAsBoolean() && stats.hasSamples()) {
            rows.add(new Row(Component.translatable("hnetprof.hud.jitter"), Component.literal(ms(stats.jitterMs())),
                    colorOf(color, Quality.ofJitter(stats.jitterMs()))));
        }
        if (ClientConfig.SHOW_LOSS.getAsBoolean()) {
            rows.add(new Row(Component.translatable("hnetprof.hud.loss"),
                    Component.literal(String.format(Locale.ROOT, "%.1f%%", stats.lossPercent())),
                    colorOf(color, Quality.ofLoss(stats.lossPercent()))));
        }
        if (ClientConfig.SHOW_RETRANSMITS.getAsBoolean() && stats.hasTcpRetransmits()) {
            rows.add(new Row(Component.translatable("hnetprof.hud.retransmits"),
                    Component.literal(Integer.toString(stats.tcpRetransmits())),
                    colorOf(color, Quality.ofRetransmits(stats.tcpRetransmits()))));
        }
        return rows;
    }

    private static void draw(GuiGraphicsExtractor graphics, Font font, List<Row> rows) {
        boolean shadow = ClientConfig.TEXT_SHADOW.getAsBoolean();
        int labelWidth = 0;
        int valueWidth = 0;
        int noteWidth = 0;
        for (Row row : rows) {
            if (row.value == null) {
                noteWidth = Math.max(noteWidth, font.width(row.label));
            } else {
                labelWidth = Math.max(labelWidth, font.width(row.label));
                valueWidth = Math.max(valueWidth, font.width(row.value));
            }
        }
        int columnsWidth = valueWidth == 0 ? labelWidth : labelWidth + COLUMN_GAP + valueWidth;
        int width = Math.max(columnsWidth, noteWidth) + PADDING * 2;
        int height = rows.size() * (font.lineHeight + LINE_GAP) - LINE_GAP + PADDING * 2;

        float scale = ClientConfig.SCALE_PERCENT.getAsInt() / 100f;
        HudCorner corner = ClientConfig.CORNER.get();
        float scaledWidth = width * scale;
        float scaledHeight = height * scale;
        float x = corner.right()
                ? graphics.guiWidth() - scaledWidth - ClientConfig.OFFSET_X.getAsInt()
                : ClientConfig.OFFSET_X.getAsInt();
        float y = corner.bottom()
                ? graphics.guiHeight() - scaledHeight - ClientConfig.OFFSET_Y.getAsInt()
                : ClientConfig.OFFSET_Y.getAsInt();

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);

        int alpha = Math.round(ClientConfig.BACKGROUND_OPACITY.getAsInt() * 2.55f);
        if (alpha > 0) {
            graphics.fill(0, 0, width, height, alpha << 24);
        }

        int lineY = PADDING;
        for (Row row : rows) {
            if (row.value == null) {
                graphics.text(font, row.label, PADDING, lineY, NOTE_COLOR, shadow);
            } else {
                graphics.text(font, row.label, PADDING, lineY, LABEL_COLOR, shadow);
                int valueX = width - PADDING - font.width(row.value);
                graphics.text(font, row.value, valueX, lineY, row.color, shadow);
            }
            lineY += font.lineHeight + LINE_GAP;
        }

        graphics.pose().popMatrix();
    }

    /** The latency the server reports in the player list, used when the server doesn't run the mod. */
    private static @Nullable Integer vanillaLatency(Minecraft minecraft) {
        ClientPacketListener connection = minecraft.getConnection();
        if (connection == null || minecraft.player == null) {
            return null;
        }
        PlayerInfo info = connection.getPlayerInfo(minecraft.player.getUUID());
        return info == null ? null : info.getLatency();
    }

    private static int colorOf(boolean color, Quality quality) {
        return color ? 0xFF000000 | quality.rgb() : VALUE_COLOR;
    }

    private static String ms(float value) {
        return String.format(Locale.ROOT, "%.1f ms", value);
    }

    private record Row(Component label, @Nullable Component value, int color) {
        static Row note(Component text) {
            return new Row(text, null, NOTE_COLOR);
        }
    }
}
