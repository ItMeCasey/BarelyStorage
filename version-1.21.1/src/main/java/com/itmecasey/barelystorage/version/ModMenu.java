package com.itmecasey.barelystorage.version;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.jetbrains.annotations.Nullable;

/** A menu whose shift-clicks respect how much a slot takes. Both 1.x versions have this class with the same names. */
public abstract class ModMenu extends AbstractContainerMenu {
    protected ModMenu(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }
}
