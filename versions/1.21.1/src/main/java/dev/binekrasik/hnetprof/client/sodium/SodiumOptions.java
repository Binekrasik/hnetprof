package dev.binekrasik.hnetprof.client.sodium;

import dev.binekrasik.hnetprof.HNetProf;
import dev.binekrasik.hnetprof.client.ClientConfig;
import dev.binekrasik.hnetprof.client.HudCorner;
import java.util.function.IntFunction;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Adds the widget settings to Sodium's video settings screen. Sodium finds this class through the
 * {@code sodium:config_api_user} property in neoforge.mods.toml.
 */
public final class SodiumOptions implements ConfigEntryPoint {
    private static final StorageEventHandler STORAGE = ClientConfig::save;

    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        builder.registerOwnModOptions()
                .addPage(builder.createOptionPage()
                        .setName(Component.translatable("hnetprof.options.page"))
                        .addOptionGroup(group(builder, "general",
                                bool(builder, "enabled", ClientConfig.ENABLED),
                                bool(builder, "hide_with_debug_screen", ClientConfig.HIDE_WITH_DEBUG_SCREEN)))
                        .addOptionGroup(group(builder, "layout",
                                builder.createEnumOption(id("corner"), HudCorner.class)
                                        .setName(name("corner"))
                                        .setTooltip(tooltip("corner"))
                                        .setElementNameProvider(corner -> Component.translatable(corner.translationKey()))
                                        .setDefaultValue(ClientConfig.CORNER.getDefault())
                                        .setBinding(ClientConfig.CORNER::set, ClientConfig.CORNER::get)
                                        .setStorageHandler(STORAGE),
                                integer(builder, "offset_x", ClientConfig.OFFSET_X, 0, ClientConfig.MAX_OFFSET, 1, SodiumOptions::pixels),
                                integer(builder, "offset_y", ClientConfig.OFFSET_Y, 0, ClientConfig.MAX_OFFSET, 1, SodiumOptions::pixels),
                                integer(builder, "scale", ClientConfig.SCALE_PERCENT, ClientConfig.MIN_SCALE, ClientConfig.MAX_SCALE, 10, SodiumOptions::percent),
                                integer(builder, "background_opacity", ClientConfig.BACKGROUND_OPACITY, 0, 100, 5, SodiumOptions::percent)))
                        .addOptionGroup(group(builder, "contents",
                                bool(builder, "show_ping", ClientConfig.SHOW_PING),
                                bool(builder, "show_range", ClientConfig.SHOW_RANGE),
                                bool(builder, "show_jitter", ClientConfig.SHOW_JITTER),
                                bool(builder, "show_loss", ClientConfig.SHOW_LOSS),
                                bool(builder, "show_retransmits", ClientConfig.SHOW_RETRANSMITS),
                                bool(builder, "color_values", ClientConfig.COLOR_VALUES),
                                bool(builder, "text_shadow", ClientConfig.TEXT_SHADOW))));
    }

    private static OptionGroupBuilder group(ConfigBuilder builder, String key, OptionBuilder... options) {
        OptionGroupBuilder group = builder.createOptionGroup()
                .setName(Component.translatable("hnetprof.options.group." + key));
        for (OptionBuilder option : options) {
            group.addOption(option);
        }
        return group;
    }

    private static OptionBuilder bool(ConfigBuilder builder, String key, ModConfigSpec.BooleanValue value) {
        return builder.createBooleanOption(id(key))
                .setName(name(key))
                .setTooltip(tooltip(key))
                .setDefaultValue(value.getDefault())
                .setBinding(value::set, value::get)
                .setStorageHandler(STORAGE);
    }

    private static OptionBuilder integer(ConfigBuilder builder, String key, ModConfigSpec.IntValue value,
                                         int min, int max, int step, IntFunction<Component> formatter) {
        return builder.createIntegerOption(id(key))
                .setName(name(key))
                .setTooltip(tooltip(key))
                .setRange(min, max, step)
                .setValueFormatter(formatter::apply)
                .setDefaultValue(value.getDefault())
                .setBinding(value::set, value::get)
                .setStorageHandler(STORAGE);
    }

    private static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath(HNetProf.MOD_ID, key);
    }

    private static Component name(String key) {
        return Component.translatable("hnetprof.options." + key);
    }

    private static Component tooltip(String key) {
        return Component.translatable("hnetprof.options." + key + ".tooltip");
    }

    private static Component pixels(int value) {
        return Component.translatable("hnetprof.options.value.pixels", value);
    }

    private static Component percent(int value) {
        return Component.translatable("hnetprof.options.value.percent", value);
    }
}
