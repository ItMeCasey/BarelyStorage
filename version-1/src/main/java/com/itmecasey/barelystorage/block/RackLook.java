package com.itmecasey.barelystorage.block;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Tier;
import com.itmecasey.barelystorage.item.BladeItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** What a rack looks like: its own model, and every drive with its light and every blade in the place it has in the screen. */
final class RackLook {
    /** The light of a drive: it has room, no room for another type, or no room at all. */
    static final String[] LIGHTS = {"ok", "types", "full"};
    /** An Infinity Drive, after the sizes. */
    static final int INFINITY = 1 + Tier.values().length * LIGHTS.length;
    private static final String[] BLADES = {"basic", "ram", "quantum"};
    private static final int[] BLADE_KINDS = {BladeItem.Kind.BASIC_CORE.ordinal(), BladeItem.Kind.RAM_BLADE.ordinal(), BladeItem.Kind.QUANTUM_CORE.ordinal()};
    /** One number that says it all: online, then per slot 0 for empty or 1 + what is in it. */
    static final int SIZE = 1 + RackBlockEntity.DRIVES + RackBlockEntity.BLADES;

    private RackLook() {
    }

    static int drive(Tier tier, int light) {
        return 1 + tier.ordinal() * LIGHTS.length + light;
    }

    static int blade(BladeItem.Kind kind) {
        for (int i = 0; i < BLADE_KINDS.length; i++) {
            if (BLADE_KINDS[i] == kind.ordinal()) {
                return 1 + i;
            }
        }
        return 0;
    }

    static BlockLook of(int[] shown, Direction facing) {
        List<BlockLook.Piece> pieces = new ArrayList<>();
        boolean on = shown[0] != 0;
        pieces.add(model("server_rack_" + (on ? "on" : "off"), facing));
        for (int i = 0; i < RackBlockEntity.DRIVES; i++) {
            int drive = shown[1 + i] - 1;
            boolean endless = drive == INFINITY - 1;
            if (endless || drive >= 0 && drive < Tier.values().length * LIGHTS.length) {
                double dx = -5.9 * (i / 5);
                double dy = -1.84 * (i % 5);
                pieces.add(model("rack/drive_" + (endless ? "infinity" : Tier.values()[drive / LIGHTS.length].id()), facing).moved(dx, dy, 0));
                pieces.add(model("rack/light_" + (on ? LIGHTS[drive % LIGHTS.length] : "off"), facing).moved(dx, dy, 0));
            }
        }
        for (int i = 0; i < RackBlockEntity.BLADES; i++) {
            int blade = shown[1 + RackBlockEntity.DRIVES + i] - 1;
            if (blade >= 0 && blade < BLADES.length) {
                pieces.add(model("rack/blade_" + BLADES[blade] + (on ? "_on" : "_off"), facing).moved(-2.95 * i, 0, 0));
            }
        }
        return new BlockLook(pieces);
    }

    /** A Crafting Core: online, then per slot 0 for empty or 1 + the blade. */
    static BlockLook core(int[] shown, Direction facing) {
        List<BlockLook.Piece> pieces = new ArrayList<>();
        String on = shown[0] != 0 ? "_on" : "_off";
        pieces.add(model("crafting_core" + on, facing));
        for (int i = 1; i < shown.length; i++) {
            int blade = shown[i] - 1;
            if (blade >= 0 && blade < BLADES.length) {
                pieces.add(model("rack/core_blade_" + BLADES[blade] + on, facing).moved(-1.95 * ((i - 1) % 6), -6.4 * ((i - 1) / 6), 0));
            }
        }
        return new BlockLook(pieces);
    }

    static List<ResourceLocation> coreModels() {
        List<String> names = new ArrayList<>();
        for (String on : new String[] {"_on", "_off"}) {
            names.add("crafting_core" + on);
            for (String blade : BLADES) {
                names.add("rack/core_blade_" + blade + on);
            }
        }
        return names.stream().map(name -> ModContent.id("block/" + name)).toList();
    }

    /** A Drive Dock, with the drive in it; {@code tier} is -1 for none. */
    static BlockLook dock(boolean on, int tier, Direction facing) {
        List<BlockLook.Piece> pieces = new ArrayList<>();
        pieces.add(model("drive_dock_" + (on ? "on" : "off"), facing));
        if (tier >= 0 && tier < Tier.values().length) {
            pieces.add(model("rack/dock_" + Tier.values()[tier].id(), facing));
        }
        return new BlockLook(pieces);
    }

    static List<ResourceLocation> dockModels() {
        List<String> names = new ArrayList<>(List.of("drive_dock_on", "drive_dock_off"));
        for (Tier tier : Tier.values()) {
            names.add("rack/dock_" + tier.id());
        }
        return names.stream().map(name -> ModContent.id("block/" + name)).toList();
    }

    private static BlockLook.Model model(String name, Direction facing) {
        return BlockLook.Model.fromNorth(ModContent.id("block/" + name), facing);
    }

    static List<ResourceLocation> models() {
        List<String> names = new ArrayList<>(List.of("server_rack_on", "server_rack_off", "rack/light_off", "rack/drive_infinity"));
        for (String light : LIGHTS) {
            names.add("rack/light_" + light);
        }
        for (Tier tier : Tier.values()) {
            names.add("rack/drive_" + tier.id());
        }
        for (String blade : BLADES) {
            names.add("rack/blade_" + blade + "_on");
            names.add("rack/blade_" + blade + "_off");
        }
        return names.stream().map(name -> ModContent.id("block/" + name)).toList();
    }
}
