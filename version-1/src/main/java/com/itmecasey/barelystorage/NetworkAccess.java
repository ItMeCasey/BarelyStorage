package com.itmecasey.barelystorage;

import com.itmecasey.barelycore.api.pipe.PipeNetworks;
import com.itmecasey.barelystorage.version.Ids;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What pipes of other mods get to see of storage networks, through Barely Core. */
final class NetworkAccess implements PipeNetworks.Provider {
    @Override
    public boolean joins(Level level, BlockPos pos, Direction side) {
        return NetLink.joins(level, pos, side);
    }

    @Override
    public PipeNetworks.Items items(Level level, BlockPos pos) {
        return new Items(StorageNetwork.find(level, pos));
    }

    @Override
    public void changed(Level level, BlockPos pos) {
        StorageNetwork.changed(level, pos);
    }

    private record Items(StorageNetwork network) implements PipeNetworks.Items {
        @Override
        public boolean online() {
            return network.online();
        }

        @Override
        public ItemStack peek(Predicate<ResourceLocation> item, int max) {
            for (Map.Entry<ItemKey, Long> entry : network.pool().view().entrySet()) {
                ItemKey key = entry.getKey();
                if (entry.getValue() <= 0 || !Keys.exists(key, network.registries()) || !item.test(Ids.parse(key.id()))) {
                    continue;
                }
                long can = network.pool().extract(key, (int) Math.min(Math.min(max, entry.getValue()), Keys.maxStack(key, network.registries())), true);
                if (can > 0) {
                    return Keys.stack(key, (int) can, network.registries());
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack extract(ItemStack wanted) {
            return network.extract(Keys.of(wanted, network.registries()), wanted.getCount());
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate) {
            if (!simulate) {
                return network.insert(stack);
            }
            int in = network.online() && !stack.isEmpty()
                    ? (int) network.pool().insert(Keys.of(stack, network.registries()), stack.getCount(), true) : 0;
            return stack.copyWithCount(stack.getCount() - in);
        }

        @Override
        public boolean same(PipeNetworks.Items other) {
            return other instanceof Items items && network == items.network;
        }
    }
}
