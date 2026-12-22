package com.itmecasey.barelystorage;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The mod's config files, {@code barelystorage-common.toml} (every number in {@link Settings}) and
 * {@code barelystorage-client.toml} (the screen choices), built through Barely Core from the one list of keys, defaults,
 * ranges and descriptions. The loaded values are pushed out whenever a file loads or reloads.
 */
public final class StorageConfig {
    private static final String PINS = "pins";
    /** Set by the client: takes the loaded values in the order of {@link ConfigMigration#CLIENT}. */
    public static Consumer<int[]> clientLoaded = values -> {
    };

    /** Set by the client: takes the pinned items. */
    public static Consumer<List<String>> pinsLoaded = pins -> {
    };

    private StorageConfig() {
    }

    static void register() {
        define(BarelyCoreConfigs.Side.LOCAL, ConfigMigration.COMMON_TOML, Settings.defs(), values -> values.forEach((key, value) -> Settings.set(key, value.get())));
        define(BarelyCoreConfigs.Side.CLIENT, ConfigMigration.CLIENT_TOML, ConfigMigration.CLIENT, values ->
                clientLoaded.accept(ConfigMigration.CLIENT.stream().mapToInt(d -> values.get(d.key()).get()).toArray()));
    }

    private static void define(BarelyCoreConfigs.Side side, String file, List<Settings.Def> defs, Consumer<Map<String, Supplier<Integer>>> loaded) {
        BarelyCoreConfigs.Builder builder = BarelyCoreConfigs.builder(BarelyStorage.MODID, side, file);
        Map<String, List<Settings.Def>> sections = new LinkedHashMap<>();
        for (Settings.Def d : defs) {
            sections.computeIfAbsent(d.key().substring(0, Math.max(0, d.key().lastIndexOf('.'))), k -> new ArrayList<>()).add(d);
        }
        Map<String, Supplier<Integer>> values = new LinkedHashMap<>();
        sections.forEach((section, list) -> {
            String[] path = section.isEmpty() ? new String[0] : section.split("\\.");
            for (String part : path) {
                builder.push(part);
            }
            for (Settings.Def d : list) {
                String name = d.key().substring(d.key().lastIndexOf('.') + 1);
                values.put(d.key(), builder.comment(d.comment()).define(name, d.fallback(), d.min(), d.max()));
            }
            for (String part : path) {
                builder.pop();
            }
        });
        Supplier<List<String>> pins = side == BarelyCoreConfigs.Side.CLIENT ? builder.comment("Items pinned in terminals.").define(PINS, List.of()) : null;
        builder.onChange(() -> {
            loaded.accept(values);
            if (pins != null) {
                pinsLoaded.accept(List.copyOf(pins.get()));
            }
        }).register();
    }

    public static void storePins(List<String> pins) {
        for (ConfigEntry entry : BarelyCoreConfigs.entries(BarelyStorage.MODID)) {
            if (entry.file().equals(ConfigMigration.CLIENT_TOML) && entry.name().equals(PINS) && entry.editable() && !entry.value().equals(pins)) {
                entry.set(pins);
            }
        }
    }

    /** Stores the client values, in the order of {@link ConfigMigration#CLIENT}. */
    public static void storeClient(int[] values) {
        List<String> keys = ConfigMigration.CLIENT.stream().map(Settings.Def::key).toList();
        for (ConfigEntry entry : BarelyCoreConfigs.entries(BarelyStorage.MODID)) {
            int i = entry.file().equals(ConfigMigration.CLIENT_TOML) ? keys.indexOf(entry.name()) : -1;
            if (i >= 0 && entry.editable() && !entry.value().equals(values[i])) {
                entry.set(values[i]);
            }
        }
    }
}
