package com.itmecasey.barelystorage;

import com.itmecasey.barelystorage.block.AssemblerBlock;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.CraftingCoreBlock;
import com.itmecasey.barelystorage.block.CraftingCoreBlockEntity;
import com.itmecasey.barelystorage.block.DriveDockBlock;
import com.itmecasey.barelystorage.block.DriveDockBlockEntity;
import com.itmecasey.barelystorage.block.EtcherBlock;
import com.itmecasey.barelystorage.block.EtcherBlockEntity;
import com.itmecasey.barelystorage.block.InterfaceBlock;
import com.itmecasey.barelystorage.block.InterfaceBlockEntity;
import com.itmecasey.barelystorage.block.LivingMonolithBlock;
import com.itmecasey.barelystorage.block.MnemiteBlock;
import com.itmecasey.barelystorage.block.NodeBlock;
import com.itmecasey.barelystorage.block.NodeBlockEntity;
import com.itmecasey.barelystorage.block.RackBlock;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.block.TerminalBlock;
import com.itmecasey.barelystorage.item.BladeItem;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.item.CoreItem;
import com.itmecasey.barelystorage.item.InfinityDriveItem;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.item.TerminalItem;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.machine.MachineKind;
import com.itmecasey.barelystorage.menu.CraftingCoreMenu;
import com.itmecasey.barelystorage.menu.DriveDockMenu;
import com.itmecasey.barelystorage.menu.EtcherMenu;
import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.menu.RackMenu;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.menu.TerminalTab;
import com.itmecasey.barelystorage.pipe.MachinePart;
import com.itmecasey.barelystorage.pipe.StoragePipeBlock;
import com.itmecasey.barelystorage.pipe.StoragePipeBlockEntity;
import com.itmecasey.barelystorage.pipe.TerminalPart;
import com.itmecasey.barelystorage.recipe.DriveUpgradeRecipe;
import com.itmecasey.barelystorage.recipe.EtchingRecipe;
import com.itmecasey.barelystorage.world.MonolithFeature;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.pipe.NetworkPipe;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartItem;
import com.itmecasey.barelycore.api.pipe.SidePartType;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Every block, item, block entity type and menu type the mod adds, registered through Barely Core. */
public final class ModContent {
    public static final String MODID = BarelyStorage.MODID;

    /** The Storage Pipe, under the id its cable had. */
    public static final String PIPE = "rack_bus_cable";
    /** The terminal. The other terminals of older versions are this one with a module in it. */
    public static final String TERMINAL = "storage_terminal";

    private static final Map<String, Supplier<Block>> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Supplier<Item>> ITEMS = new LinkedHashMap<>();
    private static final Map<String, SidePartType> PARTS = new LinkedHashMap<>();

    static {
        block("server_rack", id -> new RackBlock(props(id).mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().lightLevel(s -> s.getValue(RackBlock.ONLINE) ? 6 : 0).noOcclusion()));
        block(PIPE, id -> new StoragePipeBlock(props(id).mapColor(MapColor.COLOR_GRAY).strength(1.5F, 4.0F).sound(SoundType.METAL).noOcclusion()));
        for (MachineKind kind : MachineKind.values()) {
            node(kind);
        }
        for (TerminalTab tab : TerminalTab.values()) {
            terminal(tab);
        }
        for (TerminalTab tab : TerminalTab.values()) {
            if (tab != TerminalTab.ITEMS) {
                item(tab.module(), Item::new);
            }
        }
        block("assembler", id -> new AssemblerBlock(props(id).mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        block("interface_block", id -> new InterfaceBlock(props(id).mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        block("crafting_core", id -> new CraftingCoreBlock(props(id).mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().lightLevel(s -> s.getValue(CraftingCoreBlock.ONLINE) ? 6 : 0).noOcclusion()));
        block("drive_dock", id -> new DriveDockBlock(props(id).mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().lightLevel(s -> s.getValue(DriveDockBlock.ONLINE) ? 6 : 0).noOcclusion()));
        block("monolith", id -> new Block(props(id).mapColor(MapColor.COLOR_BLACK).strength(3.0F, 8.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
        block("living_monolith", id -> new LivingMonolithBlock(props(id).mapColor(MapColor.COLOR_BLACK).strength(3.0F, 8.0F).sound(SoundType.DEEPSLATE)
                .requiresCorrectToolForDrops().lightLevel(s -> 5)));
        BLOCKS.put("mnemite", BarelyCoreRegistrations.register(MODID, Registries.BLOCK, "mnemite",
                id -> new MnemiteBlock(props(id).mapColor(MapColor.EMERALD).strength(1.0F).sound(SoundType.AMETHYST_CLUSTER).noOcclusion().forceSolidOn()
                        .lightLevel(s -> 2 + 2 * s.getValue(MnemiteBlock.STAGE)).pushReaction(PushReaction.POPPED))));
        block("etcher", id -> new EtcherBlock(props(id).mapColor(MapColor.COLOR_BLACK).strength(4.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()
                .lightLevel(s -> s.getValue(EtcherBlock.ACTIVE) ? 8 : s.getValue(EtcherBlock.ONLINE) ? 4 : 0).noOcclusion()));
        for (String material : new String[] {"mnemite_crystal", "mnemite_dust", "blank_wafer", "logic_chip", "memory_chip", "quantum_chip", "drive_housing"}) {
            item(material, Item::new);
        }
        for (Tier t : Tier.values()) {
            item("storage_core_" + t.id(), p -> new CoreItem(t, p));
        }
        for (Tier t : Tier.values()) {
            item("cartridge_" + t.id(), p -> new CartridgeItem(t, p));
        }
        for (UpgradeItem.Kind k : UpgradeItem.Kind.values()) {
            item("upgrade_" + k.key(), p -> new UpgradeItem(k, p));
        }
        item("infinity_drive", InfinityDriveItem::new);
        item("basic_core", p -> new BladeItem(BladeItem.Kind.BASIC_CORE, p));
        item("ram_blade", p -> new BladeItem(BladeItem.Kind.RAM_BLADE, p));
        item("quantum_core", p -> new BladeItem(BladeItem.Kind.QUANTUM_CORE, p));
        item("blank_pattern", p -> new PatternItem(PatternItem.Type.BLANK, p));
        item("crafting_pattern", p -> new PatternItem(PatternItem.Type.CRAFTING, p));
        item("processing_pattern", p -> new PatternItem(PatternItem.Type.PROCESSING, p));
        BarelyCoreTabs.register(MODID, "main", Component.translatable("itemGroup.barelystorage"), ITEMS.get("server_rack"),
                output -> ITEMS.forEach((name, item) -> {
                    // Barely Pipes has the same pipe, and bundles take our parts, so only one of the two is shown.
                    boolean replaced = name.equals(PIPE) && BarelyCoreMods.isLoaded("barelypipes")
                            || name.endsWith("_terminal") && !name.equals(TERMINAL) || name.equals("infinity_drive");
                    if (!replaced) {
                        output.accept(item.get());
                    }
                }));
    }

    public static final Supplier<BlockEntityType<RackBlockEntity>> RACK = blockEntity("server_rack", RackBlockEntity::new);
    public static final Supplier<BlockEntityType<StoragePipeBlockEntity>> STORAGE_PIPE = blockEntity(PIPE, StoragePipeBlockEntity::new);
    private static final Map<MachineKind, Supplier<BlockEntityType<NodeBlockEntity>>> OLD_NODES = new EnumMap<>(MachineKind.class);

    static {
        for (MachineKind kind : MachineKind.values()) {
            if (kind.wasBlock()) {
                OLD_NODES.put(kind, blockEntity(kind.id(), (pos, state) -> new NodeBlockEntity(kind, pos, state)));
            }
        }
    }

    public static final Supplier<BlockEntityType<AssemblerBlockEntity>> ASSEMBLER = blockEntity("assembler", AssemblerBlockEntity::new);
    public static final Supplier<BlockEntityType<InterfaceBlockEntity>> INTERFACE_BLOCK = blockEntity("interface_block", InterfaceBlockEntity::new);
    public static final Supplier<BlockEntityType<EtcherBlockEntity>> ETCHER = blockEntity("etcher", EtcherBlockEntity::new);
    public static final Supplier<RecipeType<EtchingRecipe>> ETCHING = BarelyCoreRegistrations.register(MODID, Registries.RECIPE_TYPE, "etching", id -> new RecipeType<>() {
        @Override
        public String toString() {
            return id.toString();
        }
    });
    public static final Supplier<RecipeSerializer<EtchingRecipe>> ETCHING_SERIALIZER =
            BarelyCoreRegistrations.register(MODID, Registries.RECIPE_SERIALIZER, "etching", id -> EtchingRecipe.serializer());
    public static final Supplier<RecipeSerializer<DriveUpgradeRecipe>> DRIVE_UPGRADE =
            BarelyCoreRegistrations.register(MODID, Registries.RECIPE_SERIALIZER, "drive_upgrade", id -> DriveUpgradeRecipe.serializer());
    public static final Supplier<MenuType<EtcherMenu>> ETCHER_MENU = menu("etcher", EtcherMenu::client);
    public static final Supplier<BlockEntityType<CraftingCoreBlockEntity>> CRAFTING_CORE = blockEntity("crafting_core", CraftingCoreBlockEntity::new);
    public static final Supplier<MenuType<CraftingCoreMenu>> CRAFTING_CORE_MENU = menu("crafting_core", CraftingCoreMenu::new);
    public static final Supplier<MenuType<RackMenu>> RACK_MENU = menu("server_rack", RackMenu::new);
    public static final Supplier<MenuType<TerminalMenu>> TERMINAL_MENU = menu(TERMINAL, TerminalMenu::new);
    public static final Supplier<MenuType<NodeMenu>> INTERFACE_MENU = nodeMenu("interface_node", NodeMenu.Layout.INTERFACE);
    public static final Supplier<MenuType<NodeMenu>> INTERFACE_BLOCK_MENU = nodeMenu("interface_block", NodeMenu.Layout.INTERFACE_BLOCK);
    public static final Supplier<MenuType<NodeMenu>> ASSEMBLER_MENU = nodeMenu("assembler", NodeMenu.Layout.ASSEMBLER);
    public static final Supplier<MenuType<NodeMenu>> BUS_MENU = nodeMenu("storage_bus", NodeMenu.Layout.BUS);
    public static final Supplier<MenuType<NodeMenu>> IMPORT_MENU = nodeMenu("import_node", NodeMenu.Layout.IMPORT);
    public static final Supplier<MenuType<NodeMenu>> SENSOR_MENU = nodeMenu("stock_sensor", NodeMenu.Layout.SENSOR);
    public static final Supplier<BlockEntityType<DriveDockBlockEntity>> DRIVE_DOCK = blockEntity("drive_dock", DriveDockBlockEntity::new);
    public static final Supplier<MenuType<DriveDockMenu>> DRIVE_DOCK_MENU = menu("drive_dock", DriveDockMenu::new);
    public static final Supplier<MenuType<NodeMenu>> EXPORT_MENU = nodeMenu("export_node", NodeMenu.Layout.EXPORT);

    private ModContent() {
    }

    /** Registers everything. Called while the mod is being constructed. */
    static void init() {
        BarelyCoreRegistrations.register(MODID, Registries.FEATURE_TYPE, "monolith", id -> MonolithFeature.CODEC);
        // The fields above do the rest when the class loads.
    }

    private static BlockBehaviour.Properties props(Identifier id) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id));
    }

    /** A bus or Interface: the pipe part and its item, and the block it was in older versions. */
    private static void node(MachineKind kind) {
        if (kind.wasBlock()) {
            BLOCKS.put(kind.id(), BarelyCoreRegistrations.register(MODID, Registries.BLOCK, kind.id(),
                    id -> new NodeBlock(kind, props(id).mapColor(MapColor.METAL).strength(2.5F, 5.0F).sound(SoundType.METAL).noOcclusion())));
        }
        part(kind.id(), () -> new MachinePart(kind));
    }

    /** A terminal: the pipe part and its item, and the block it was in older versions. */
    private static void terminal(TerminalTab tab) {
        String name = tab.terminal();
        BLOCKS.put(name, BarelyCoreRegistrations.register(MODID, Registries.BLOCK, name,
                id -> new TerminalBlock(tab, props(id).mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL)
                        .requiresCorrectToolForDrops().lightLevel(s -> 8).noOcclusion())));
        item(name, p -> new TerminalItem(tab, () -> PARTS.get(TERMINAL), p.useBlockDescriptionPrefix()));
        if (tab == TerminalTab.ITEMS) {
            PARTS.put(name, SidePartType.register(id(name), NetworkPipe.STORAGE, ITEMS.get(name), TerminalPart::new));
        }
    }

    private static void part(String name, Supplier<SidePart> factory) {
        item(name, p -> new SidePartItem(() -> PARTS.get(name), p.useBlockDescriptionPrefix()));
        PARTS.put(name, SidePartType.register(id(name), NetworkPipe.STORAGE, ITEMS.get(name), factory));
    }

    private static void block(String name, Function<Identifier, Block> factory) {
        Supplier<Block> block = BarelyCoreRegistrations.register(MODID, Registries.BLOCK, name, factory);
        BLOCKS.put(name, block);
        item(name, p -> new BlockItem(block.get(), p.useBlockDescriptionPrefix()));
    }

    private static void item(String name, Function<Item.Properties, Item> factory) {
        ITEMS.put(name, BarelyCoreRegistrations.register(MODID, Registries.ITEM, name,
                id -> factory.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)))));
    }

    private static <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(String name, BiFunction<BlockPos, BlockState, T> factory) {
        return BarelyCoreRegistrations.register(MODID, Registries.BLOCK_ENTITY_TYPE, name,
                id -> BarelyCoreRegistrations.blockEntityType(factory, BLOCKS.get(name).get()));
    }

    private static <M extends AbstractContainerMenu> Supplier<MenuType<M>> menu(String name, MenuType.MenuSupplier<M> factory) {
        return BarelyCoreRegistrations.register(MODID, Registries.MENU, name, id -> new MenuType<>(factory, FeatureFlags.VANILLA_SET));
    }

    private static Supplier<MenuType<NodeMenu>> nodeMenu(String name, NodeMenu.Layout layout) {
        return menu(name, (id, inv) -> NodeMenu.client(layout, id, inv));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    /** The block entity type of a bus or Interface that is still a block. */
    public static BlockEntityType<NodeBlockEntity> oldNode(MachineKind kind) {
        return OLD_NODES.get(kind).get();
    }

    /** A pipe part by the name of its item. */
    public static SidePartType part(String name) {
        return PARTS.get(name);
    }

    public static Item item(String name) {
        return ITEMS.get(name).get();
    }

    public static Block block(String name) {
        return BLOCKS.get(name).get();
    }

    public static Map<String, Block> blocks() {
        return resolve(BLOCKS);
    }

    public static Map<String, Item> items() {
        return resolve(ITEMS);
    }

    private static <T> Map<String, T> resolve(Map<String, Supplier<T>> from) {
        Map<String, T> out = new LinkedHashMap<>();
        from.forEach((name, value) -> out.put(name, value.get()));
        return out;
    }

}
