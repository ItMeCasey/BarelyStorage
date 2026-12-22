package com.itmecasey.barelystorage;

import com.itmecasey.barelystorage.block.AssemblerBlock;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.CableBlock;
import com.itmecasey.barelystorage.block.ExportNodeBlockEntity;
import com.itmecasey.barelystorage.block.ImportNodeBlockEntity;
import com.itmecasey.barelystorage.block.InterfaceNodeBlockEntity;
import com.itmecasey.barelystorage.block.NodeBlock;
import com.itmecasey.barelystorage.block.RackBlock;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.block.StorageBusBlockEntity;
import com.itmecasey.barelystorage.block.TerminalBlock;
import com.itmecasey.barelystorage.item.BladeItem;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.menu.QueueMenu;
import com.itmecasey.barelystorage.menu.RackMenu;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/** Every block, item, block entity type and menu type the mod adds, registered through Barely Core. */
public final class ModContent {
    public static final String MODID = BarelyStorage.MODID;

    private static final Map<String, Supplier<Block>> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Supplier<Item>> ITEMS = new LinkedHashMap<>();
    private static final Map<String, Supplier<MenuType<TerminalMenu>>> TERMINAL_MENUS = new LinkedHashMap<>();

    static {
        block("server_rack", id -> new RackBlock(props(id).mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().lightLevel(s -> s.getValue(RackBlock.ONLINE) ? 6 : 0).noOcclusion()));
        block("rack_bus_cable", id -> new CableBlock(props(id).mapColor(MapColor.COLOR_GRAY).strength(1.5F, 4.0F).sound(SoundType.METAL).noOcclusion()));
        node("storage_bus", NodeBlock.Kind.BUS);
        node("interface_node", NodeBlock.Kind.INTERFACE);
        node("import_node", NodeBlock.Kind.IMPORT);
        node("export_node", NodeBlock.Kind.EXPORT);
        terminal("storage_terminal", TerminalBlock.Kind.STORAGE);
        terminal("crafting_terminal", TerminalBlock.Kind.CRAFTING);
        terminal("queue_terminal", TerminalBlock.Kind.QUEUE);
        terminal("pattern_terminal", TerminalBlock.Kind.PATTERN);
        block("assembler", id -> new AssemblerBlock(props(id).mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        for (Tier t : Tier.values()) {
            item("cartridge_" + t.id(), p -> new CartridgeItem(t, p));
        }
        for (UpgradeItem.Kind k : UpgradeItem.Kind.values()) {
            item("upgrade_" + k.key(), p -> new UpgradeItem(k, p));
        }
        item("basic_core", p -> new BladeItem(BladeItem.Kind.BASIC_CORE, p));
        item("ram_blade", p -> new BladeItem(BladeItem.Kind.RAM_BLADE, p));
        item("quantum_core", p -> new BladeItem(BladeItem.Kind.QUANTUM_CORE, p));
        item("blank_pattern", p -> new PatternItem(PatternItem.Type.BLANK, p));
        item("crafting_pattern", p -> new PatternItem(PatternItem.Type.CRAFTING, p));
        item("processing_pattern", p -> new PatternItem(PatternItem.Type.PROCESSING, p));
        for (TerminalMenu.Kind kind : TerminalMenu.Kind.values()) {
            for (int rows : TerminalMenu.ROWS) {
                String name = terminalName(kind, rows);
                TERMINAL_MENUS.put(name, menu(name, (id, inv) -> new TerminalMenu(kind, rows, id, inv)));
            }
        }
        BarelyCoreTabs.register(MODID, "main", Component.translatable("itemGroup.barelystorage"), ITEMS.get("server_rack"),
                output -> ITEMS.values().forEach(item -> output.accept(item.get())));
    }

    public static final Supplier<BlockEntityType<RackBlockEntity>> RACK = blockEntity("server_rack", RackBlockEntity::new);
    public static final Supplier<BlockEntityType<StorageBusBlockEntity>> BUS = blockEntity("storage_bus", StorageBusBlockEntity::new);
    public static final Supplier<BlockEntityType<InterfaceNodeBlockEntity>> INTERFACE = blockEntity("interface_node", InterfaceNodeBlockEntity::new);
    public static final Supplier<BlockEntityType<ImportNodeBlockEntity>> IMPORT = blockEntity("import_node", ImportNodeBlockEntity::new);
    public static final Supplier<BlockEntityType<ExportNodeBlockEntity>> EXPORT = blockEntity("export_node", ExportNodeBlockEntity::new);
    public static final Supplier<BlockEntityType<AssemblerBlockEntity>> ASSEMBLER = blockEntity("assembler", AssemblerBlockEntity::new);
    public static final Supplier<MenuType<RackMenu>> RACK_MENU = menu("server_rack", RackMenu::new);
    public static final Supplier<MenuType<QueueMenu>> QUEUE_MENU = menu("queue_terminal", QueueMenu::new);
    public static final Supplier<MenuType<NodeMenu>> INTERFACE_MENU = nodeMenu("interface_node", NodeMenu.Layout.INTERFACE);
    public static final Supplier<MenuType<NodeMenu>> ASSEMBLER_MENU = nodeMenu("assembler", NodeMenu.Layout.ASSEMBLER);
    public static final Supplier<MenuType<NodeMenu>> BUS_MENU = nodeMenu("storage_bus", NodeMenu.Layout.BUS);
    public static final Supplier<MenuType<NodeMenu>> IMPORT_MENU = nodeMenu("import_node", NodeMenu.Layout.IMPORT);
    public static final Supplier<MenuType<NodeMenu>> EXPORT_MENU = nodeMenu("export_node", NodeMenu.Layout.EXPORT);

    private ModContent() {
    }

    /** Registers everything. Called while the mod is being constructed. */
    static void init() {
        // The fields above do the work when the class loads.
    }

    private static BlockBehaviour.Properties props(Identifier id) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id));
    }

    private static void node(String name, NodeBlock.Kind kind) {
        block(name, id -> new NodeBlock(kind, props(id).mapColor(MapColor.METAL).strength(2.5F, 5.0F).sound(SoundType.METAL).noOcclusion()));
    }

    private static void terminal(String name, TerminalBlock.Kind kind) {
        block(name, id -> new TerminalBlock(kind, props(id).mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().lightLevel(s -> 8).noOcclusion()));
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

    public static Item item(String name) {
        return ITEMS.get(name).get();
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

    private static String terminalName(TerminalMenu.Kind kind, int rows) {
        return kind.name().toLowerCase(Locale.ROOT) + "_terminal_" + rows;
    }

    public static MenuType<TerminalMenu> terminalMenu(TerminalMenu.Kind kind, int rows) {
        return TERMINAL_MENUS.get(terminalName(kind, rows)).get();
    }

    public static Collection<Supplier<MenuType<TerminalMenu>>> terminalMenus() {
        return TERMINAL_MENUS.values();
    }
}
