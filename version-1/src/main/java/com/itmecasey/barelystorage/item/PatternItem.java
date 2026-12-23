package com.itmecasey.barelystorage.item;

import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.version.ModItem;
import com.itmecasey.barelystorage.version.Nbt;
import com.itmecasey.barelystorage.version.StackData;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** A circuit pattern: blank, or encoded with a crafting or processing recipe in its custom data. */
public class PatternItem extends ModItem {
    public enum Type { BLANK, CRAFTING, PROCESSING }

    private final Type type;

    public PatternItem(Type type, Properties properties) {
        super(properties.stacksTo(64));
        this.type = type;
    }

    public Type type() {
        return type;
    }

    public static void write(ItemStack stack, Pattern pattern) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("game", Keys.gameVersion());
        tag.putString("p", pattern.encode());
        StackData.set(stack, tag);
        StackData.single(stack);
    }

    @Nullable
    public static Pattern read(ItemStack stack) {
        if (!(stack.getItem() instanceof PatternItem item) || item.type == Type.BLANK) {
            return null;
        }
        CompoundTag data = StackData.get(stack);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data;
        String text = Nbt.getString(tag, "p", "");
        try {
            return text.isEmpty() ? null : Pattern.decode(text).map(Keys.since(Nbt.getInt(tag, "game", Keys.FIRST_VERSION)));
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    protected void describe(ItemStack stack, HolderLookup.Provider registries, Consumer<Component> out) {
        Pattern p = read(stack);
        if (p == null) {
            return;
        }
        for (Pattern.Stack in : p.inputs()) {
            out.accept(Component.translatable("tooltip.barelystorage.pattern_in", in.count(), name(in)));
        }
        for (Pattern.Stack o : p.outputs()) {
            out.accept(Component.translatable("tooltip.barelystorage.pattern_out", o.count(), name(o)));
        }
    }

    private static Component name(Pattern.Stack s) {
        String id = s.key().id();
        int colon = id.indexOf(':');
        String ns = colon < 0 ? "minecraft" : id.substring(0, colon);
        String path = colon < 0 ? id : id.substring(colon + 1);
        return Component.translatable("item." + ns + "." + path);
    }
}
