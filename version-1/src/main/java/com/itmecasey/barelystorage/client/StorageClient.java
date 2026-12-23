package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.pipe.PipeSkin;
import com.itmecasey.barelystorage.BarelyStorage;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.StorageConfig;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.CraftingCoreBlockEntity;
import com.itmecasey.barelystorage.block.DriveDockBlockEntity;
import com.itmecasey.barelystorage.block.InterfaceBlockEntity;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.GuideBookItem;
import com.itmecasey.barelystorage.pipe.PartModels;
import com.itmecasey.barelystorage.recipe.Etching;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Client-only setup, through Barely Core. Never loaded on a dedicated server. */
public final class StorageClient {
    private StorageClient() {
    }

    /** Called while the mod is being constructed, after the shared setup. */
    public static void init() {
        StorageConfig.clientLoaded = v -> ClientSettings.apply(v[0], v[1], v[2], v[3], v[4]);
        StorageConfig.pinsLoaded = pins -> ClientSettings.pins = pins;
        ClientSettings.sink = StorageConfig::storeClient;
        BarelyCoreClient.pipeLook(() -> ModContent.blocks().get(ModContent.PIPE), PipeSkin.STORAGE_TEXTURES.withSuffix("_plug"),
                PipeSkin.textures(PipeSkin.STORAGE_TEXTURES), List.of());
        BarelyCoreClient.sidePartLook(List.of(), PartModels.all());
        ResourceLocation particle = ModContent.id("block/monolith");
        BarelyCoreClient.blockLook(() -> ModContent.blocks().get("server_rack"), particle, List.of(), RackBlockEntity.models());
        BarelyCoreClient.blockLook(() -> ModContent.blocks().get("assembler"), particle, List.of(), AssemblerBlockEntity.models());
        BarelyCoreClient.blockLook(() -> ModContent.blocks().get("interface_block"), particle, List.of(), InterfaceBlockEntity.models());
        BarelyCoreClient.blockLook(() -> ModContent.blocks().get("crafting_core"), particle, List.of(), CraftingCoreBlockEntity.models());
        BarelyCoreClient.blockLook(() -> ModContent.blocks().get("drive_dock"), particle, List.of(), DriveDockBlockEntity.models());
        Etching.client = () -> Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getRecipeManager();
        PatternPicture.init();
        GuideBookItem.opener = () -> Minecraft.getInstance().setScreen(new GuideScreen());
        AssemblerBlockEntity.onItem = AssemblerItem::changed;
        BarelyCoreClient.configScreen(BarelyStorage.MODID);
        BarelyCoreClient.screen(ModContent.ETCHER_MENU, EtcherScreen::new);
        BarelyCoreClient.screen(ModContent.CRAFTING_CORE_MENU, CraftingCoreScreen::new);
        BarelyCoreClient.screen(ModContent.DRIVE_DOCK_MENU, DriveDockScreen::new);
        BarelyCoreClient.screen(ModContent.SENSOR_MENU, NodeScreen::new);
        BarelyCoreClient.screen(ModContent.RACK_MENU, RackScreen::new);
        BarelyCoreClient.screen(ModContent.TERMINAL_MENU, TerminalScreen::new);
        BarelyCoreClient.screen(ModContent.INTERFACE_MENU, NodeScreen::new);
        BarelyCoreClient.screen(ModContent.INTERFACE_BLOCK_MENU, NodeScreen::new);
        BarelyCoreClient.screen(ModContent.ASSEMBLER_MENU, NodeScreen::new);
        BarelyCoreClient.screen(ModContent.BUS_MENU, NodeScreen::new);
        BarelyCoreClient.screen(ModContent.IMPORT_MENU, NodeScreen::new);
        BarelyCoreClient.screen(ModContent.EXPORT_MENU, NodeScreen::new);
        com.itmecasey.barelystorage.Dev.call("com.itmecasey.barelystorage.dev.DevClientHooks", "install");
    }
}
