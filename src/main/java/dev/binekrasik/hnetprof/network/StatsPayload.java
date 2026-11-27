package dev.binekrasik.hnetprof.network;

import dev.binekrasik.hnetprof.HNetProf;
import dev.binekrasik.hnetprof.stats.NetStats;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Sends a player their own connection statistics. Only sent to clients that have the mod. */
public record StatsPayload(NetStats stats) implements CustomPacketPayload {
    public static final Type<StatsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(HNetProf.MOD_ID, "stats"));

    private static final StreamCodec<ByteBuf, NetStats> STATS_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NetStats::received,
            ByteBufCodecs.VAR_INT, NetStats::lost,
            ByteBufCodecs.FLOAT, NetStats::pingMs,
            ByteBufCodecs.FLOAT, NetStats::minMs,
            ByteBufCodecs.FLOAT, NetStats::maxMs,
            ByteBufCodecs.FLOAT, NetStats::lastMs,
            ByteBufCodecs.FLOAT, NetStats::jitterMs,
            ByteBufCodecs.VAR_INT, NetStats::tcpRetransmits,
            NetStats::new
    );

    public static final StreamCodec<ByteBuf, StatsPayload> STREAM_CODEC = STATS_CODEC.map(StatsPayload::new, StatsPayload::stats);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
