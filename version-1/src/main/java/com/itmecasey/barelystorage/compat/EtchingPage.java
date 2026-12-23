package com.itmecasey.barelystorage.compat;

import com.itmecasey.barelystorage.recipe.Etching;
import com.itmecasey.barelystorage.version.Ids;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** How the Etcher's page looks in every recipe viewer. */
public final class EtchingPage {
    /** Viewers ask for this while mods still load, so it must not touch ModContent. */
    public static final ResourceLocation ID = Ids.of("barelystorage", "etching");
    public static final int WIDTH = 140;
    public static final int HEIGHT = 40;
    public static final int ARROW = 68;
    public static final int OUT = 104;
    public static final int TOP = 4;
    public static final int LINE = 28;

    private EtchingPage() {
    }

    public static Component title() {
        return Component.translatable("block.barelystorage.etcher");
    }

    /** The left edge of an ingredient's slot; fewer ingredients stand closer to the arrow. */
    public static int in(int index, int count) {
        return ARROW - 6 - (count - index) * 18;
    }

    public static Component line(Etching.Entry entry) {
        return Component.translatable("gui.barelystorage.etching", String.format(Locale.ROOT, "%,d", entry.energy()), String.format(Locale.ROOT, "%.1f", entry.time() / 20.0));
    }
}
