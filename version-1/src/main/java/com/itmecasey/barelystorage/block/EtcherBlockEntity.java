package com.itmecasey.barelystorage.block;

import com.itmecasey.barelycore.api.look.SyncedBlockEntity;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.Inventories;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.recipe.Etching;
import com.itmecasey.barelystorage.recipe.EtchingInput;
import com.itmecasey.barelystorage.recipe.EtchingRecipe;
import com.itmecasey.barelystorage.version.ItemBox;
import com.itmecasey.barelystorage.version.Nbt;
import com.itmecasey.barelystorage.version.Removable;
import com.itmecasey.barelystorage.version.StackData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The Etcher at work: spends energy to turn what lies in it into the result, and hands that to what stands next to it. */
public class EtcherBlockEntity extends SyncedBlockEntity implements Removable {
    private static final int HAND_OVER = 8;

    public final EtcherSlots slots = new EtcherSlots() {
        @Override
        protected ServerLevel world() {
            return level instanceof ServerLevel server ? server : null;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            contentsChanged();
        }
    };
    public final ItemBox upgrades = new ItemBox(4) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return takes(stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            EtcherBlockEntity.this.setChanged();
        }
    };
    public final BarelyCoreBattery battery;
    /** Whether it gives results to the blocks around it. */
    private boolean gives = true;
    private int redstone;
    private int done;
    private int spent;
    private boolean look = true;
    @Nullable
    private EtchingRecipe recipe;
    private int age;

    public EtcherBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ETCHER.get(), pos, state);
        int capacity = Settings.getInt("etcher.buffer");
        battery = new BarelyCoreBattery(capacity, capacity, 0, this::setChanged);
    }

    /** Whether its card slots take this. */
    public static boolean takes(ItemStack stack) {
        return stack.getItem() instanceof UpgradeItem card && (card.kind() == UpgradeItem.Kind.SPEED || card.kind() == UpgradeItem.Kind.EFFICIENCY);
    }

    private void contentsChanged() {
        look = true;
        setChanged();
    }

    /** Ticks one result takes, with its Speed cards. */
    public int time() {
        return recipe == null ? 0 : Math.max(1, recipe.time() / (1 + UpgradeItem.count(upgrades, UpgradeItem.Kind.SPEED)));
    }

    /** Energy one result takes, with its Efficiency cards. */
    public int energy() {
        int saved = Math.min(90, UpgradeItem.count(upgrades, UpgradeItem.Kind.EFFICIENCY) * Settings.getInt("etcher.efficiency_percent"));
        return recipe == null ? 0 : (int) (recipe.energy() * (100L - saved) / 100);
    }

    public int done() {
        return done;
    }

    public boolean gives() {
        return gives;
    }

    public void setGives(boolean gives) {
        this.gives = gives;
        setChanged();
    }

    /** 0 ignores redstone, as on every other machine. */
    public int redstone() {
        return redstone;
    }

    public void setRedstone(int redstone) {
        this.redstone = Math.floorMod(redstone, 3);
        setChanged();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, EtcherBlockEntity etcher) {
        boolean active = etcher.work((ServerLevel) level);
        if (etcher.gives && etcher.age++ % HAND_OVER == 0) {
            etcher.handOver();
        }
        boolean online = etcher.battery.amount() > 0;
        if (state.getValue(EtcherBlock.ACTIVE) != active || state.getValue(EtcherBlock.ONLINE) != online) {
            level.setBlock(pos, state.setValue(EtcherBlock.ACTIVE, active).setValue(EtcherBlock.ONLINE, online), Block.UPDATE_CLIENTS);
        }
    }

    /** One tick of etching; whether it did any. */
    private boolean work(ServerLevel level) {
        if (look) {
            look = false;
            EtchingInput input = new EtchingInput(slots.inputs());
            EtchingRecipe now = input.size() == 0 ? null : Etching.all(level).stream().filter(one -> one.matches(input, level)).findFirst().orElse(null);
            if (now != recipe) {
                recipe = now;
                // A world that just loaded goes on where it was; other contents start again.
                if (age > 0) {
                    done = 0;
                    spent = 0;
                }
            }
        }
        age = Math.max(age, 1);
        if (recipe == null || redstone != 0 && level.hasNeighborSignal(worldPosition) != (redstone == Machine.WITH_SIGNAL)) {
            return false;
        }
        ItemStack result = recipe.result().copy();
        ItemStack there = slots.getItem(EtcherSlots.OUT);
        if (!there.isEmpty() && (!StackData.same(there, result) || there.getCount() + result.getCount() > there.getMaxStackSize())) {
            return false;
        }
        int time = time();
        int due = (int) ((long) energy() * Math.min(done + 1, time) / time) - spent;
        if (battery.amount() < Math.max(due, 1)) {
            return false;
        }
        if (due > 0) {
            battery.set(battery.amount() - due);
            spent += due;
        }
        setChanged();
        if (++done < time) {
            return true;
        }
        done = 0;
        spent = 0;
        for (int i = 0; i < EtcherSlots.OUT; i++) {
            ItemStack used = slots.getItem(i);
            if (!used.isEmpty()) {
                Item left = used.getItem().getCraftingRemainingItem();
                used.shrink(1);
                if (left != null) {
                    if (used.isEmpty()) {
                        slots.setItem(i, new ItemStack(left));
                    } else {
                        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), new ItemStack(left));
                    }
                }
            }
        }
        if (there.isEmpty()) {
            slots.setItem(EtcherSlots.OUT, result);
        } else {
            there.grow(result.getCount());
            slots.setChanged();
        }
        return true;
    }

    /** Gives the result to the inventories around it. An Interface puts it in the network. */
    private void handOver() {
        ItemStack result = slots.getItem(EtcherSlots.OUT);
        for (Direction side : Direction.values()) {
            if (result.isEmpty()) {
                return;
            }
            BlockPos at = worldPosition.relative(side);
            ExternalInventory next = level.isLoaded(at) ? Inventories.at(level, at, side.getOpposite()) : null;
            if (next != null) {
                ItemStack rest = next.insert(result.copy(), false);
                if (rest.getCount() != result.getCount()) {
                    result = rest;
                    slots.setItem(EtcherSlots.OUT, rest);
                }
            }
        }
    }

    /** Its look is its block state, so clients need nothing. */
    @Override
    protected void saveForClients(CompoundTag output, HolderLookup.Provider registries) {
    }

    @Override
    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        StackData.save(output, "slots", slots.getItems(), registries);
        StackData.save(output, "upgrades", upgrades.getItems(), registries);
        battery.save(output, "energy");
        output.putBoolean("gives", gives);
        output.putInt("redstone", redstone);
        output.putInt("done", done);
        output.putInt("spent", spent);
    }

    @Override
    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        slots.getItems().clear();
        upgrades.getItems().clear();
        StackData.load(input, "slots", slots.getItems(), registries);
        StackData.load(input, "upgrades", upgrades.getItems(), registries);
        battery.load(input, "energy");
        gives = Nbt.getBoolean(input, "gives", true);
        redstone = Math.floorMod(Nbt.getInt(input, "redstone", 0), 3);
        done = Nbt.getInt(input, "done", 0);
        spent = Nbt.getInt(input, "spent", 0);
        look = true;
    }

    @Override
    public void removing() {
        if (level != null) {
            Containers.dropContents(level, worldPosition, slots);
            Containers.dropContents(level, worldPosition, upgrades);
        }
    }
}
