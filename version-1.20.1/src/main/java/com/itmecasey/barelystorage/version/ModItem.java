package com.itmecasey.barelystorage.version;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** An item with lines of its own under its name. */
public abstract class ModItem extends Item {
    protected ModItem(Properties properties) {
        super(properties);
    }

    protected abstract void describe(ItemStack stack, @Nullable HolderLookup.Provider registries, Consumer<Component> out);

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        describe(stack, level == null ? null : level.registryAccess(), lines::add);
    }
}
