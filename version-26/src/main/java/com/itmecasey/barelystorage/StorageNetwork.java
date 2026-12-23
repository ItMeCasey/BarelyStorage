package com.itmecasey.barelystorage;

import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.machine.ExportMachine;
import com.itmecasey.barelystorage.machine.ImportMachine;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.block.CraftingCoreBlockEntity;
import com.itmecasey.barelystorage.block.InterfaceBlockEntity;
import com.itmecasey.barelystorage.block.NodeBlockEntity;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.machine.BusMachine;
import com.itmecasey.barelystorage.item.InfinityDriveItem;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.pipe.MachinePart;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * One connected storage network. It is found by walking from any block of it and then lasts until one of its blocks changes, so its
 * totals are kept up to date instead of being counted. Only the server has networks. Ask {@link #find} each time; do not keep one.
 */
public final class StorageNetwork implements CraftScheduler.Host {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final int LIMIT = 32768;
    private static final Map<Level, Long2ObjectMap<StorageNetwork>> NETWORKS = new WeakHashMap<>();

    public final Level level;
    public final List<RackBlockEntity> racks = new ArrayList<>();
    public final List<CraftingCoreBlockEntity> cores = new ArrayList<>();
    public final List<BusMachine> buses = new ArrayList<>();
    public final List<InterfaceMachine> interfaces = new ArrayList<>();
    public final List<ImportMachine> imports = new ArrayList<>();
    public final List<ExportMachine> exports = new ArrayList<>();
    /** Assemblers that work the old way: on the network themselves, with their own patterns. */
    public final List<AssemblerBlockEntity> assemblers = new ArrayList<>();
    /** Assemblers that work for an Interface of this network. */
    public final List<AssemblerBlockEntity> fed = new ArrayList<>();
    private Set<Long> members = Set.of();
    /** The blocks it works with. One that was unloaded or replaced ends the network. */
    private final List<BlockEntity> blocks = new ArrayList<>();
    /** One of its blocks in every chunk it is in, and one block it could go on to in every chunk that was not loaded. */
    private final Map<Long, BlockPos> chunks = new HashMap<>();
    private final Map<Long, BlockPos> beyond = new HashMap<>();
    private boolean over;
    private long checked = Long.MIN_VALUE;
    @Nullable
    private StoragePool pool;
    @Nullable
    private List<Pattern> patterns;
    /** The Interfaces that hold each pattern. */
    private final Map<Pattern, List<InterfaceMachine>> holders = new HashMap<>();

    private StorageNetwork(Level level) {
        this.level = level;
    }

    static void init() {
        BarelyCoreEvents.serverStarted(server -> forget());
        BarelyCoreEvents.serverStopping(server -> forget());
    }

    private static void forget() {
        NETWORKS.clear();
        Keys.clear();
    }

    /** Call it when the block at {@code pos} is placed, removed or joins something else: its networks are walked again. */
    public static void changed(@Nullable Level level, BlockPos pos) {
        Long2ObjectMap<StorageNetwork> networks = level == null || level.isClientSide() ? null : NETWORKS.get(level);
        if (networks == null) {
            return;
        }
        end(networks, networks.get(pos.asLong()));
        for (Direction side : Direction.values()) {
            end(networks, networks.get(pos.relative(side).asLong()));
        }
    }

    private static void end(Long2ObjectMap<StorageNetwork> networks, @Nullable StorageNetwork network) {
        if (network != null && !network.over) {
            network.over = true;
            for (long member : network.members) {
                networks.remove(member, network);
            }
        }
    }

    /** Call it when the drives, patterns, cards, filter or priority at {@code pos} changed, or its rack went on or off. */
    public static void refresh(@Nullable Level level, BlockPos pos) {
        Long2ObjectMap<StorageNetwork> networks = level == null || level.isClientSide() ? null : NETWORKS.get(level);
        StorageNetwork network = networks == null ? null : networks.get(pos.asLong());
        if (network != null) {
            network.pool = null;
            network.patterns = null;
        }
    }

    /** The network that the block at {@code start} belongs to (empty when it is not a node). */
    public static StorageNetwork find(Level level, BlockPos start) {
        if (level.isClientSide() || !level.isLoaded(start)) {
            return new StorageNetwork(level);
        }
        Long2ObjectMap<StorageNetwork> networks = NETWORKS.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>());
        StorageNetwork network = networks.get(start.asLong());
        if (network != null && !network.lasts()) {
            end(networks, network);
            network = null;
        }
        if (network == null) {
            network = new StorageNetwork(level);
            if (NetLink.member(level, start)) {
                network.walk(start);
                for (long member : network.members) {
                    networks.put(member, network);
                }
            }
        }
        return network;
    }

    /** Whether its blocks are all still there. Looked at once a tick; its storage is looked at again then, too. */
    private boolean lasts() {
        long now = level.getGameTime();
        if (now == checked) {
            return !over;
        }
        checked = now;
        for (BlockPos pos : chunks.values()) {
            if (!level.isLoaded(pos)) {
                return false;
            }
        }
        for (BlockPos pos : beyond.values()) {
            if (level.isLoaded(pos)) {
                return false;
            }
        }
        for (BlockEntity block : blocks) {
            if (block.isRemoved()) {
                return false;
            }
        }
        if (pool != null) {
            pool.refresh(now, false);
        }
        return !over;
    }

    private void walk(BlockPos start) {
        checked = level.getGameTime();
        members = NetGraph.component(start.asLong(), at -> neighbors(level, BlockPos.of(at), next -> beyond.putIfAbsent(chunk(next), next)), LIMIT);
        for (long member : members) {
            BlockPos at = BlockPos.of(member);
            chunks.putIfAbsent(chunk(at), at);
            BlockEntity entity = level.getBlockEntity(at);
            if (entity instanceof RackBlockEntity rack) {
                racks.add(rack);
            } else if (entity instanceof CraftingCoreBlockEntity core) {
                cores.add(core);
            } else if (entity instanceof NodeBlockEntity node) {
                add(node.machine());
            } else if (entity instanceof InterfaceBlockEntity block) {
                add(block.machine());
            } else if (entity instanceof SidePartHost pipe) {
                List<SidePart> parts = pipe.parts().all();
                for (SidePart part : parts) {
                    if (part instanceof MachinePart machine) {
                        add(machine.machine());
                    }
                }
                if (parts.isEmpty()) {
                    continue;
                }
            } else if (entity instanceof AssemblerBlockEntity assembler) {
                assemblers.add(assembler);
            }
            if (entity != null) {
                blocks.add(entity);
            }
        }
    }

    private static long chunk(BlockPos pos) {
        return (long) (pos.getX() >> 4) << 32 | (pos.getZ() >> 4) & 0xFFFFFFFFL;
    }

    private void add(Machine machine) {
        switch (machine) {
            case BusMachine bus -> buses.add(bus);
            case InterfaceMachine feeder -> {
                interfaces.add(feeder);
                for (AssemblerBlockEntity assembler : feeder.assemblers()) {
                    if (!fed.contains(assembler)) {
                        fed.add(assembler);
                    }
                }
            }
            case ImportMachine bus -> imports.add(bus);
            case ExportMachine bus -> exports.add(bus);
            default -> {
            }
        }
    }

    /** The positions the block at {@code pos} is joined to, of those that are loaded. */
    static long[] neighbors(Level level, BlockPos pos) {
        return neighbors(level, pos, next -> {
        });
    }

    private static long[] neighbors(Level level, BlockPos pos, Consumer<BlockPos> notLoaded) {
        long[] out = new long[6];
        int n = 0;
        for (Direction d : Direction.values()) {
            if (!NetLink.joins(level, pos, d)) {
                continue;
            }
            BlockPos np = pos.relative(d);
            if (!level.isLoaded(np)) {
                notLoaded.accept(np);
            } else if (NetLink.joins(level, np, d.getOpposite())) {
                out[n++] = np.asLong();
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    /** Efficiency cards in every machine of the network; they lower each rack's upkeep. */
    public int efficiencyCards() {
        int n = 0;
        for (var b : buses) {
            n += b.efficiencyCards();
        }
        for (var b : interfaces) {
            n += b.efficiencyCards();
        }
        for (var b : imports) {
            n += b.efficiencyCards();
        }
        for (var b : exports) {
            n += b.efficiencyCards();
        }
        for (var b : assemblers) {
            n += b.machine().efficiencyCards();
        }
        for (var b : fed) {
            n += b.machine().efficiencyCards();
        }
        return n;
    }

    public HolderLookup.Provider registries() {
        return level.registryAccess();
    }

    public boolean online() {
        for (RackBlockEntity r : racks) {
            if (r.online()) {
                return true;
            }
        }
        return false;
    }

    /** The online rack that runs the crafting queue: the one with the lowest position. */
    @Nullable
    public RackBlockEntity leader() {
        RackBlockEntity best = null;
        for (RackBlockEntity r : racks) {
            if (r.online() && (best == null || r.getBlockPos().asLong() < best.getBlockPos().asLong())) {
                best = r;
            }
        }
        return best;
    }

    public Hardware hardware() {
        Hardware hw = Hardware.NONE;
        for (RackBlockEntity r : racks) {
            if (r.online()) {
                hw = hw.plus(r.hardware());
            }
        }
        for (CraftingCoreBlockEntity core : online() ? cores : List.<CraftingCoreBlockEntity>of()) {
            hw = hw.plus(core.hardware());
        }
        return hw;
    }

    /** Energy a tick for the blades in Crafting Cores, before Efficiency cards. */
    public int coreBlades() {
        int cost = 0;
        for (CraftingCoreBlockEntity core : cores) {
            Hardware blades = core.hardware();
            cost += PowerModel.blades(blades.basicCores(), blades.ramBlades(), blades.quantumCores());
        }
        return cost;
    }

    /** Everything stored. A new one takes its place when drives, buses or their settings change. */
    public StoragePool pool() {
        if (pool == null) {
            pool = new StoragePool();
            if (online()) {
                for (RackBlockEntity r : racks) {
                    for (int i = 0; r.online() && i < r.driveBays(); i++) {
                        Cartridge drive = r.cart(i);
                        if (drive != null) {
                            pool.add(new DriveProvider(r, i, drive, r.driveSettings(i)));
                        }
                        ItemKey endless = InfinityDriveItem.holds(r.drives.getItem(i));
                        if (endless != null && Keys.exists(endless, registries())) {
                            pool.add(new InfinityProvider(endless));
                        }
                    }
                }
                for (BusMachine b : buses) {
                    pool.add(new BusProvider(b, registries(), level.getGameTime()));
                }
            }
        }
        return pool;
    }

    public List<Pattern> patterns() {
        if (patterns == null) {
            patterns = new ArrayList<>();
            holders.clear();
            if (online()) {
                for (InterfaceMachine node : interfaces) {
                    boolean crafts = !node.assemblers().isEmpty();
                    for (int i = 0; i < node.patternRows() * 9; i++) {
                        Pattern p = PatternItem.read(node.patterns.getItem(i));
                        if (p != null && (crafts || p.kind() != Pattern.Kind.CRAFTING)) {
                            patterns.add(p);
                            holders.computeIfAbsent(p, k -> new ArrayList<>()).add(node);
                        }
                    }
                }
                for (AssemblerBlockEntity a : assemblers) {
                    for (int i = 0; i < a.machine().patternRows() * 9; i++) {
                        Pattern p = PatternItem.read(a.machine().patterns.getItem(i));
                        if (p != null) {
                            patterns.add(p);
                        }
                    }
                }
            }
        }
        return patterns;
    }

    private List<InterfaceMachine> holders(Pattern pattern) {
        patterns();
        return holders.getOrDefault(pattern, List.of());
    }

    public long totalUsed() {
        long n = 0;
        for (RackBlockEntity r : racks) {
            if (r.online()) {
                n += r.used();
            }
        }
        return n;
    }

    public long totalCapacity() {
        long n = 0;
        for (RackBlockEntity r : racks) {
            if (r.online()) {
                n += r.capacity();
            }
        }
        return n;
    }

    // ---- Item operations used by terminals and nodes ----

    /** Puts a stack into the network; returns what did not fit. */
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty() || !online()) {
            return stack;
        }
        ItemKey key = Keys.of(stack, registries());
        if (!com.itmecasey.barelystorage.ScriptEvents.allowInsert(key.id())) {
            return stack;
        }
        long in = pool().insert(key, stack.getCount(), false);
        return in >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount((int) (stack.getCount() - in));
    }

    /** Takes up to {@code amount} (at most one stack) of an item out of the network. */
    public ItemStack extract(ItemKey key, int amount) {
        if (!online() || !Keys.exists(key, registries())) {
            return ItemStack.EMPTY;
        }
        int want = Math.min(amount, Keys.maxStack(key, registries()));
        long got = pool().extract(key, want, false);
        return got <= 0 ? ItemStack.EMPTY : Keys.stack(key, (int) got, registries());
    }

    /** Takes all of it out, or nothing and returns false when some of it is not there. */
    public boolean takeAll(Map<ItemKey, Long> wanted) {
        for (Map.Entry<ItemKey, Long> want : wanted.entrySet()) {
            if (pool().extract(want.getKey(), want.getValue(), true) < want.getValue()) {
                // A chest behind a Storage Bus can hold less than when it was last looked at.
                pool().refresh(level.getGameTime(), true);
                return false;
            }
        }
        Map<ItemKey, Long> taken = new HashMap<>();
        for (Map.Entry<ItemKey, Long> want : wanted.entrySet()) {
            long got = pool().extract(want.getKey(), want.getValue(), false);
            taken.put(want.getKey(), got);
            if (got < want.getValue()) {
                taken.forEach((key, count) -> pool().insert(key, count, false));
                return false;
            }
        }
        return true;
    }

    /** Items from an Import Bus: stored, and counted toward crafting steps that wait for them. */
    public ItemStack importStack(ItemStack stack) {
        ItemKey key = Keys.of(stack, registries());
        ItemStack rest = insert(stack);
        int taken = stack.getCount() - rest.getCount();
        RackBlockEntity lead = leader();
        if (taken > 0 && lead != null) {
            lead.scheduler().imported(key, taken);
        }
        return rest;
    }

    /** Queues a crafting job on the leader rack and returns the plan (check {@code ok()} and {@code message}). */
    public CraftPlan requestCraft(ItemKey key, long amount) {
        RackBlockEntity lead = leader();
        if (lead == null) {
            CraftPlan p = CraftPlanner.plan(key, amount, java.util.Map.of(), patterns());
            p.error = CraftPlan.Error.NO_CORE;
            p.message = "The network is offline";
            return p;
        }
        pool().refresh(level.getGameTime(), true);
        lead.scheduler().setHardware(hardware(), this);
        CraftPlan plan = lead.scheduler().submit(key, amount, pool().view(), patterns(), this);
        lead.setChanged();
        return plan;
    }

    /** What crafting it would take, whole and without starting it. */
    public CraftPlan previewCraft(ItemKey key, long amount) {
        pool().refresh(level.getGameTime(), true);
        CraftPlan plan = CraftPlanner.preview(key, amount, pool().view(), patterns());
        plan.fits(hardware());
        return plan;
    }

    /** In how many racks and behind how many Storage Buses an item is. */
    public int[] places(ItemKey key) {
        java.util.Set<RackBlockEntity> in = new java.util.HashSet<>();
        int chests = 0;
        for (StorageProvider holder : pool().holders(key)) {
            if (holder instanceof DriveProvider drive) {
                in.add(drive.rack());
            } else {
                chests++;
            }
        }
        return new int[] {in.size(), chests};
    }

    /** What works on a pattern: the Assembler, or the machine its Interface faces. */
    public Component worker(Pattern pattern) {
        if (pattern.kind() == Pattern.Kind.CRAFTING) {
            return Component.translatable("block.barelystorage.assembler");
        }
        for (InterfaceMachine node : holders(pattern)) {
            for (Direction side : node.site().faces()) {
                BlockPos machine = node.site().pos().relative(side);
                if (node.givesOut(side) && level.isLoaded(machine) && !level.getBlockState(machine).isAir() && !NetLink.member(level, machine)) {
                    return level.getBlockState(machine).getBlock().getName();
                }
            }
        }
        return Component.translatable("block.barelystorage.interface_node");
    }

    /** Why a pattern whose turn it is cannot start. */
    public TerminalPackets.Status obstacle(Pattern pattern) {
        for (Pattern.Stack in : pattern.inputs()) {
            long missing = in.count() - pool().count(in.key());
            if (missing > 0) {
                return new TerminalPackets.Status(Component.translatable("gui.barelystorage.job.needs", missing,
                        Keys.stack(in.key(), 1, registries()).getHoverName()), TerminalPackets.Tone.BAD);
            }
        }
        String reason;
        if (pattern.kind() == Pattern.Kind.CRAFTING) {
            boolean any = !assemblers.isEmpty() || holders(pattern).stream().anyMatch(node -> !node.assemblers().isEmpty());
            reason = any ? "waiting" : "no_assembler";
        } else {
            reason = holders(pattern).isEmpty() ? "no_interface" : holders(pattern).stream().anyMatch(node -> node.canLoad(pattern, 1, registries())) ? "waiting" : "full";
        }
        return new TerminalPackets.Status(Component.translatable("gui.barelystorage.job." + reason),
                reason.equals("waiting") ? TerminalPackets.Tone.QUIET : TerminalPackets.Tone.WARNING);
    }

    // ---- CraftScheduler.Host ----

    @Override
    public int start(Pattern pattern, int runs) {
        long fit = runs;
        for (Pattern.Stack in : pattern.inputs()) {
            fit = Math.min(fit, pool().count(in.key()) / Math.max(1, in.count()));
        }
        if (fit <= 0) {
            return 0;
        }
        if (pattern.kind() == Pattern.Kind.CRAFTING) {
            for (InterfaceMachine feeder : holders(pattern)) {
                List<AssemblerBlockEntity> free = feeder.assemblers().stream().filter(a -> !a.busy()).toList();
                if (!free.isEmpty()) {
                    // They share the runs, so an Interface with more Assemblers is done sooner.
                    int r = (int) Math.ceilDiv(fit, (long) free.size());
                    if (!takeInputs(pattern, r)) {
                        return 0;
                    }
                    AssemblerBlockEntity a = free.getFirst();
                    BlockPos off = feeder.site().pos().subtract(a.getBlockPos());
                    a.begin(pattern, r, Direction.getNearest(off.getX(), off.getY(), off.getZ(), Direction.UP));
                    return r;
                }
            }
            for (AssemblerBlockEntity a : assemblers) {
                if (!a.busy()) {
                    int r = (int) fit;
                    if (!takeInputs(pattern, r)) {
                        return 0;
                    }
                    a.begin(pattern, r, null);
                    return r;
                }
            }
            return 0;
        }
        for (InterfaceMachine node : holders(pattern)) {
            for (int r = (int) Math.ceilDiv(fit, (long) node.workers()); r >= 1; r--) {
                if (node.canLoad(pattern, r, registries())) {
                    if (!takeInputs(pattern, r)) {
                        return 0;
                    }
                    node.load(pattern, r, registries());
                    return r;
                }
            }
        }
        return 0;
    }

    private boolean takeInputs(Pattern pattern, int runs) {
        Map<ItemKey, Long> wanted = new HashMap<>();
        for (Pattern.Stack in : pattern.inputs()) {
            wanted.merge(in.key(), (long) in.count() * runs, Long::sum);
        }
        return takeAll(wanted);
    }

    @Override
    public void log(String line) {
        LOGGER.warn("[BarelyStorage] {}", line);
        RackBlockEntity lead = leader();
        if (lead != null) {
            lead.addLog(line);
        }
    }
}
