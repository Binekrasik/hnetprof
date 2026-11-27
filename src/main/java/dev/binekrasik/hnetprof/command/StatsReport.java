package dev.binekrasik.hnetprof.command;

import dev.binekrasik.hnetprof.stats.NetStats;
import dev.binekrasik.hnetprof.stats.Quality;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Builds the chat lines sent by {@code /netprof}.
 *
 * <p>Messages are literal English text rather than translation keys, because the server sends them
 * to clients that may not have the mod's language files.
 */
public final class StatsReport {
    private StatsReport() {
    }

    public static MutableComponent prefix() {
        return Component.literal("[NetProf] ").withStyle(ChatFormatting.DARK_AQUA);
    }

    public static Component message(String text) {
        return prefix().append(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }

    public static Component report(String playerName, NetStats stats) {
        MutableComponent line = prefix().append(Component.literal(playerName).withStyle(ChatFormatting.WHITE));
        if (!stats.hasSamples() && stats.lost() == 0) {
            return line.append(label(" waiting for samples..."));
        }

        if (stats.hasSamples()) {
            line.append(label(" | ping "))
                    .append(value(ms(stats.pingMs()), Quality.ofPing(stats.pingMs())))
                    .append(label(" (" + ms(stats.minMs()) + " - " + ms(stats.maxMs()) + ")"))
                    .append(label(" | jitter "))
                    .append(value(ms(stats.jitterMs()), Quality.ofJitter(stats.jitterMs())));
        } else {
            line.append(label(" | ping ")).append(value("no replies", Quality.BAD));
        }

        line.append(label(" | loss "))
                .append(value(String.format(Locale.ROOT, "%.1f%%", stats.lossPercent()), Quality.ofLoss(stats.lossPercent())))
                .append(label(" (" + stats.lost() + "/" + stats.resolved() + ")"));

        if (stats.hasTcpRetransmits()) {
            line.append(label(" | TCP retransmits "))
                    .append(value(Integer.toString(stats.tcpRetransmits()), Quality.ofRetransmits(stats.tcpRetransmits())));
        }
        return line;
    }

    private static String ms(float value) {
        return String.format(Locale.ROOT, "%.1f ms", value);
    }

    private static Component label(String text) {
        return Component.literal(text).withStyle(ChatFormatting.GRAY);
    }

    private static Component value(String text, Quality quality) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(quality.rgb()));
    }
}
