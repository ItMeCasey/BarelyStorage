package com.itmecasey.barelystorage.dev;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;

/** What the screenshot tour needs from the client and where this Minecraft version keeps it. */
final class DevView {
    private DevView() {
    }

    static boolean loading() {
        return Minecraft.getInstance().gui.overlay() != null;
    }

    static void clearMessages() {
        Minecraft.getInstance().gui.hud.getChat().clearMessages(false);
        Minecraft.getInstance().gui.toastManager().clear();
    }

    static RenderTarget frame() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget();
    }

    static void hud(boolean hidden) {
        if (Minecraft.getInstance().gui.hud.isHidden() != hidden) {
            Minecraft.getInstance().gui.hud.toggle();
        }
    }
}
