package dev.binekrasik.hnetprof.client;

import dev.binekrasik.hnetprof.HNetProf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client entry point. The options page is registered with Sodium through the mod properties in neoforge.mods.toml. */
@Mod(value = HNetProf.MOD_ID, dist = Dist.CLIENT)
public final class HNetProfClient {
    public static final ResourceLocation HUD_LAYER = ResourceLocation.fromNamespaceAndPath(HNetProf.MOD_ID, "stats");

    public HNetProfClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);

        modBus.addListener(HNetProfClient::registerGuiLayers);
        NeoForge.EVENT_BUS.addListener(HNetProfClient::onLoggingOut);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(HUD_LAYER, new StatsHud());
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientStats.reset();
    }
}
