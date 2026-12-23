package com.itmecasey.barelystorage.version;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

/** The open screen, which moved between Minecraft versions. */
public final class Screens {
    private Screens() {
    }

    public static void open(@Nullable Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    @Nullable
    public static Screen current() {
        return Minecraft.getInstance().gui.screen();
    }
}
