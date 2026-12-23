package com.itmecasey.barelystorage.version;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.barelystorage.ModContent;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** How packets are declared, and stacks and texts in them. Both 1.x versions have this class with the same names. */
public final class Packets {
    /** One of the mod's packets. */
    public interface Payload extends BarelyCorePayload {
        Kind<?> kind();

        @Override
        default PayloadType<? extends BarelyCorePayload> type() {
            return kind().type;
        }
    }

    /** A kind of packet: its id, and how it is written and read. */
    public static final class Kind<T extends Payload> {
        private final PayloadType<T> type;
        private final PayloadCodec<T> codec;

        private Kind(String name, BiConsumer<FriendlyByteBuf, T> write, Function<FriendlyByteBuf, T> read) {
            this.type = new PayloadType<>(ModContent.id(name));
            this.codec = PayloadCodec.of(write, read);
        }

        public void write(FriendlyByteBuf buf, T payload) {
            codec.encode(buf, payload);
        }

        public T read(FriendlyByteBuf buf) {
            return codec.decode(buf);
        }
    }

    private Packets() {
    }

    public static <T extends Payload> Kind<T> kind(String name, BiConsumer<FriendlyByteBuf, T> write, Function<FriendlyByteBuf, T> read) {
        return new Kind<>(name, write, read);
    }

    public static <T extends Payload> void toClient(Kind<T> kind, BiConsumer<T, Player> handler) {
        BarelyCorePayloads.playToClient(kind.type, kind.codec, handler::accept);
    }

    public static <T extends Payload> void toServer(Kind<T> kind, BiConsumer<T, ServerPlayer> handler) {
        BarelyCorePayloads.playToServer(kind.type, kind.codec, handler::accept);
    }

    /** An empty buffer like the ones packets are written to. */
    public static FriendlyByteBuf buffer(RegistryAccess registries) {
        return new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
    }

    /** The game writes an amount as one byte, which is too small for some of ours. */
    public static void stack(FriendlyByteBuf buf, ItemStack stack) {
        buf.writeVarInt(stack.getCount());
        if (!stack.isEmpty()) {
            buf.writeItem(stack.copyWithCount(1));
        }
    }

    public static ItemStack stack(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        return count <= 0 ? ItemStack.EMPTY : buf.readItem().copyWithCount(count);
    }

    /** Reads a stack a player sent. */
    public static ItemStack sent(FriendlyByteBuf buf) {
        ItemStack stack = stack(buf);
        return stack.getCount() > stack.getMaxStackSize() ? stack.copyWithCount(stack.getMaxStackSize()) : stack;
    }

    public static void text(FriendlyByteBuf buf, Component text) {
        buf.writeComponent(text);
    }

    public static Component text(FriendlyByteBuf buf) {
        return buf.readComponent();
    }
}
