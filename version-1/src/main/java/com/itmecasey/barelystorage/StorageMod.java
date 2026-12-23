package com.itmecasey.barelystorage;

import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.flora.BarelyCoreFlora;
import com.itmecasey.barelycore.api.flora.BiomeSpawn;
import com.itmecasey.barelycore.api.pipe.NetworkPipe;
import com.itmecasey.barelycore.api.pipe.PipeNetworks;
import com.itmecasey.barelycore.api.pipe.SideParts;
import com.itmecasey.barelycore.api.storage.BarelyCoreEnergyCapabilities;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.recipe.Etching;
import com.itmecasey.barelystorage.script.ScriptBridge;
import com.itmecasey.barelystorage.version.Trades;
import net.minecraft.world.item.ItemStack;

/** Everything the mod sets up on both sides, through Barely Core. The loaders' entry points only call {@link #init}. */
public final class StorageMod {
    private StorageMod() {
    }

    /** Called while the mod is being constructed. */
    public static void init() {
        // Moves the values of the old .properties files before the loader reads the new ones.
        BarelyStorage.init(() -> BarelyCoreMods.gameDir().resolve("config"));
        StorageConfig.register();
        ModContent.init();
        TerminalPackets.register();
        BarelyCoreStorages.exposeEnergyStorage(ModContent.RACK, (rack, side) -> new RackEnergy(rack));
        SideParts.exposeItems(ModContent.STORAGE_PIPE);
        BarelyCoreStorages.exposeItems(ModContent.INTERFACE_BLOCK, (block, side) -> block.machine().stock);
        BarelyCoreStorages.exposeItems(ModContent.ETCHER, (etcher, side) -> etcher.slots);
        BarelyCoreStorages.exposeEnergy(ModContent.ETCHER, (etcher, side) -> etcher.battery);
        Etching.init();
        Trades.add();
        // NeoForge and Forge read their biome modifier files; this is for Fabric.
        BarelyCoreFlora.registerOreSpawn(ModContent.id("monolith"), BiomeSpawn.inBiomes("#minecraft:is_overworld"));
        Inventories.loaderFinder = (level, pos, face) -> {
            BarelyCoreItemStorage items = BarelyCoreTransfers.items(level, pos, face);
            return items == null ? null : new StorageView(items);
        };
        PipeNetworks.provide(NetworkPipe.STORAGE, new NetworkAccess());
        StorageNetwork.init();
        ScriptBridge.install();
        Dev.call("com.itmecasey.barelystorage.dev.DevHooks", "install");
    }

    /** What cable mods see: a Server Rack takes energy in and never gives it out. */
    private record RackEnergy(RackBlockEntity rack) implements BarelyCoreEnergyStorage, BarelyCoreEnergyCapabilities {
        @Override
        public int amount() {
            return rack.energy();
        }

        @Override
        public int capacity() {
            return rack.maxEnergy();
        }

        @Override
        public int insert(int amount, boolean simulate) {
            return rack.receive(amount, simulate);
        }

        @Override
        public int extract(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public boolean canExtract() {
            return false;
        }
    }

    /** Another block's items seen as an {@link ExternalInventory}. */
    private record StorageView(BarelyCoreItemStorage items) implements ExternalInventory {
        @Override
        public int slots() {
            return items.size();
        }

        @Override
        public ItemStack get(int slot) {
            return items.getStack(slot);
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate) {
            return items.insert(stack, simulate);
        }

        @Override
        public ItemStack extract(int slot, int amount, boolean simulate) {
            return items.extract(slot, amount, simulate);
        }
    }
}
