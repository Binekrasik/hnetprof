package dev.binekrasik.hnetprof;

import dev.binekrasik.hnetprof.client.ClientStats;
import dev.binekrasik.hnetprof.command.NetProfCommand;
import dev.binekrasik.hnetprof.command.WatchManager;
import dev.binekrasik.hnetprof.network.StatsPayload;
import dev.binekrasik.hnetprof.network.StatsSync;
import dev.binekrasik.hnetprof.probe.ProbeManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(HNetProf.MOD_ID)
public final class HNetProf {
    public static final String MOD_ID = "hnetprof";
    /** Bump when the payload format changes. */
    private static final String PROTOCOL_VERSION = "1";

    public HNetProf(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, ServerConfig.SPEC, ServerConfig.FILE_NAME);

        modBus.addListener(HNetProf::registerPayloads);
        modBus.addListener(HNetProf::onConfigReload);

        NeoForge.EVENT_BUS.addListener(HNetProf::registerCommands);
        NeoForge.EVENT_BUS.addListener(HNetProf::onLogin);
        NeoForge.EVENT_BUS.addListener(HNetProf::onLogout);
        NeoForge.EVENT_BUS.addListener(HNetProf::onServerTick);
        NeoForge.EVENT_BUS.addListener(HNetProf::onServerStopped);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // Optional, so clients without the mod can still join. The handler only runs on clients.
        event.registrar(PROTOCOL_VERSION)
                .optional()
                .playToClient(StatsPayload.TYPE, StatsPayload.STREAM_CODEC, ClientStats::handle);
    }

    private static void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == ServerConfig.SPEC) {
            ProbeManager.reconfigureAll();
        }
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        NetProfCommand.register(event.getDispatcher());
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ProbeManager.attach(player);
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ProbeManager.detach(player);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        StatsSync.tick(event.getServer());
        WatchManager.tick(event.getServer());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        WatchManager.clear();
        ProbeManager.clear();
    }
}
