package com.itmecasey.barelystorage.block;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.look.LookBlockEntity;
import com.itmecasey.barelystorage.Hardware;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.item.BladeItem;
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

/** The Crafting Core: twelve blades that add their threads and RAM to the network. The racks pay for their power. */
public class CraftingCoreBlockEntity extends LookBlockEntity {
    public static final int BLADES = 12;

    public final SimpleContainer blades = new SimpleContainer(BLADES) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem() instanceof BladeItem;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CraftingCoreBlockEntity.this.setChanged();
        }
    };
    private int[] shown = new int[1 + BLADES];
    private int age;

    public CraftingCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CRAFTING_CORE.get(), pos, state);
    }

    public Hardware hardware() {
        return BladeItem.hardware(blades, BLADES);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CraftingCoreBlockEntity core) {
        if (core.age++ % 5 != 0) {
            return;
        }
        boolean on = StorageNetwork.find(level, pos).online();
        if (state.getValue(CraftingCoreBlock.ONLINE) != on) {
            level.setBlock(pos, state.setValue(CraftingCoreBlock.ONLINE, on), 3);
        }
        core.refreshLook(on);
    }

    private void refreshLook(boolean on) {
        int[] now = new int[1 + BLADES];
        now[0] = on ? 1 : 0;
        for (int i = 0; i < BLADES; i++) {
            now[1 + i] = blades.getItem(i).getItem() instanceof BladeItem blade ? RackLook.blade(blade.kind()) : 0;
        }
        if (!Arrays.equals(now, shown)) {
            shown = now;
            lookChanged();
        }
    }

    @Override
    public BlockLook look() {
        return RackLook.core(shown, getBlockState().getValue(CraftingCoreBlock.FACING));
    }

    /** Every model a Crafting Core can show. */
    public static List<Identifier> models() {
        return RackLook.coreModels();
    }

    /** Only the look: what it holds is for those who open it. */
    @Override
    protected void saveForClients(ValueOutput output) {
        output.putIntArray("shown", shown);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.child("blades"), blades.getItems());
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
        blades.getItems().clear();
        ContainerHelper.loadAllItems(input.childOrEmpty("blades"), blades.getItems());
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropContents(level, pos, blades);
        }
        StorageNetwork.changed(level, worldPosition);
    }
}
