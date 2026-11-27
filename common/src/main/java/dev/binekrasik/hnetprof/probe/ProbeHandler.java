package dev.binekrasik.hnetprof.probe;

import dev.binekrasik.hnetprof.ServerConfig.ProbeSettings;
import dev.binekrasik.hnetprof.stats.NetStats;
import dev.binekrasik.hnetprof.stats.ProbeWindow;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.epoll.EpollSocketChannel;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import org.jspecify.annotations.Nullable;

/**
 * Measures one player's connection by sending vanilla ping packets and timing the pong replies.
 *
 * <p>The handler sits in the connection's Netty pipeline just before Minecraft's packet handler,
 * so both timestamps are taken on the network thread, independent of the server's tick rate. Every
 * vanilla client answers {@link ClientboundPingPacket}, so players don't need the mod installed.
 * Probe ids carry {@link #ID_MAGIC} in their upper 16 bits so they can't be confused with pings
 * sent by other mods; replies to our probes are consumed here and never reach the game.
 */
public final class ProbeHandler extends ChannelDuplexHandler {
    public static final String NAME = "hnetprof_probe";
    static final int ID_MAGIC = 0x4E500000;
    private static final int ID_MAGIC_MASK = ~ProbeWindow.WIRE_MASK;

    private volatile ProbeWindow window;
    private ProbeSettings settings;
    private @Nullable ChannelHandlerContext ctx;
    private @Nullable ScheduledFuture<?> task;

    public ProbeHandler(ProbeSettings settings) {
        this.settings = settings;
        this.window = newWindow(settings);
    }

    public NetStats snapshot() {
        return window.snapshot(System.nanoTime());
    }

    /** Applies new settings. The window starts over, since old samples used different parameters. */
    public void reconfigure(ProbeSettings newSettings) {
        ChannelHandlerContext context = ctx;
        if (context == null) {
            return;
        }
        context.executor().execute(() -> {
            if (newSettings.equals(settings)) {
                return;
            }
            settings = newSettings;
            window = newWindow(newSettings);
            stop();
            start(context);
        });
    }

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        this.ctx = ctx;
        if (ctx.channel().isActive()) {
            start(ctx);
        }
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) {
        stop();
        this.ctx = null;
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        stop();
        super.channelInactive(ctx);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof ServerboundPongPacket pong && (pong.getId() & ID_MAGIC_MASK) == ID_MAGIC) {
            window.complete(pong.getId() & ProbeWindow.WIRE_MASK, System.nanoTime());
            return;
        }
        super.channelRead(ctx, msg);
    }

    private void start(ChannelHandlerContext ctx) {
        if (task == null) {
            long interval = settings.intervalMs();
            task = ctx.executor().scheduleAtFixedRate(() -> sendProbe(ctx), interval, interval, TimeUnit.MILLISECONDS);
        }
    }

    private void stop() {
        if (task != null) {
            task.cancel(false);
            task = null;
        }
    }

    private void sendProbe(ChannelHandlerContext ctx) {
        Channel channel = ctx.channel();
        if (!channel.isActive()) {
            stop();
            return;
        }
        ProbeWindow current = window;
        int seq = current.begin(System.nanoTime(), totalRetransmits(channel));
        // A failed write only fails this future; it doesn't fire exceptionCaught, which would
        // make Minecraft drop the connection.
        ctx.writeAndFlush(new ClientboundPingPacket(ID_MAGIC | (seq & ProbeWindow.WIRE_MASK))).addListener(future -> {
            if (!future.isSuccess()) {
                current.cancel(seq);
            }
        });
    }

    private static ProbeWindow newWindow(ProbeSettings settings) {
        return new ProbeWindow(settings.capacity(), TimeUnit.MILLISECONDS.toNanos(settings.timeoutMs()));
    }

    /** The kernel's cumulative TCP retransmission count for the socket, or -1 off Linux epoll. */
    private static long totalRetransmits(Channel channel) {
        if (channel instanceof EpollSocketChannel epoll) {
            try {
                return epoll.tcpInfo().totalRetrans();
            } catch (RuntimeException e) {
                return -1;
            }
        }
        return -1;
    }
}
