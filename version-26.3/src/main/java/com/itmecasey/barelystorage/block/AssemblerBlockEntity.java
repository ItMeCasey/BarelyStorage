package com.itmecasey.barelystorage.block;

import com.itmecasey.barelystorage.Conversion;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.machine.AssemblerMachine;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.pipe.MachinePart;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * An Assembler: runs the crafting patterns of an Interface it touches, and hands the results back through one. An Assembler from an
 * older version works by itself, on the network and with its own patterns, until it touches an Interface.
 */
public class AssemblerBlockEntity extends BlockEntity implements Machine.Site {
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
        Pattern.Stack first = pending.removeFirst();
        int count = Math.min(first.count(), Keys.maxStack(first.key(), level.registryAccess()));
        if (first.count() > count) {
            pending.addFirst(new Pattern.Stack(first.key(), first.count() - count));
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
        if (machine.standalone && age++ % 20 == 0) {
            Conversion.assembler((ServerLevel) level, this);
        }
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

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        machine.save(output);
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
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        machine.load(input);
        // Older versions did not save this, and every Assembler worked by itself then.
        machine.standalone = input.getBooleanOr("standalone", true);
        var update = Keys.since(input.getIntOr("game", Keys.FIRST_VERSION));
        current = null;
        input.getString("current").ifPresent(text -> {
            try {
                current = Pattern.decode(text).map(update);
            } catch (RuntimeException e) {
                current = null;
            }
        });
        runs = input.getIntOr("runs", 0);
        int side = input.getIntOr("from", -1);
        from = side < 0 ? null : Direction.from3DDataValue(side);
        ticksLeft = input.getIntOr("ticks", 0);
        ticksTotal = input.getIntOr("ticks_total", ticksLeft);
        pending = new ArrayList<>();
        input.getString("pending").ifPresent(text -> {
            try {
                pending = new ArrayList<>(Pattern.decode(text).map(update).inputs());
            } catch (RuntimeException e) {
                pending = new ArrayList<>();
            }
        });
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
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
