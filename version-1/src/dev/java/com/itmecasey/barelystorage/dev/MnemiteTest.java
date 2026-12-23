package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelystorage.Cartridge;
import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.Inventories;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.Tier;
import com.itmecasey.barelystorage.block.EtcherBlock;
import com.itmecasey.barelystorage.block.EtcherBlockEntity;
import com.itmecasey.barelystorage.block.EtcherSlots;
import com.itmecasey.barelystorage.block.LivingMonolithBlock;
import com.itmecasey.barelystorage.block.MnemiteBlock;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.menu.EtcherMenu;
import com.itmecasey.barelystorage.recipe.Etching;
import com.itmecasey.barelystorage.version.Crafting;
import com.itmecasey.barelystorage.version.Trades;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;

/** The Mnemite part of {@link SelfTest}: Monoliths in the world, growing crystals, the Etcher, and drives that get bigger. */
final class MnemiteTest {
    private final ServerLevel level;
    private final BlockPos at;

    private MnemiteTest(ServerLevel level, BlockPos at) {
        this.level = level;
        this.at = at;
    }

    static void run(ServerLevel level, BlockPos at) {
        SelfTest.clear(at.offset(-3, -6, -3), at.offset(3, 6, 3));
        MnemiteTest test = new MnemiteTest(level, at);
        test.growing();
        test.world();
        SelfTest.clear(at.offset(-3, -6, -3), at.offset(3, 6, 3));
        test.etching();
        test.network();
        test.drives();
        SelfTest.clear(at.offset(-3, -6, -3), at.offset(3, 6, 3));
    }

    private static Item item(String name) {
        return ModContent.item(name);
    }

    private void growing() {
        level.setBlock(at, ModContent.block("living_monolith").defaultBlockState(), 3);
        BlockPos top = at.above();
        LivingMonolithBlock.grow(level, at, Direction.UP);
        boolean small = Block.getDrops(level.getBlockState(top), level, top, null, null, ItemStack.EMPTY).isEmpty() && level.getBlockState(top).getValue(MnemiteBlock.STAGE) == 0;
        for (int i = 0; i < 4; i++) {
            LivingMonolithBlock.grow(level, at, Direction.UP);
        }
        int crystals = Block.getDrops(level.getBlockState(top), level, top, null, null, ItemStack.EMPTY).stream().filter(s -> s.is(item("mnemite_crystal"))).mapToInt(ItemStack::getCount).sum();
        SelfTest.verdict("only_a_full_cluster_gives_crystals", small && level.getBlockState(top).getValue(MnemiteBlock.STAGE) == MnemiteBlock.GROWN && crystals >= 2, "crystals=" + crystals);
        level.setBlock(at.east(), Blocks.STONE.defaultBlockState(), 3);
        LivingMonolithBlock.grow(level, at, Direction.EAST);
        SelfTest.verdict("crystals_never_replace_a_block", level.getBlockState(at.east()).is(Blocks.STONE), "");
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        SelfTest.verdict("crystals_fall_with_their_monolith", level.getBlockState(top).isAir(), level.getBlockState(top).toString());
        level.setBlock(at.east(), Blocks.AIR.defaultBlockState(), 3);
    }

    /** Places the feature the way a new chunk does, on grass and on planks. */
    private void world() {
        var feature = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, ModContent.id("monolith"))).value();
        int[] found = new int[3];
        for (Block ground : new Block[] {Blocks.OAK_PLANKS, Blocks.GRASS_BLOCK}) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    level.setBlock(at.offset(x, -1, z), ground.defaultBlockState(), 2);
                }
            }
            boolean placed = feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), at);
            if (ground == Blocks.OAK_PLANKS) {
                SelfTest.verdict("no_monolith_on_a_roof", !placed, "");
                continue;
            }
            BlockPos.betweenClosed(at.offset(-3, -6, -3), at.offset(3, 6, 3)).forEach(pos -> {
                BlockState state = level.getBlockState(pos);
                found[0] += state.is(ModContent.block("monolith")) ? 1 : 0;
                found[1] += state.is(ModContent.block("living_monolith")) ? 1 : 0;
                found[2] += state.is(ModContent.block("mnemite")) && state.getValue(MnemiteBlock.STAGE) == MnemiteBlock.GROWN ? 1 : 0;
            });
            SelfTest.verdict("a_monolith_stands_half_buried_with_crystals", placed && found[0] >= 9 && found[1] >= 1 && found[2] >= 1, found[0] + " " + found[1] + " " + found[2]);
        }
        var biome = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value();
        boolean there = biome.getGenerationSettings().features().stream().flatMap(step -> step.stream()).anyMatch(one -> one.is(ModContent.id("monolith")));
        SelfTest.verdict("monoliths_come_with_new_chunks", there, "");
        boolean sold = java.util.Arrays.stream(VillagerTrades.WANDERING_TRADER_TRADES.get(Trades.COMMON))
                .map(listing -> listing.getOffer(new WanderingTrader(EntityType.WANDERING_TRADER, level), level.getRandom()))
                .anyMatch(offer -> offer != null && offer.getResult().is(item("mnemite_crystal")) && offer.getResult().getCount() == 2 && offer.getCostA().is(Items.EMERALD) && offer.getCostA().getCount() == 3);
        SelfTest.verdict("the_wandering_trader_sells_crystals", sold, "");
    }

    @SuppressWarnings("unchecked")
    private void work(EtcherBlockEntity etcher, int ticks) {
        BlockState first = etcher.getBlockState();
        BlockEntityTicker<EtcherBlockEntity> ticker = (BlockEntityTicker<EtcherBlockEntity>) ((EtcherBlock) first.getBlock()).getTicker(level, first, etcher.getType());
        for (int i = 0; i < ticks; i++) {
            ticker.tick(level, etcher.getBlockPos(), etcher.getBlockState(), etcher);
        }
    }

    private void etching() {
        level.setBlock(at, ModContent.block("etcher").defaultBlockState(), 3);
        EtcherBlockEntity etcher = (EtcherBlockEntity) level.getBlockEntity(at);
        ExternalInventory pipe = Inventories.at(level, at, Direction.UP);
        SelfTest.verdict("etcher_recipes_load", Etching.all(level).size() == 5, "recipes=" + Etching.all(level).size());
        // In any order, and nothing that no recipe uses together.
        pipe.insert(new ItemStack(Items.ENDER_PEARL, 2), false);
        pipe.insert(new ItemStack(item("blank_wafer"), 70), false);
        int stone = pipe.insert(new ItemStack(Items.STONE), false).getCount();
        int lapis = pipe.insert(new ItemStack(Items.LAPIS_LAZULI), false).getCount();
        pipe.insert(new ItemStack(Items.DIAMOND, 2), false);
        SelfTest.verdict("the_etcher_takes_only_what_goes_together", stone == 1 && lapis == 1 && etcher.slots.getItem(0).getCount() == 2 && etcher.slots.getItem(1).getCount() == 64
                && etcher.slots.getItem(2).getCount() == 2, etcher.slots.getItems().toString());
        work(etcher, 300);
        SelfTest.verdict("no_energy_no_etching", etcher.slots.getItem(EtcherSlots.OUT).isEmpty() && !etcher.getBlockState().getValue(EtcherBlock.ONLINE), "");
        etcher.battery.set(20000);
        work(etcher, 100);
        CompoundTag saved = etcher.saveWithoutMetadata(level.registryAccess());
        EtcherBlockEntity copy = new EtcherBlockEntity(at, etcher.getBlockState());
        copy.loadWithComponents(saved, level.registryAccess());
        SelfTest.verdict("an_etcher_goes_on_after_a_restart", copy.done() == 100 && copy.battery.amount() == 16000 && copy.slots.getItem(1).getCount() == 64, "done=" + copy.done() + " energy=" + copy.battery.amount());
        etcher.setGives(false);
        work(etcher, 100);
        SelfTest.verdict("the_etcher_makes_a_quantum_chip", etcher.slots.getItem(EtcherSlots.OUT).is(item("quantum_chip")) && etcher.battery.amount() == 12000
                && etcher.slots.getItem(1).getCount() == 63, "energy=" + etcher.battery.amount());
        etcher.upgrades.setItem(0, new ItemStack(item("upgrade_speed")));
        etcher.upgrades.setItem(1, new ItemStack(item("upgrade_efficiency")));
        work(etcher, 100);
        SelfTest.verdict("etcher_cards_save_time_and_energy", etcher.slots.getItem(EtcherSlots.OUT).getCount() == 2 && etcher.battery.amount() == 5200, "energy=" + etcher.battery.amount());
        int taken = pipe.extract(1, 1, true).getCount();
        SelfTest.verdict("pipes_take_only_results_from_an_etcher", taken == 0 && pipe.extract(EtcherSlots.OUT, 1, true).getCount() == 1, "");
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "selftest"), ClientInformation.createDefault());
        EtcherMenu menu = EtcherMenu.server(1, player.getInventory(), etcher);
        player.getInventory().setItem(9, new ItemStack(item("upgrade_speed"), 5));
        player.getInventory().setItem(10, new ItemStack(Items.STONE, 5));
        menu.quickMoveStack(player, EtcherMenu.UPGRADES + 4);
        menu.quickMoveStack(player, EtcherMenu.UPGRADES + 4);
        menu.quickMoveStack(player, EtcherMenu.UPGRADES + 5);
        menu.quickMoveStack(player, EtcherMenu.UPGRADES + EtcherSlots.OUT);
        SelfTest.verdict("etcher_shift_clicks", etcher.upgrades.getItem(2).getCount() == 1 && etcher.upgrades.getItem(3).getCount() == 1 && player.getInventory().getItem(10).getCount() == 5
                && etcher.slots.getItem(EtcherSlots.OUT).isEmpty(), etcher.upgrades.getItems().toString());
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
    }

    /** An Interface feeds an Etcher and gets the chips, with a pattern as a player would encode it. */
    private void network() {
        level.setBlock(at, ModContent.block("etcher").defaultBlockState(), 3);
        EtcherBlockEntity etcher = (EtcherBlockEntity) level.getBlockEntity(at);
        etcher.battery.set(40000);
        level.setBlock(at.above(), ModContent.block("interface_block").defaultBlockState(), 3);
        RackBlockEntity rack = SelfTest.rack(at.above(2));
        rack.setEnergy(rack.maxEnergy());
        rack.drives.setItem(0, new ItemStack(item("cartridge_iron")));
        SelfTest.tick(rack);
        etcher.slots.setItem(EtcherSlots.OUT, new ItemStack(item("logic_chip"), 7));
        work(etcher, 20);
        var feeder = ((com.itmecasey.barelystorage.block.InterfaceBlockEntity) level.getBlockEntity(at.above())).machine();
        for (int i = 0; i < 20; i++) {
            feeder.tick();
        }
        long chips = StorageNetwork.find(level, at.above(2)).pool().count(SelfTest.key(item("logic_chip")));
        SelfTest.verdict("an_interface_takes_the_chips_an_etcher_makes", chips == 7 && etcher.slots.getItem(EtcherSlots.OUT).isEmpty(), "chips=" + chips);
    }

    /** Two stacks side by side in a crafting table. */
    private static List<ItemStack> grid(ItemStack one, ItemStack other) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(0, one);
        grid.set(1, other);
        return grid;
    }

    private void drives() {
        ItemStack drive = new ItemStack(item("cartridge_iron"));
        Cartridge contents = CartridgeItem.read(drive, Tier.IRON);
        contents.insert(SelfTest.key(Items.DIAMOND), 77, false);
        CartridgeItem.write(drive, contents);
        List<ItemStack> grid = grid(drive, new ItemStack(item("storage_core_gold")));
        Crafting found = Crafting.find(level, grid);
        ItemStack bigger = found == null ? ItemStack.EMPTY : found.assemble(grid);
        List<ItemStack> left = found == null ? List.of() : found.left(grid).stream().filter(stack -> !stack.isEmpty()).toList();
        SelfTest.verdict("a_bigger_core_keeps_what_is_in_the_drive", bigger.is(item("cartridge_gold")) && CartridgeItem.read(bigger, Tier.GOLD).count(SelfTest.key(Items.DIAMOND)) == 77,
                bigger.toString());
        SelfTest.verdict("the_old_core_comes_back", left.size() == 1 && left.get(0).is(item("storage_core_iron")), left.toString());
        List<ItemStack> smaller = grid(bigger, new ItemStack(item("storage_core_iron")));
        SelfTest.verdict("no_drive_gets_smaller", Crafting.find(level, smaller) == null, "");
    }
}
