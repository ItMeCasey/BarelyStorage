package com.itmecasey.barelystorage.item;

import com.itmecasey.barelycore.api.pipe.SidePartItem;
import com.itmecasey.barelycore.api.pipe.SidePartType;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;

/** The item of a pipe part. It is named like a block, as in the versions where parts were blocks. */
public class PartItem extends SidePartItem {
    private String name;

    public PartItem(Supplier<SidePartType> type, Properties properties) {
        super(type, properties);
    }

    @Override
    protected String getOrCreateDescriptionId() {
        if (name == null) {
            name = Util.makeDescriptionId("block", BuiltInRegistries.ITEM.getKey(this));
        }
        return name;
    }
}
