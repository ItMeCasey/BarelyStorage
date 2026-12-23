package com.itmecasey.barelystorage.compat;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.client.ViewerFill;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.recipe.Etching;
import com.itmecasey.barelystorage.version.Ids;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** JEI: the plus button of a crafting recipe fills the grid of a Crafting or Pattern Terminal. Loaded only when JEI is installed. */
@JeiPlugin
public class StorageJeiPlugin implements IModPlugin {
    /** JEI's runtime while a world is open; the development tour uses it to run a plus click. */
    public static volatile mezz.jei.api.runtime.IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        // JEI asks for this while mods are still loading; touching ModContent here would build the blocks too early.
        return Ids.of("barelystorage", "jei");
    }

    private static final RecipeType<Etching.Entry> ETCHING = RecipeType.create(EtchingPage.ID.getNamespace(), EtchingPage.ID.getPath(), Etching.Entry.class);

    /** BEI has the page itself and reads JEI's too, so with BEI there would be two. */
    private static boolean pages() {
        return !BarelyCoreMods.isLoaded("bei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (pages()) {
            registration.addRecipeCategories(new EtchingCategory(registration.getJeiHelpers().getGuiHelper().createDrawableItemLike(ModContent.item("etcher"))));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (pages()) {
            registration.addRecipes(ETCHING, Etching.known());
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (pages()) {
            registration.addRecipeCatalyst(new ItemStack(ModContent.item("etcher")), ETCHING);
        }
    }

    private record EtchingCategory(IDrawable icon) implements IRecipeCategory<Etching.Entry> {
        @Override
        public RecipeType<Etching.Entry> getRecipeType() {
            return ETCHING;
        }

        @Override
        public Component getTitle() {
            return EtchingPage.title();
        }

        @Override
        public int getWidth() {
            return EtchingPage.WIDTH;
        }

        @Override
        public int getHeight() {
            return EtchingPage.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Etching.Entry entry, IFocusGroup focuses) {
            int count = entry.inputs().size();
            for (int i = 0; i < count; i++) {
                builder.addInputSlot(EtchingPage.in(i, count) + 1, EtchingPage.TOP + 1).setStandardSlotBackground().addItemStacks(entry.inputs().get(i));
            }
            builder.addOutputSlot(EtchingPage.OUT + 1, EtchingPage.TOP + 1).setStandardSlotBackground().addItemStack(entry.output());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Etching.Entry entry, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(EtchingPage.ARROW, EtchingPage.TOP);
        }

        @Override
        public void draw(Etching.Entry entry, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
            graphics.drawString(Minecraft.getInstance().font, EtchingPage.line(entry).getString(), 8, EtchingPage.LINE, 0xFF404040, false);
        }

        @Override
        public ResourceLocation getRegistryName(Etching.Entry entry) {
            return entry.id();
        }
    }

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
        StorageJeiPlugin.runtime = runtime;
        com.itmecasey.barelystorage.client.RecipePages.register(com.itmecasey.barelystorage.client.SearchSync.JEI, (stack, uses) -> runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory()
                .createFocus(uses ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT, mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack)));
        com.itmecasey.barelystorage.client.SearchSync.register(com.itmecasey.barelystorage.client.SearchSync.JEI, () -> runtime.getIngredientFilter().getFilterText(),
                text -> runtime.getIngredientFilter().setFilterText(text));
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        com.itmecasey.barelystorage.client.SearchSync.register(com.itmecasey.barelystorage.client.SearchSync.JEI, null, null);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        // One handler for every terminal menu: JEI keeps one handler per menu class and recipe type, so six handlers (one per menu
        // type) would replace each other and only the last would ever answer.
        IRecipeTransferHandlerHelper helper = registration.getTransferHelper();
        JeiCrafting.with(helper, new JeiCrafting.Handling() {
            @Override
            public <R> void of(RecipeType<R> type, Function<R, Set<Integer>> places) {
                registration.addRecipeTransferHandler(new Handler<>(helper, type, places), type);
            }
        });
    }

    private record Handler<R>(IRecipeTransferHandlerHelper helper, RecipeType<R> type, Function<R, Set<Integer>> places) implements IRecipeTransferHandler<TerminalMenu, R> {
        @Override
        public Class<? extends TerminalMenu> getContainerClass() {
            return TerminalMenu.class;
        }

        @Override
        public Optional<MenuType<TerminalMenu>> getMenuType() {
            return Optional.empty();
        }

        @Override
        public RecipeType<R> getRecipeType() {
            return type;
        }

        @Nullable
        @Override
        public IRecipeTransferError transferRecipe(TerminalMenu menu, R recipe, IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
            if (!ViewerFill.accepts(menu)) {
                return helper.createInternalError();
            }
            if (!doTransfer) {
                return null;
            }
            List<IRecipeSlotView> inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
            List<Integer> keys = new ArrayList<>(places.apply(recipe));
            java.util.Collections.sort(keys);
            ItemStack[] grid = new ItemStack[TerminalMenu.GRID];
            for (int i = 0; i < inputs.size(); i++) {
                // Crafting grid slots in a vanilla crafting menu are numbered from 1; slot 0 is the result.
                int cell = i < keys.size() ? keys.get(i) - 1 : i;
                if (cell >= 0 && cell < TerminalMenu.GRID) {
                    grid[cell] = ViewerFill.pick(inputs.get(i).getItemStacks().toList(), menu, player);
                }
            }
            ViewerFill.send(menu, grid);
            return null;
        }
    }
}
