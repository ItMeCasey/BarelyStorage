package com.itmecasey.barelystorage.dev;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What the development tools need of this Minecraft version. Both 1.x versions have this class with the same names. */
final class Mc {
    private Mc() {
    }

    static CompoundTag save(BlockEntity entity, ServerLevel level) {
        return entity.saveWithoutMetadata();
    }

    static void load(BlockEntity entity, CompoundTag saved, ServerLevel level) {
        entity.load(saved);
    }

    static CompoundTag update(BlockEntity entity, ServerLevel level) {
        return entity.getUpdateTag();
    }

    static ServerPlayer player(ServerLevel level) {
        return new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "selftest"));
    }

    static void name(ItemStack stack, Component name) {
        stack.setHoverName(name);
    }

    static boolean named(ItemStack stack, String name) {
        return stack.hasCustomHoverName() && stack.getHoverName().getString().equals(name);
    }
}
