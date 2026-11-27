package dev.binekrasik.hnetprof.network;

import dev.binekrasik.hnetprof.stats.NetStats;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Wire format of {@link NetStats} in the statistics payload. */
public final class StatsCodec {
    public static final StreamCodec<ByteBuf, NetStats> STATS = StreamCodec.of(StatsCodec::write, StatsCodec::read);

    private StatsCodec() {
    }

    private static void write(ByteBuf buf, NetStats stats) {
        ByteBufCodecs.VAR_INT.encode(buf, stats.received());
        ByteBufCodecs.VAR_INT.encode(buf, stats.lost());
        buf.writeFloat(stats.pingMs());
        buf.writeFloat(stats.minMs());
        buf.writeFloat(stats.maxMs());
        buf.writeFloat(stats.lastMs());
        buf.writeFloat(stats.jitterMs());
        ByteBufCodecs.VAR_INT.encode(buf, stats.tcpRetransmits());
    }

    private static NetStats read(ByteBuf buf) {
        int received = ByteBufCodecs.VAR_INT.decode(buf);
        int lost = ByteBufCodecs.VAR_INT.decode(buf);
        float ping = buf.readFloat();
        float min = buf.readFloat();
        float max = buf.readFloat();
        float last = buf.readFloat();
        float jitter = buf.readFloat();
        int retransmits = ByteBufCodecs.VAR_INT.decode(buf);
        return new NetStats(received, lost, ping, min, max, last, jitter, retransmits);
    }
}
