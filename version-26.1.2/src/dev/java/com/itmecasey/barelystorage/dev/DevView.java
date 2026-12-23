package com.itmecasey.barelystorage.dev;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;

/** What the screenshot tour needs from the client and where this Minecraft version keeps it. */
final class DevView {
    private DevView() {
    }

    static boolean loading() {
        return Minecraft.getInstance().getOverlay() != null;
    }

    static void clearMessages() {
        Minecraft.getInstance().gui.getChat().clearMessages(false);
        Minecraft.getInstance().getToastManager().clear();
    }

    static RenderTarget frame() {
        return Minecraft.getInstance().getMainRenderTarget();
    }

    static void hud(boolean hidden) {
        Minecraft.getInstance().options.hideGui = hidden;
    }
}
