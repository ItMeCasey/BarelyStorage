package com.itmecasey.barelystorage.compat;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.client.ViewerFill;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.recipe.Etching;
import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.IRecipeTransferHandler;
import com.itmecasey.bei.api.ISearchAccess;
import com.itmecasey.bei.api.IStorageRegistration;
import com.itmecasey.bei.api.ITransferRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import com.itmecasey.bei.api.TransferContext;
import com.itmecasey.bei.api.TransferState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** BEI: the plus button of a crafting recipe fills the grid of a Crafting or Pattern Terminal. Loaded only when BEI is installed. */
@BeiPlugin
public class StorageBeiPlugin implements IBeiPlugin {
    /** One page for each number of ingredients, so none has empty slots. */
    private final RecipeCategory[] etching = new RecipeCategory[3];

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        for (int count = 1; count <= etching.length; count++) {
            RecipeCategory.Builder page = RecipeCategory.builder(count == 1 ? EtchingPage.ID : EtchingPage.ID.withSuffix("_" + count)).title(EtchingPage.title())
                    .station(new ItemStack(ModContent.item("etcher"))).size(EtchingPage.WIDTH, EtchingPage.HEIGHT);
            for (int i = 0; i < count; i++) {
                page.input(EtchingPage.in(i, count), EtchingPage.TOP);
            }
            etching[count - 1] = page.output(EtchingPage.OUT, EtchingPage.TOP).painter((g, recipe, x, y) -> {
                int left = EtchingPage.ARROW;
                g.fill(left, EtchingPage.TOP + 8, left + 20, EtchingPage.TOP + 10, 0xFF5CD692);
                for (int k = 0; k < 4; k++) {
                    g.fill(left + 20 + k, EtchingPage.TOP + 5 + k, left + 21 + k, EtchingPage.TOP + 13 - k, 0xFF5CD692);
                }
                if (recipe.data() instanceof Etching.Entry entry) {
                    g.drawString(Minecraft.getInstance().font, EtchingPage.line(entry).getString(), 8, EtchingPage.LINE, 0xFFCCCCCC, false);
                }
            }).build();
            registration.register(etching[count - 1]);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Etching.Entry entry : Etching.known()) {
            CustomRecipe.Builder recipe = CustomRecipe.builder().id(entry.id().toString());
            entry.inputs().forEach(recipe::input);
            registration.add(etching[entry.inputs().size() - 1], recipe.output(entry.output()).data(entry).build());
        }
    }

    /** The Master Blueprint counts everything in the network of the terminal that is open. */
    @Override
    public void registerStorageSources(IStorageRegistration registration) {
        registration.register("barelystorage:network", (player, counter) -> {
            var screen = com.itmecasey.barelystorage.client.TerminalScreen.current();
            if (screen != null) {
                screen.network().present().forEach(item -> counter.add(item.stack.getItem(), item.count));
            }
        });
    }

    @Override
    public void registerSearch(ISearchAccess search) {
        com.itmecasey.barelystorage.client.SearchSync.register(com.itmecasey.barelystorage.client.SearchSync.BEI, search::getText, search::setText);
        com.itmecasey.barelystorage.client.RecipePages.register(com.itmecasey.barelystorage.client.SearchSync.BEI, (stack, uses) -> {
            try {
                Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("showRecipes", ItemStack.class, boolean.class).invoke(null, stack, uses);
            } catch (ReflectiveOperationException e) {
                org.slf4j.LoggerFactory.getLogger("BarelyStorage").warn("BEI did not open the recipes of {}", stack, e);
            }
        });
    }

    @Override
    public void registerTransfers(ITransferRegistration registration) {
        registration.register(new IRecipeTransferHandler<TerminalMenu>() {
            @Override
            public Class<TerminalMenu> menuClass() {
                return TerminalMenu.class;
            }

            @Override
            public TransferState check(TransferContext<TerminalMenu> ctx) {
                String type = ctx.recipe().type();
                if (!ViewerFill.accepts(ctx.menu()) || !(type.equals("ShapedCrafting") || type.equals("ShapelessCrafting"))) {
                    return TransferState.hidden();
                }
                return TransferState.enabled();
            }

            @Override
            public boolean transfer(TransferContext<TerminalMenu> ctx) {
                TerminalMenu menu = ctx.menu();
                var recipe = ctx.recipe();
                var player = Minecraft.getInstance().player;
                if (player == null || !ViewerFill.accepts(menu)) {
                    return false;
                }
                int width = Math.max(0, recipe.width());
                ItemStack[] cells = new ItemStack[TerminalMenu.GRID];
                for (int i = 0; i < recipe.inputs().size(); i++) {
                    int cell = width > 0 ? (i / width) * 3 + (i % width) : i;
                    if (cell >= 0 && cell < TerminalMenu.GRID) {
                        cells[cell] = ViewerFill.pick(recipe.inputs().get(i), menu, player);
                    }
                }
                ViewerFill.send(menu, cells);
                return true;
            }
        });
    }
}
