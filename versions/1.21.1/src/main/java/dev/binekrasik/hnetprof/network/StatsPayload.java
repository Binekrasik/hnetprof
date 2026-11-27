package dev.binekrasik.hnetprof.network;

import dev.binekrasik.hnetprof.HNetProf;
import dev.binekrasik.hnetprof.stats.NetStats;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sends a player their own connection statistics. Only sent to clients that have the mod. */
public record StatsPayload(NetStats stats) implements CustomPacketPayload {
    public static final Type<StatsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(HNetProf.MOD_ID, "stats"));
    public static final StreamCodec<ByteBuf, StatsPayload> STREAM_CODEC = StatsCodec.STATS.map(StatsPayload::new, StatsPayload::stats);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
