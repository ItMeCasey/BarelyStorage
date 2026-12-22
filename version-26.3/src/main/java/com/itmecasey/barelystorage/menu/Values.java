package com.itmecasey.barelystorage.menu;

import java.util.function.IntUnaryOperator;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/** Whole numbers a menu shows. The game sends 16 bits of each value, so every number here takes two. */
public final class Values {
    private final ContainerData data;

    private Values(ContainerData data) {
        this.data = data;
    }

    static Values client(int count) {
        return new Values(new SimpleContainerData(count * 2));
    }

    static Values server(int count, IntUnaryOperator value) {
        return new Values(new ContainerData() {
            @Override
            public int get(int index) {
                int number = value.applyAsInt(index / 2);
                return index % 2 == 0 ? number >>> 16 : number & 0xFFFF;
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return count * 2;
            }
        });
    }

    ContainerData data() {
        return data;
    }

    public int get(int index) {
        return data.get(index * 2) << 16 | data.get(index * 2 + 1) & 0xFFFF;
    }
}
