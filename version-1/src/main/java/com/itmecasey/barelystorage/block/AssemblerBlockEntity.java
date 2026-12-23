package com.itmecasey.barelystorage.block;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.look.LookBlockEntity;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.machine.AssemblerMachine;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.pipe.MachinePart;
import com.itmecasey.barelystorage.version.Nbt;
import com.itmecasey.barelystorage.version.Removable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * An Assembler: runs the crafting patterns of an Interface it touches, and hands the results back through one. An Assembler from an
 * older version works by itself, on the network and with its own patterns, until it touches an Interface.
 */
public class AssemblerBlockEntity extends LookBlockEntity implements Removable, Machine.Site {
    private final AssemblerMachine machine = new AssemblerMachine();
    @Nullable
    private Pattern current;
    private int runs;
    private int ticksLeft;
    private int ticksTotal;
    private int age;
    /** The side the Interface is on that ordered the job, or {@code null} when it works by itself. */
    @Nullable
    private Direction from;
    private List<Pattern.Stack> pending = new ArrayList<>();
    /** What it shows: whether it runs, one bit per side with an Interface, and the item in its middle. */
    private boolean lit;
    private int ports;
    private String item = "";
    /** Set by the client: told when an Assembler shows another item, or is gone. */
    public static Consumer<AssemblerBlockEntity> onItem = assembler -> {
    };

    public AssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ASSEMBLER.get(), pos, state);
        machine.place(this);
    }

    public AssemblerMachine machine() {
        return machine;
    }

    /** Whether it still works the old way: on the network by itself, with its own patterns. */
    public boolean standalone() {
        return machine.standalone;
    }

    /** Only for a new block that takes over an old one's place, and for tests. */
    public void setStandalone(boolean standalone) {
        machine.standalone = standalone;
        setChanged();
        StorageNetwork.changed(level, worldPosition);
        if (level != null) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    /** The first Interface it touches, or {@code null}. */
    @Nullable
    public InterfaceMachine feeder() {
        for (Direction side : Direction.values()) {
            InterfaceMachine feeder = feeder(side);
            if (feeder != null) {
                return feeder;
            }
        }
        return null;
    }

    @Nullable
    private InterfaceMachine feeder(Direction side) {
        BlockPos at = worldPosition.relative(side);
        if (level != null && level.isLoaded(at) && level.getBlockEntity(at) instanceof InterfaceBlockEntity block) {
            return block.machine().givesOut(side.getOpposite()) ? block.machine() : null;
        }
        return level != null && level.isLoaded(at) && level.getBlockEntity(at) instanceof SidePartHost pipe
                && pipe.parts().get(side.getOpposite()) instanceof MachinePart part && part.machine() instanceof InterfaceMachine feeder ? feeder : null;
    }

    /**
     * Moves its patterns and Capacity cards into an Interface, which it works for from then on. When the Interface has no room for
     * all of the patterns nothing moves, and it keeps working the old way.
     */
    public boolean handOver(InterfaceMachine to) {
        if (!machine.standalone) {
            return false;
        }
        int slots = 0;
        for (int i = 0; i < to.upgrades.getContainerSize(); i++) {
            slots += to.upgrades.getItem(i).isEmpty() ? 1 : 0;
        }
        int rows = Math.min(Machine.MAX_ROWS, to.patternRows() + Math.min(slots, UpgradeItem.count(machine.upgrades, UpgradeItem.Kind.CAPACITY)));
        int room = 0;
        int wanted = 0;
        for (int i = 0; i < machine.patterns.getContainerSize(); i++) {
            room += i < rows * 9 && to.patterns.getItem(i).isEmpty() ? 1 : 0;
            wanted += machine.patterns.getItem(i).isEmpty() ? 0 : 1;
        }
        if (wanted > room) {
            return false;
        }
        for (int i = 0; i < machine.upgrades.getContainerSize(); i++) {
            ItemStack card = machine.upgrades.getItem(i);
            if (card.getItem() instanceof UpgradeItem upgrade && upgrade.kind() == UpgradeItem.Kind.CAPACITY) {
                for (int slot = 0; slot < to.upgrades.getContainerSize(); slot++) {
                    if (to.upgrades.getItem(slot).isEmpty()) {
                        to.upgrades.setItem(slot, machine.upgrades.removeItemNoUpdate(i));
                        break;
                    }
                }
            }
        }
        int free = 0;
        for (int i = 0; i < machine.patterns.getContainerSize(); i++) {
            if (machine.patterns.getItem(i).isEmpty()) {
                continue;
            }
            while (!to.patterns.getItem(free).isEmpty()) {
                free++;
            }
            to.patterns.setItem(free, machine.patterns.removeItemNoUpdate(i));
        }
        machine.patterns.setChanged();
        machine.sortCards();
        setStandalone(false);
        return true;
    }

    /** The network its results go to: that of the Interface that ordered them, or its own when it works the old way. */
    @Nullable
    private StorageNetwork home() {
        InterfaceMachine feeder = from == null ? null : feeder(from);
        if (feeder == null && machine.standalone) {
            return StorageNetwork.find(level, worldPosition);
        }
        if (feeder == null) {
            feeder = feeder();
        }
        return feeder == null ? null : StorageNetwork.find(level, feeder.site().pos());
    }

    @Override
    public Level level() {
        return level;
    }

    @Override
    public BlockPos pos() {
        return worldPosition;
    }

    @Override
    public Direction facing() {
        return Direction.UP;
    }

    @Override
    public void changed() {
        setChanged();
    }

    @Override
    public boolean removed() {
        return isRemoved();
    }

    public boolean busy() {
        return current != null;
    }

    public int ticksLeft() {
        return ticksLeft;
    }

    /** Starts {@code runs} runs of a crafting pattern; the ingredients have already been taken from the network. */
    public void begin(Pattern pattern, int runs, @Nullable Direction from) {
        this.from = from;
        this.current = pattern;
        this.runs = runs;
        this.ticksLeft = Math.max(1, runs * Settings.getInt("crafting.assembler_ticks_per_run") / machine.speed());
        this.ticksTotal = ticksLeft;
        this.pending = new ArrayList<>();
        setChanged();
    }

    public int ticksTotal() {
        return ticksTotal;
    }

    /** What it is making, or null. */
    @Nullable
    public Pattern current() {
        return current;
    }

    /** Results that wait for an Interface to take them. */
    public List<Pattern.Stack> waiting() {
        return ticksLeft == 0 && current != null ? List.copyOf(pending) : List.of();
    }

    /** Takes one stack of the results out by hand, when there is no Interface to take them. */
    public ItemStack takeResult() {
        if (waiting().isEmpty() || home() != null) {
            return ItemStack.EMPTY;
        }
        Pattern.Stack first = pending.remove(0);
        int count = Math.min(first.count(), Keys.maxStack(first.key(), level.registryAccess()));
        if (first.count() > count) {
            pending.add(0, new Pattern.Stack(first.key(), first.count() - count));
        }
        if (pending.isEmpty()) {
            current = null;
            runs = 0;
        }
        setChanged();
        return Keys.stack(first.key(), count, level.registryAccess());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AssemblerBlockEntity be) {
        be.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        if (age % 5 == 0) {
            refreshLook();
        }
        age++;
        if (!machine.returned().isEmpty()) {
            machine.giveBack(home());
        }
        boolean active = current != null;
        if (state.getValue(AssemblerBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(AssemblerBlock.ACTIVE, active), 3);
        }
        if (current == null) {
            return;
        }
        if (ticksLeft > 0) {
            if (!machine.running()) {
                return;
            }
            ticksLeft--;
            if (ticksLeft == 0) {
                pending = new ArrayList<>();
                for (Pattern.Stack out : current.outputs()) {
                    pending.add(new Pattern.Stack(out.key(), out.count() * runs));
                }
                setChanged();
            }
            return;
        }
        // Done working: hand the products to the network, keeping what does not fit for the next try.
        StorageNetwork net = home();
        if (net == null || !net.online()) {
            return;
        }
        List<Pattern.Stack> left = new ArrayList<>();
        for (Pattern.Stack s : pending) {
            int remaining = s.count();
            int max = Keys.maxStack(s.key(), level.registryAccess());
            while (remaining > 0) {
                int chunk = Math.min(max, remaining);
                ItemStack rest = net.insert(Keys.stack(s.key(), chunk, level.registryAccess()));
                remaining -= chunk - rest.getCount();
                if (!rest.isEmpty()) {
                    break;
                }
            }
            if (remaining > 0) {
                left.add(new Pattern.Stack(s.key(), remaining));
            }
        }
        pending = left;
        if (left.isEmpty()) {
            var lead = net.leader();
            if (lead != null) {
                lead.scheduler().completed(current, runs);
                lead.setChanged();
            }
            current = null;
            runs = 0;
        }
        setChanged();
    }

    /** Shows how it is now, if that changed. */
    public void refreshLook() {
        int ports = 0;
        for (Direction side : Direction.values()) {
            ports |= feeder(side) != null ? 1 << side.get3DDataValue() : 0;
        }
        StorageNetwork net = home();
        boolean lit = net != null && net.online();
        String item = current == null || current.outputs().isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(Keys.stack(current.outputs().get(0).key(), 1, level.registryAccess()).getItem()).toString();
        if (ports != this.ports || lit != this.lit || !item.equals(this.item)) {
            this.ports = ports;
            this.lit = lit;
            this.item = item;
            lookChanged();
        }
    }

    /** The item in its middle, or null. */
    @Nullable
    public ResourceLocation shownItem() {
        return item.isEmpty() ? null : ResourceLocation.tryParse(item);
    }

    @Override
    public BlockLook look() {
        List<BlockLook.Piece> pieces = new ArrayList<>();
        pieces.add(BlockLook.Model.fromNorth(ModContent.id(lit ? "block/assembler_on" : "block/assembler_off"), Direction.NORTH));
        for (Direction side : Direction.values()) {
            if ((ports >> side.get3DDataValue() & 1) != 0) {
                pieces.add(BlockLook.Model.fromNorth(ModContent.id("block/assembler/port"), side));
            }
        }
        return new BlockLook(pieces);
    }

    /** Every model an Assembler can show. */
    public static List<ResourceLocation> models() {
        return List.of(ModContent.id("block/assembler_on"), ModContent.id("block/assembler_off"), ModContent.id("block/assembler/port"));
    }

    @Override
    protected void saveForClients(CompoundTag output, HolderLookup.Provider registries) {
        output.putBoolean("lit", lit);
        output.putInt("ports", ports);
        output.putString("item", item);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide()) {
            onItem.accept(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide()) {
            onItem.accept(this);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        machine.save(output, registries);
        output.putBoolean("standalone", machine.standalone);
        if (current != null) {
            output.putInt("game", Keys.gameVersion());
            output.putString("current", current.encode());
            output.putInt("runs", runs);
            output.putInt("from", from == null ? -1 : from.get3DDataValue());
            output.putInt("ticks", ticksLeft);
            output.putInt("ticks_total", ticksTotal);
            output.putString("pending", new Pattern(Pattern.Kind.CRAFTING, pending, List.of()).encode());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        if (input.contains("ports")) {
            lit = Nbt.getBoolean(input, "lit", false);
            ports = Nbt.getInt(input, "ports", 0);
            item = Nbt.getString(input, "item", "");
            if (level != null && level.isClientSide()) {
                lookChanged();
                onItem.accept(this);
            }
            return;
        }
        machine.load(input, registries);
        // Older versions did not save this, and every Assembler worked by itself then.
        machine.standalone = Nbt.getBoolean(input, "standalone", true);
        var update = Keys.since(Nbt.getInt(input, "game", Keys.FIRST_VERSION));
        current = null;
        if (input.contains("current")) {
            String text = input.getString("current");
            try {
                current = Pattern.decode(text).map(update);
            } catch (RuntimeException e) {
                current = null;
            }
        }
        runs = Nbt.getInt(input, "runs", 0);
        int side = Nbt.getInt(input, "from", -1);
        from = side < 0 ? null : Direction.from3DDataValue(side);
        ticksLeft = Nbt.getInt(input, "ticks", 0);
        ticksTotal = Nbt.getInt(input, "ticks_total", ticksLeft);
        pending = new ArrayList<>();
        if (input.contains("pending")) {
            String text = input.getString("pending");
            try {
                pending = new ArrayList<>(Pattern.decode(text).map(update).inputs());
            } catch (RuntimeException e) {
                pending = new ArrayList<>();
            }
        }
    }

    @Override
    public void removing() {
        if (level != null) {
            machine.contents(this::drop);
            // A job was paid for when it began: what it was making, or what is left of the results, comes out.
            for (Pattern.Stack stack : unfinished()) {
                int max = Keys.maxStack(stack.key(), level.registryAccess());
                for (int left = stack.count(); left > 0; left -= max) {
                    drop(Keys.stack(stack.key(), Math.min(left, max), level.registryAccess()));
                }
            }
            current = null;
        }
        StorageNetwork.changed(level, worldPosition);
    }

    private void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    /** What a job still owes: its ingredients while it works, then the results that did not fit in the network yet. */
    public List<Pattern.Stack> unfinished() {
        if (current == null) {
            return List.of();
        }
        if (ticksLeft == 0) {
            return List.copyOf(pending);
        }
        List<Pattern.Stack> owed = new ArrayList<>();
        current.inputs().forEach(in -> owed.add(new Pattern.Stack(in.key(), in.count() * runs)));
        return owed;
    }
}
