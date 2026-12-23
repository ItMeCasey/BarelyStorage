package com.itmecasey.barelystorage.version;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.ItemStack;

/** Places for items, whose list can be read and written without anyone being told. Both 1.x versions have this class with the same names. */
public class ItemBox extends SimpleContainer {
    /** The game keeps its own list to itself in this version, so everything that uses it is here again. */
    private final NonNullList<ItemStack> stacks;

    public ItemBox(int size) {
        super(size);
        stacks = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    public NonNullList<ItemStack> getItems() {
        return stacks;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        stacks.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack out = ContainerHelper.removeItem(stacks, slot, amount);
        if (!out.isEmpty()) {
            setChanged();
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return stacks.set(slot, ItemStack.EMPTY);
    }

    @Override
    public List<ItemStack> removeAllItems() {
        List<ItemStack> out = new ArrayList<>(stacks);
        out.removeIf(ItemStack::isEmpty);
        clearContent();
        return out;
    }

    @Override
    public boolean canAddItem(ItemStack stack) {
        return stacks.stream().anyMatch(here -> here.isEmpty() || StackData.same(here, stack) && here.getCount() < here.getMaxStackSize());
    }

    @Override
    public boolean isEmpty() {
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public void clearContent() {
        stacks.clear();
        setChanged();
    }

    @Override
    public void fillStackedContents(StackedContents contents) {
        stacks.forEach(contents::accountStack);
    }

    @Override
    public String toString() {
        return stacks.toString();
    }
}
