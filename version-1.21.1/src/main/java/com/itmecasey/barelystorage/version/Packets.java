package com.itmecasey.barelystorage.version;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.ModContent;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** How packets are declared, and stacks and texts in them. Both 1.x versions have this class with the same names. */
public final class Packets {
    /** A stack a player sends, which is checked. */
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> SENT = ItemStack.validatedStreamCodec(ItemStack.OPTIONAL_STREAM_CODEC);

    /** One of the mod's packets. */
    public interface Payload extends CustomPacketPayload {
        Kind<?> kind();

        @Override
        default Type<? extends CustomPacketPayload> type() {
            return kind().type;
        }
    }

    /** A kind of packet: its id, and how it is written and read. */
    public static final class Kind<T extends Payload> {
        private final CustomPacketPayload.Type<T> type;
        private final StreamCodec<RegistryFriendlyByteBuf, T> codec;

        private Kind(String name, BiConsumer<FriendlyByteBuf, T> write, Function<FriendlyByteBuf, T> read) {
            this.type = new CustomPacketPayload.Type<>(ModContent.id(name));
            this.codec = StreamCodec.of(write::accept, read::apply);
        }

        public void write(FriendlyByteBuf buf, T payload) {
            codec.encode((RegistryFriendlyByteBuf) buf, payload);
        }

        public T read(FriendlyByteBuf buf) {
            return codec.decode((RegistryFriendlyByteBuf) buf);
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
        return new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), registries);
    }

    public static void stack(FriendlyByteBuf buf, ItemStack stack) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, stack);
    }

    public static ItemStack stack(FriendlyByteBuf buf) {
        return ItemStack.OPTIONAL_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
    }

    /** Reads a stack a player sent. */
    public static ItemStack sent(FriendlyByteBuf buf) {
        return SENT.decode((RegistryFriendlyByteBuf) buf);
    }

    public static void text(FriendlyByteBuf buf, Component text) {
        ComponentSerialization.STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, text);
    }

    public static Component text(FriendlyByteBuf buf) {
        return ComponentSerialization.STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
    }
}
