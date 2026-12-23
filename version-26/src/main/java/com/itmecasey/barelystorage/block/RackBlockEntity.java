package com.itmecasey.barelystorage.block;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.look.LookBlockEntity;
import com.itmecasey.barelystorage.Cartridge;
import com.itmecasey.barelystorage.CraftScheduler;
import com.itmecasey.barelystorage.Hardware;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.PowerModel;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.item.BladeItem;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.item.DriveSettings;
import com.itmecasey.barelystorage.item.InfinityDriveItem;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** The Server Rack: drive bays, blade slots, an FE buffer, and the crafting queue when it leads its network. */
public class RackBlockEntity extends LookBlockEntity {
    public static final int DRIVES = 10;
    public static final int BLADES = 4;
    private static final int FORMAT = 2;

    public final Drives drives = new Drives(DRIVES, this::onDrivesChanged);
    public final SimpleContainer blades = new SimpleContainer(BLADES) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem() instanceof BladeItem;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            RackBlockEntity.this.setChanged();
        }
    };
    private final CraftScheduler scheduler = new CraftScheduler();
    private final List<String> log = new ArrayList<>();
    private int energy;
    private boolean online;
    private int age;
    /** What the block shows, see {@link RackLook}. */
    private int[] shown = new int[RackLook.SIZE];

    public RackBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.RACK.get(), pos, state);
    }

    public static int driveBays() {
        return Math.max(4, Math.min(DRIVES, Settings.getInt("rack.drive_bays")));
    }

    public static int bladeSlots() {
        return Math.max(1, Math.min(BLADES, Settings.getInt("rack.blade_slots")));
    }

    public boolean online() {
        return online;
    }

    public CraftScheduler scheduler() {
        return scheduler;
    }

    public List<String> log() {
        return log;
    }

    public void addLog(String line) {
        log.add(line);
        while (log.size() > 8) {
            log.remove(0);
        }
        setChanged();
    }

    // ---- Energy ----

    public int energy() {
        return energy;
    }

    public int maxEnergy() {
        return Settings.getInt("power.buffer");
    }

    public void setEnergy(int value) {
        energy = Math.max(0, Math.min(maxEnergy(), value));
        setChanged();
    }

    public int receive(int amount, boolean simulate) {
        int take = Math.max(0, Math.min(Math.min(amount, Settings.getInt("power.max_receive")), maxEnergy() - energy));
        if (take > 0 && !simulate) {
            energy += take;
            setChanged();
        }
        return take;
    }

    // ---- Hardware and storage ----

    @Nullable
    public Cartridge cart(int slot) {
        drives.rebuild();
        return slot >= 0 && slot < DRIVES && slot < driveBays() ? drives.carts[slot] : null;
    }

    public DriveSettings driveSettings(int slot) {
        return DriveSettings.of(drives.getItem(slot));
    }

    public void setDriveSettings(int slot, DriveSettings settings) {
        ItemStack drive = drives.getItem(slot);
        if (drive.getItem() instanceof CartridgeItem) {
            settings.save(drive);
            drives.setChanged();
        }
    }

    public void markDirty(int slot) {
        drives.dirty[slot] = true;
        setChanged();
    }

    public int cartridgeCount() {
        int n = 0;
        for (int i = 0; i < driveBays(); i++) {
            if (cart(i) != null) {
                n++;
            }
        }
        return n;
    }

    public long used() {
        long n = 0;
        for (int i = 0; i < driveBays(); i++) {
            Cartridge c = cart(i);
            if (c != null) {
                n += c.used();
            }
        }
        return n;
    }

    public long capacity() {
        long n = 0;
        for (int i = 0; i < driveBays(); i++) {
            Cartridge c = cart(i);
            if (c != null) {
                n += c.capacity();
            }
        }
        return n;
    }

    public Hardware hardware() {
        return BladeItem.hardware(blades, bladeSlots());
    }

    private int efficiency;
    private int coreBlades;
    private String announcedError = "";

    /** Counts the Efficiency cards of the network again (done every second, and by tests). */
    public void refreshEfficiency() {
        if (level != null && !level.isClientSide()) {
            StorageNetwork net = StorageNetwork.find(level, worldPosition);
            efficiency = net.efficiencyCards();
            // One rack pays for the blades in the network's Crafting Cores.
            coreBlades = net.leader() == this ? net.coreBlades() : 0;
        }
    }

    public int upkeep() {
        Hardware hw = hardware();
        return PowerModel.withEfficiency(PowerModel.perTick(cartridgeCount(), hw.basicCores(), hw.ramBlades(), hw.quantumCores()) + coreBlades, efficiency);
    }

    void onDrivesChanged() {
        setChanged();
        if (level != null) {
            StorageNetwork.refresh(level, worldPosition);
        }
    }

    // ---- Ticking ----

    public static void serverTick(Level level, BlockPos pos, BlockState state, RackBlockEntity be) {
        be.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        age++;
        if (age % 20 == 1) {
            com.itmecasey.barelystorage.script.ScriptHost.touch(level);
            refreshEfficiency();
        }
        int paid = PowerModel.pay(energy, upkeep());
        boolean on = paid >= 0;
        if (on) {
            energy = paid;
        }
        if (on != online) {
            online = on;
            StorageNetwork.refresh(level, pos);
            com.itmecasey.barelystorage.ScriptEvents.fire(on ? "rack_online" : "rack_offline", "dimension", com.itmecasey.barelystorage.script.ScriptHost.dimension(level),
                    "x", pos.getX(), "y", pos.getY(), "z", pos.getZ());
            if (state.getValue(RackBlock.ONLINE) != on) {
                level.setBlock(pos, state.setValue(RackBlock.ONLINE, on), 3);
            }
            if (!on) {
                addLog("Power lost: rack offline");
            }
        }
        if (age % 5 == 0) {
            refreshLook();
        }
        String error = scheduler.lastError();
        if (!error.equals(announcedError)) {
            announcedError = error;
            if (!error.isEmpty()) {
                com.itmecasey.barelystorage.ScriptEvents.fire("craft_halted", "dimension", com.itmecasey.barelystorage.script.ScriptHost.dimension(level),
                        "x", pos.getX(), "y", pos.getY(), "z", pos.getZ(), "message", error);
            }
        }
        if (age % 5 == 0 && online) {
            StorageNetwork net = StorageNetwork.find(level, pos);
            if (net.leader() == this) {
                scheduler.setHardware(net.hardware(), net);
                scheduler.tick(net);
            }
        }
    }

    // ---- Look ----

    /** Shows what is in the rack now, if that changed. */
    public void refreshLook() {
        int[] now = new int[RackLook.SIZE];
        now[0] = online ? 1 : 0;
        for (int i = 0; i < driveBays(); i++) {
            Cartridge drive = cart(i);
            if (drive != null) {
                now[1 + i] = RackLook.drive(drive.tier(), drive.used() >= drive.capacity() ? 2 : drive.types() >= drive.tier().maxTypes() ? 1 : 0);
            } else if (InfinityDriveItem.holds(drives.getItem(i)) != null) {
                now[1 + i] = RackLook.INFINITY;
            }
        }
        for (int i = 0; i < BLADES; i++) {
            now[1 + DRIVES + i] = blades.getItem(i).getItem() instanceof BladeItem blade ? RackLook.blade(blade.kind()) : 0;
        }
        if (!Arrays.equals(now, shown)) {
            shown = now;
            lookChanged();
        }
    }

    @Override
    public BlockLook look() {
        return RackLook.of(shown, getBlockState().getValue(RackBlock.FACING));
    }

    /** Every model a rack can show. */
    public static List<Identifier> models() {
        return RackLook.models();
    }

    /** Only the look: what the rack holds is for those who open it. */
    @Override
    protected void saveForClients(ValueOutput output) {
        output.putIntArray("shown", shown);
    }

    // ---- Saving ----

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        drives.flushAll();
        output.putInt("format", FORMAT);
        ContainerHelper.saveAllItems(output.child("drives"), drives.getItems());
        ContainerHelper.saveAllItems(output.child("blades"), blades.getItems());
        output.putInt("energy", energy);
        output.putInt("game", Keys.gameVersion());
        output.store("jobs", Codec.STRING.listOf(), scheduler.save());
        output.store("log", Codec.STRING.listOf(), log);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int[] sent = input.getIntArray("shown").orElse(null);
        if (sent != null) {
            if (sent.length == shown.length) {
                shown = sent;
            }
            if (level != null && level.isClientSide()) {
                lookChanged();
            }
            return;
        }
        if (input.getIntOr("format", 1) < FORMAT) {
            // Older versions saved lists without slots, and put equal blades together in one slot, where only one of them worked.
            drives.fromItemList(input.listOrEmpty("drives", ItemStack.OPTIONAL_CODEC));
            blades.fromItemList(input.listOrEmpty("blades", ItemStack.OPTIONAL_CODEC));
            spread(blades);
        } else {
            drives.getItems().clear();
            ContainerHelper.loadAllItems(input.childOrEmpty("drives"), drives.getItems());
            blades.getItems().clear();
            ContainerHelper.loadAllItems(input.childOrEmpty("blades"), blades.getItems());
        }
        drives.rebuild();
        energy = input.getIntOr("energy", 0);
        input.read("jobs", Codec.STRING.listOf()).ifPresent(lines -> scheduler.load(lines, Keys.since(input.getIntOr("game", Keys.FIRST_VERSION))));
        log.clear();
        input.read("log", Codec.STRING.listOf()).ifPresent(log::addAll);
        if (level != null) {
            StorageNetwork.refresh(level, worldPosition);
        }
    }

    /** Moves blades of a stack into the free slots. What finds no slot stays in the stack. */
    private static void spread(SimpleContainer blades) {
        for (int free = 0; free < blades.getContainerSize(); free++) {
            for (int from = 0; from < blades.getContainerSize() && blades.getItem(free).isEmpty(); from++) {
                if (blades.getItem(from).getCount() > 1) {
                    blades.getItems().set(free, blades.getItem(from).split(1));
                }
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            drives.flushAll();
            Containers.dropContents(level, pos, drives);
            Containers.dropContents(level, pos, blades);
        }
        StorageNetwork.changed(level, worldPosition);
    }

    /** The drive bays: a container whose cartridge stacks stay in step with the cartridges the network works on. */
    public static final class Drives extends SimpleContainer {
        private final Runnable changed;
        final Cartridge[] carts;
        final boolean[] dirty;
        private final ItemStack[] seen;

        Drives(int size, Runnable changed) {
            super(size);
            this.changed = changed;
            carts = new Cartridge[size];
            dirty = new boolean[size];
            seen = new ItemStack[size];
            Arrays.fill(seen, ItemStack.EMPTY);
        }

        void rebuild() {
            for (int i = 0; i < carts.length; i++) {
                ItemStack s = super.getItem(i);
                if (s.isEmpty()) {
                    carts[i] = null;
                    dirty[i] = false;
                    seen[i] = s;
                } else if (s != seen[i]) {
                    seen[i] = s;
                    carts[i] = s.getItem() instanceof CartridgeItem ci ? CartridgeItem.read(s, ci.tier()) : null;
                    dirty[i] = false;
                }
            }
        }

        void flush(int slot) {
            if (dirty[slot] && carts[slot] != null) {
                CartridgeItem.write(super.getItem(slot), carts[slot]);
                dirty[slot] = false;
            }
        }

        void flushAll() {
            for (int i = 0; i < carts.length; i++) {
                flush(i);
            }
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot < driveBays() && (stack.getItem() instanceof CartridgeItem || stack.getItem() instanceof InfinityDriveItem);
        }

        @Override
        public ItemStack getItem(int slot) {
            flush(slot);
            return super.getItem(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            flush(slot);
            return super.removeItem(slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            flush(slot);
            return super.removeItemNoUpdate(slot);
        }

        @Override
        public void setChanged() {
            rebuild();
            super.setChanged();
            changed.run();
        }
    }
}
