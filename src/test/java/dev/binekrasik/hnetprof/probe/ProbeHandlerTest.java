package dev.binekrasik.hnetprof.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.binekrasik.hnetprof.ServerConfig.ProbeSettings;
import dev.binekrasik.hnetprof.stats.NetStats;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import org.junit.jupiter.api.Test;

class ProbeHandlerTest {
    private static final ProbeSettings SETTINGS = new ProbeSettings(500, 3000, 60);

    @Test
    void sendsProbesAndConsumesMatchingPongs() {
        ProbeHandler handler = new ProbeHandler(SETTINGS);
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.freezeTime();
        channel.pipeline().addLast(ProbeHandler.NAME, handler);

        channel.advanceTimeBy(500, TimeUnit.MILLISECONDS);
        channel.runScheduledPendingTasks();

        ClientboundPingPacket ping = assertInstanceOf(ClientboundPingPacket.class, channel.readOutbound());
        assertEquals(ProbeHandler.ID_MAGIC, ping.getId() & 0xFFFF0000);

        assertFalse(channel.writeInbound(new ServerboundPongPacket(ping.getId())));
        assertNull(channel.readInbound());

        NetStats stats = handler.snapshot();
        assertEquals(1, stats.received());
        assertEquals(0, stats.lost());
        channel.finishAndReleaseAll();
    }

    @Test
    void passesForeignPongsThrough() {
        EmbeddedChannel channel = new EmbeddedChannel(new ProbeHandler(SETTINGS));
        ServerboundPongPacket foreign = new ServerboundPongPacket(42);
        channel.writeInbound(foreign);
        assertSame(foreign, channel.readInbound());
        channel.finishAndReleaseAll();
    }
}
