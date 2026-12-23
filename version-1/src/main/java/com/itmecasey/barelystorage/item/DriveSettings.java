package com.itmecasey.barelystorage.item;

import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Priority;
import com.itmecasey.barelystorage.version.Nbt;
import com.itmecasey.barelystorage.version.StackData;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What a drive takes, and before which others. It is saved on the drive, so it goes where the drive goes.
 *
 * @param filter {@link #SLOTS} places, null where nothing is set
 * @param denies whether the filter names what stays out
 */
public record DriveSettings(int priority, List<@Nullable ItemKey> filter, boolean denies) {
    public static final int SLOTS = 9;
    private static final String TAG = "settings";
    public static final DriveSettings NONE = new DriveSettings(Priority.NORMAL, java.util.Collections.nCopies(SLOTS, null), false);

    /** Whether an item may go in. What is in the drive always comes out. */
    public boolean accepts(ItemKey key) {
        return filter.stream().allMatch(Objects::isNull) || filter.contains(key) != denies;
    }

    public DriveSettings with(int slot, @Nullable ItemKey key) {
        List<ItemKey> changed = new ArrayList<>(filter);
        changed.set(slot, key);
        return new DriveSettings(priority, changed, denies);
    }

    public static DriveSettings of(ItemStack drive) {
        CompoundTag data = StackData.get(drive);
        CompoundTag tag = data == null ? null : data;
        if (tag == null || !tag.contains(TAG)) {
            return NONE;
        }
        CompoundTag saved = tag.getCompound(TAG);
        UnaryOperator<ItemKey> update = Keys.since(Nbt.getInt(tag, "game", Keys.FIRST_VERSION));
        List<ItemKey> filter = new ArrayList<>();
        ListTag list = Nbt.getList(saved, "filter");
        for (int i = 0; i < SLOTS; i++) {
            String text = list.getString(i);
            filter.add(text.isEmpty() ? null : update.apply(ItemKey.decode(text)));
        }
        return new DriveSettings(Priority.clamp(Nbt.getInt(saved, "priority", 0)), filter, Nbt.getBoolean(saved, "denies", false));
    }

    public void save(ItemStack drive) {
        CompoundTag data = StackData.get(drive);
        CompoundTag tag = data == null ? new CompoundTag() : data;
        if (equals(NONE)) {
            tag.remove(TAG);
        } else {
            CompoundTag saved = new CompoundTag();
            saved.putInt("priority", priority);
            saved.putBoolean("denies", denies);
            ListTag list = new ListTag();
            filter.forEach(key -> list.add(StringTag.valueOf(key == null ? "" : key.encode())));
            saved.put("filter", list);
            tag.put(TAG, saved);
            if (data == null) {
                tag.putInt("game", Keys.gameVersion());
            }
        }
        if (tag.isEmpty()) {
            StackData.set(drive, null);
        } else {
            StackData.set(drive, tag);
        }
    }
}
