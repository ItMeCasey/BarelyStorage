package com.itmecasey.barelystorage.block;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.look.LookBlockEntity;
import com.itmecasey.barelystorage.Cartridge;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.StoragePool;
import com.itmecasey.barelystorage.item.DriveSettings;
import com.itmecasey.barelystorage.version.Nbt;
import com.itmecasey.barelystorage.version.Removable;
import com.itmecasey.barelystorage.version.StackData;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The Drive Dock: holds one drive that is not part of the network, and moves items between the two. */
public class DriveDockBlockEntity extends LookBlockEntity implements Removable {
    /** The modes: from the network into the drive, nothing, and from the drive into the network. */
    public static final int FILL = 0;
    public static final int STOP = 1;
    public static final int EMPTY = 2;

    public final RackBlockEntity.Drives drive = new RackBlockEntity.Drives(1, this::setChanged);
    private int mode = STOP;
    /** What the block shows: 1 when online, and 0 or 1 + the drive's size times two. */
    private int shown;
    private int age;

    public DriveDockBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DRIVE_DOCK.get(), pos, state);
    }

    @Nullable
    public Cartridge cart() {
        drive.rebuild();
        return drive.carts[0];
    }

    public int mode() {
        return mode;
    }

    public void setMode(int mode) {
        this.mode = Mth.clamp(mode, FILL, EMPTY);
        setChanged();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, DriveDockBlockEntity dock) {
        dock.work();
        Cartridge cart = dock.cart();
        if (dock.age++ % 5 == 0) {
            boolean on = StorageNetwork.find(level, pos).online();
            if (state.getValue(DriveDockBlock.ONLINE) != on) {
                level.setBlock(pos, state.setValue(DriveDockBlock.ONLINE, on), 3);
            }
            int now = (on ? 1 : 0) + 2 * (cart == null ? 0 : 1 + cart.tier().ordinal());
            if (now != dock.shown) {
                dock.shown = now;
                dock.lookChanged();
            }
        }
    }

    /** One tick of its mode. It stops by itself when it is done or nothing more fits. */
    public void work() {
        Cartridge cart = cart();
        if (mode != STOP && cart != null && level != null) {
            StorageNetwork net = StorageNetwork.find(level, worldPosition);
            if (net.online() && move(net, cart) == 0) {
                setMode(STOP);
            }
        }
    }

    /** One tick of filling or emptying; how many items it moved. */
    private long move(StorageNetwork net, Cartridge cart) {
        long left = Settings.getInt("dock.items_per_tick");
        long before = left;
        StoragePool pool = net.pool();
        DriveSettings settings = DriveSettings.of(drive.getItem(0));
        for (Map.Entry<ItemKey, Long> entry : List.copyOf((mode == FILL ? pool.view() : cart.view()).entrySet())) {
            ItemKey key = entry.getKey();
            long amount = Math.min(left, entry.getValue());
            if (mode == FILL) {
                amount = settings.accepts(key) ? cart.insert(key, amount, true) : 0;
                if (amount > 0) {
                    cart.insert(key, amount = pool.extract(key, amount, false), false);
                }
            } else if (amount > 0) {
                cart.extract(key, amount = pool.insert(key, amount, false), false);
            }
            left -= amount;
            if (left <= 0) {
                break;
            }
        }
        if (left < before) {
            drive.dirty[0] = true;
            setChanged();
        }
        return before - left;
    }

    @Override
    public BlockLook look() {
        return RackLook.dock((shown & 1) != 0, shown / 2 - 1, getBlockState().getValue(DriveDockBlock.FACING));
    }

    /** Every model a dock can show. */
    public static List<ResourceLocation> models() {
        return RackLook.dockModels();
    }

    /** Only the look: what it holds is for those who open it. */
    @Override
    protected void saveForClients(CompoundTag output, HolderLookup.Provider registries) {
        output.putInt("shown", shown);
    }

    @Override
    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        drive.flushAll();
        StackData.save(output, "drive", drive.getItems(), registries);
        output.putInt("mode", mode);
    }

    @Override
    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        int sent = Nbt.getInt(input, "shown", -1);
        if (sent >= 0) {
            shown = sent;
            if (level != null && level.isClientSide()) {
                lookChanged();
            }
            return;
        }
        drive.getItems().clear();
        StackData.load(input, "drive", drive.getItems(), registries);
        drive.rebuild();
        mode = Mth.clamp(Nbt.getInt(input, "mode", STOP), FILL, EMPTY);
    }

    @Override
    public void removing() {
        if (level != null) {
            drive.flushAll();
            Containers.dropContents(level, worldPosition, drive);
        }
        StorageNetwork.changed(level, worldPosition);
    }
}
