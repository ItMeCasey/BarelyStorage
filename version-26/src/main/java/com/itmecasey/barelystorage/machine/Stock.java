package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.StorageNetwork;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * What an Interface offers the blocks around it: nine slots it keeps filled from the network with chosen amounts, for them to take
 * from, and nine more that take anything in and are emptied into the network.
 */
public final class Stock implements WorldlyContainer {
    public static final int SLOTS = 9;
    /** The most of one item a slot keeps. */
    public static final int LIMIT = 1024;
    private static final int[] ALL = java.util.stream.IntStream.range(0, SLOTS * 2).toArray();

    private final InterfaceMachine owner;
    /** What each slot should have, and how much of it. */
    private final ItemKey[] wanted = new ItemKey[SLOTS];
    private final int[] target = new int[SLOTS];
    private final ItemStack[] held = new ItemStack[SLOTS * 2];

    Stock(InterfaceMachine owner) {
        this.owner = owner;
        java.util.Arrays.fill(held, ItemStack.EMPTY);
    }

    @Nullable
    public ItemKey wanted(int slot) {
        return wanted[slot];
    }

    public int target(int slot) {
        return target[slot];
    }

    /** What a stock slot holds now. */
    public int amount(int slot) {
        return held[slot].getCount();
    }

    /** Sets what a slot keeps; an amount of 0 clears it. What it holds goes back to the network. */
    public void want(int slot, @Nullable ItemKey key, int amount) {
        wanted[slot] = amount <= 0 ? null : key;
        target[slot] = wanted[slot] == null ? 0 : Math.min(LIMIT, amount);
        owner.changed();
    }

    /** Stocks up, hands back what is too much, and stores what was put in. Moves at most {@code budget} items each way. */
    void work(StorageNetwork net, int budget) {
        if (!net.online()) {
            return;
        }
        HolderLookup.Provider registries = net.registries();
        boolean moved = false;
        for (int i = SLOTS; i < held.length; i++) {
            if (!held[i].isEmpty()) {
                ItemStack rest = net.importStack(held[i]);
                moved |= rest.getCount() != held[i].getCount();
                held[i] = rest;
            }
        }
        int in = budget;
        int out = budget;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack has = held[i];
            boolean same = wanted[i] != null && (has.isEmpty() || Keys.of(has, registries).equals(wanted[i]));
            int keep = same ? target[i] : 0;
            if (has.getCount() > keep) {
                int give = Math.min(Math.min(out, has.getMaxStackSize()), has.getCount() - keep);
                if (give > 0) {
                    int back = give - net.insert(has.copyWithCount(give)).getCount();
                    out -= back;
                    has.shrink(back);
                    held[i] = has.isEmpty() ? ItemStack.EMPTY : has;
                    moved |= back > 0;
                }
            } else if (has.getCount() < keep && in > 0) {
                ItemStack got = net.extract(wanted[i], Math.min(in, keep - has.getCount()));
                if (!got.isEmpty()) {
                    in -= got.getCount();
                    if (has.isEmpty()) {
                        held[i] = got;
                    } else {
                        has.grow(got.getCount());
                    }
                    moved = true;
                }
            }
        }
        if (moved) {
            owner.changed();
        }
    }

    void save(ValueOutput output) {
        ValueOutput.TypedOutputList<ItemStack> in = output.list("inbox", ItemStack.CODEC);
        for (int i = SLOTS; i < held.length; i++) {
            if (!held[i].isEmpty()) {
                in.add(held[i]);
            }
        }
        ValueOutput.ValueOutputList slots = output.childrenList("stock");
        for (int i = 0; i < SLOTS; i++) {
            if (wanted[i] == null && held[i].isEmpty()) {
                continue;
            }
            ValueOutput slot = slots.addChild();
            slot.putInt("slot", i);
            if (wanted[i] != null) {
                slot.putString("wanted", wanted[i].encode());
                slot.putInt("target", target[i]);
            }
            if (!held[i].isEmpty()) {
                // A slot holds more than a saved stack may.
                slot.store("item", ItemStack.CODEC, held[i].copyWithCount(1));
                slot.putInt("count", held[i].getCount());
            }
        }
    }

    void load(ValueInput input, java.util.function.UnaryOperator<ItemKey> update) {
        java.util.Arrays.fill(held, ItemStack.EMPTY);
        java.util.Arrays.fill(wanted, null);
        java.util.Arrays.fill(target, 0);
        int free = SLOTS;
        for (ItemStack stack : input.listOrEmpty("inbox", ItemStack.CODEC)) {
            if (free < held.length) {
                held[free++] = stack;
            }
        }
        for (ValueInput slot : input.childrenListOrEmpty("stock")) {
            int i = slot.getIntOr("slot", -1);
            if (i < 0 || i >= SLOTS) {
                continue;
            }
            slot.getString("wanted").ifPresent(text -> {
                wanted[i] = update.apply(ItemKey.decode(text));
                target[i] = Math.clamp(slot.getIntOr("target", 1), 1, LIMIT);
            });
            int count = slot.getIntOr("count", 1);
            slot.read("item", ItemStack.CODEC).ifPresent(stack -> held[i] = stack.copyWithCount(count));
        }
    }

    void contents(Consumer<ItemStack> into) {
        for (int i = 0; i < held.length; i++) {
            while (!held[i].isEmpty()) {
                into.accept(held[i].split(held[i].getMaxStackSize()));
            }
            held[i] = ItemStack.EMPTY;
        }
    }

    // ---- What hoppers, pipes and machines see ----

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot >= SLOTS && (side == null || owner.takesIn(side)) && owner.hasRoom(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot < SLOTS && owner.givesOut(side);
    }

    @Override
    public int getContainerSize() {
        return held.length;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : held) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return held[slot];
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack out = held[slot].split(amount);
        setChanged();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack out = held[slot];
        held[slot] = ItemStack.EMPTY;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        held[slot] = stack;
        setChanged();
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getMaxStackSize();
    }

    @Override
    public void setChanged() {
        owner.changed();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        java.util.Arrays.fill(held, ItemStack.EMPTY);
        setChanged();
    }
}
