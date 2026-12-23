package com.itmecasey.barelystorage.compat;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.client.RecipePages;
import com.itmecasey.barelystorage.client.SearchSync;
import com.itmecasey.barelystorage.client.ViewerFill;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.recipe.Etching;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** EMI: the Etcher's page, and filling the grid of a Crafting or Pattern Terminal from a crafting recipe. Loaded only when EMI is installed. */
@EmiEntrypoint
public final class StorageEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        EmiStack etcher = EmiStack.of(ModContent.item("etcher"));
        EmiRecipeCategory page = new EmiRecipeCategory(EtchingPage.ID, etcher) {
            @Override
            public Component getName() {
                return EtchingPage.title();
            }
        };
        registry.addCategory(page);
        registry.addWorkstation(page, etcher);
        Etching.known().forEach(entry -> registry.addRecipe(new EtchingEmiRecipe(page, entry)));
        registry.addRecipeHandler(ModContent.TERMINAL_MENU.get(), new Fill());
        SearchSync.register(SearchSync.EMI, EmiApi::getSearchText, EmiApi::setSearchText);
        RecipePages.register(SearchSync.EMI, (stack, uses) -> {
            if (uses) {
                EmiApi.displayUses(EmiStack.of(stack));
            } else {
                EmiApi.displayRecipes(EmiStack.of(stack));
            }
        });
    }

    private record EtchingEmiRecipe(EmiRecipeCategory page, Etching.Entry entry) implements EmiRecipe {
        @Override
        public EmiRecipeCategory getCategory() {
            return page;
        }

        @Override
        public ResourceLocation getId() {
            return entry.id();
        }

        @Override
        public List<EmiIngredient> getInputs() {
            return entry.inputs().stream().map(stacks -> EmiIngredient.of(stacks.stream().map(EmiStack::of).toList())).toList();
        }

        @Override
        public List<EmiStack> getOutputs() {
            return List.of(EmiStack.of(entry.output()));
        }

        @Override
        public int getDisplayWidth() {
            return EtchingPage.WIDTH;
        }

        @Override
        public int getDisplayHeight() {
            return EtchingPage.HEIGHT;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            List<EmiIngredient> inputs = getInputs();
            for (int i = 0; i < inputs.size(); i++) {
                widgets.addSlot(inputs.get(i), EtchingPage.in(i, inputs.size()), EtchingPage.TOP);
            }
            widgets.addTexture(EmiTexture.EMPTY_ARROW, EtchingPage.ARROW, EtchingPage.TOP);
            widgets.addSlot(getOutputs().get(0), EtchingPage.OUT, EtchingPage.TOP).recipeContext(this);
            widgets.addText(EtchingPage.line(entry), 8, EtchingPage.LINE, 0xFF404040, false);
        }
    }

    private static final class Fill implements EmiRecipeHandler<TerminalMenu> {
        @Override
        public EmiPlayerInventory getInventory(AbstractContainerScreen<TerminalMenu> screen) {
            return new EmiPlayerInventory(Minecraft.getInstance().player.getInventory().items.stream().map(EmiStack::of).toList());
        }

        @Override
        public boolean supportsRecipe(EmiRecipe recipe) {
            return recipe instanceof EmiCraftingRecipe && recipe.getCategory() == VanillaEmiRecipeCategories.CRAFTING;
        }

        /** What is missing is marked in the terminal, so the grid can always be filled. */
        @Override
        public boolean canCraft(EmiRecipe recipe, EmiCraftContext<TerminalMenu> context) {
            return ViewerFill.accepts(context.getScreenHandler());
        }

        @Override
        public boolean craft(EmiRecipe recipe, EmiCraftContext<TerminalMenu> context) {
            TerminalMenu menu = context.getScreenHandler();
            ItemStack[] cells = new ItemStack[TerminalMenu.GRID];
            List<EmiIngredient> inputs = recipe.getInputs();
            for (int i = 0; i < Math.min(cells.length, inputs.size()); i++) {
                cells[i] = ViewerFill.pick(inputs.get(i).getEmiStacks().stream().map(EmiStack::getItemStack).toList(), menu, Minecraft.getInstance().player);
            }
            ViewerFill.send(menu, cells);
            Minecraft.getInstance().setScreen(context.getScreen());
            return true;
        }
    }
}
