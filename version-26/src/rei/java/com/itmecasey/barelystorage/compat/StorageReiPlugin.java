package com.itmecasey.barelystorage.compat;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.client.ViewerFill;
import com.itmecasey.barelystorage.recipe.Etching;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import java.util.ArrayList;
import java.util.List;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.display.SimpleGridMenuDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.world.item.ItemStack;

/** REI: the plus button of a crafting recipe fills the grid of a Crafting or Pattern Terminal. Loaded only when REI is installed. */
public class StorageReiPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<EtchingDisplay> ETCHING = CategoryIdentifier.of(EtchingPage.ID);

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new EtchingCategory());
        registry.configure(ETCHING, page -> page.addWorkstations(EntryStacks.of(ModContent.item("etcher"))));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        Etching.known().forEach(entry -> registry.add(new EtchingDisplay(entry)));
    }

    private static UnsupportedOperationException onlyHere() {
        return new UnsupportedOperationException("Etching pages are only on the client");
    }

    private static final class EtchingDisplay extends BasicDisplay {
        private static final DisplaySerializer<EtchingDisplay> SERIALIZER = DisplaySerializer.of(MapCodec.unit(() -> {
            throw onlyHere();
        }), StreamCodec.of((buf, display) -> {
            throw onlyHere();
        }, buf -> {
            throw onlyHere();
        }), false);
        private final Etching.Entry entry;

        EtchingDisplay(Etching.Entry entry) {
            super(entry.inputs().stream().map(EntryIngredients::ofItemStacks).toList(), List.of(EntryIngredients.of(entry.output())), Optional.of(entry.id()));
            this.entry = entry;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return ETCHING;
        }

        @Override
        public DisplaySerializer<? extends EtchingDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private static final class EtchingCategory implements DisplayCategory<EtchingDisplay> {
        @Override
        public CategoryIdentifier<? extends EtchingDisplay> getCategoryIdentifier() {
            return ETCHING;
        }

        @Override
        public Component getTitle() {
            return EtchingPage.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(ModContent.item("etcher"));
        }

        @Override
        public int getDisplayWidth(EtchingDisplay display) {
            return EtchingPage.WIDTH + 8;
        }

        @Override
        public int getDisplayHeight() {
            return EtchingPage.HEIGHT + 8;
        }

        @Override
        public List<Widget> setupDisplay(EtchingDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int x = bounds.x + 5;
            int y = bounds.y + 5;
            int count = display.getInputEntries().size();
            for (int i = 0; i < count; i++) {
                widgets.add(Widgets.createSlot(new Point(x + EtchingPage.in(i, count), y + EtchingPage.TOP)).entries(display.getInputEntries().get(i)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(x + EtchingPage.ARROW, y + EtchingPage.TOP)));
            widgets.add(Widgets.createSlot(new Point(x + EtchingPage.OUT, y + EtchingPage.TOP)).entries(display.getOutputEntries().getFirst()).markOutput());
            widgets.add(Widgets.createLabel(new Point(x + 8, y + EtchingPage.LINE), EtchingPage.line(display.entry)).leftAligned().noShadow().color(0xFF404040, 0xFFCCCCCC));
            return widgets;
        }
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        com.itmecasey.barelystorage.client.SearchSync.register(com.itmecasey.barelystorage.client.SearchSync.REI, () -> me.shedaniel.rei.api.client.REIRuntime.getInstance().getSearchTextField().getText(),
                text -> me.shedaniel.rei.api.client.REIRuntime.getInstance().getSearchTextField().setText(text));
        com.itmecasey.barelystorage.client.RecipePages.register(com.itmecasey.barelystorage.client.SearchSync.REI, (stack, uses) -> {
            var search = me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder();
            (uses ? search.addUsagesFor(EntryStacks.of(stack)) : search.addRecipesFor(EntryStacks.of(stack))).open();
        });
        registry.register(context -> {
            if (!(context.getMenu() instanceof TerminalMenu menu) || !ViewerFill.accepts(menu)) {
                return TransferHandler.Result.createNotApplicable();
            }
            Display display = context.getDisplay();
            if (!(display instanceof SimpleGridMenuDisplay grid)) {
                return TransferHandler.Result.createNotApplicable();
            }
            if (context.isActuallyCrafting()) {
                List<EntryIngredient> inputs = display.getInputEntries();
                int width = Math.max(1, grid.getWidth());
                ItemStack[] cells = new ItemStack[TerminalMenu.GRID];
                for (int i = 0; i < inputs.size(); i++) {
                    int cell = (i / width) * 3 + (i % width);
                    if (cell < TerminalMenu.GRID) {
                        List<ItemStack> candidates = new ArrayList<>();
                        for (EntryStack<?> entry : inputs.get(i)) {
                            if (entry.getValue() instanceof ItemStack stack) {
                                candidates.add(stack);
                            }
                        }
                        cells[cell] = ViewerFill.pick(candidates, menu, context.getMinecraft().player);
                    }
                }
                ViewerFill.send(menu, cells);
            }
            return TransferHandler.Result.createSuccessful().blocksFurtherHandling();
        });
    }
}
