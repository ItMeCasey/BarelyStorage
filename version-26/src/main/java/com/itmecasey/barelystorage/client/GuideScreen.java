package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.BarelyStorage;
import com.itmecasey.barelystorage.GuideBook;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.version.ShownItemsScreen;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The guide book: chapters down the left, pages with words, pictures and recipes on the right. */
public class GuideScreen extends ShownItemsScreen<GuideMenu> {
    private static final int WIDTH = 336;
    private static final int HEIGHT = 234;
    private static final int SIDE = 98;
    private static final int ROW = 21;
    private static final int BODY_X = SIDE + 10;
    private static final int BODY_WIDTH = WIDTH - BODY_X - 10;
    private static final int BODY_Y = 36;
    private static final int PICTURE = 112;
    private static final int LINE = 10;
    static final int GRID_X = BODY_X + (BODY_WIDTH - 120) / 2;
    private static final int ACCENT = 0xFF5CD692;

    private List<GuideBook.Chapter> chapters;
    private List<ItemStack> icons;
    private int chapter;
    private int page;
    private GlyphButton previous;
    private GlyphButton next;

    public GuideScreen() {
        super(new GuideMenu(), Minecraft.getInstance().player.getInventory(), Component.translatable("item.barelystorage.guide_book"), WIDTH, HEIGHT);
    }

    /** The top of a recipe on its page, where its name stands. */
    static int recipeY(int index) {
        return BODY_Y + 2 + index * 88;
    }

    /** Nothing here moves: a click on an item opens its recipes (left) or what it is used in (right), in the installed viewer. */
    @Override
    protected void clicked(ItemStack stack, boolean right) {
        RecipePages.open(stack, right);
    }

    private static ItemStack stack(String id, int count) {
        // Barely Pipes has the same pipe with the same recipe, and ours cannot be crafted beside it.
        boolean theirs = id.equals("barelystorage:" + ModContent.PIPE) && BarelyCoreMods.isLoaded("barelypipes");
        return id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(theirs ? "barelypipes:storage_pipe" : id)), count);
    }

    private GuideBook.Page shown() {
        return chapters.get(chapter).pages.get(page);
    }

    private static Component words(GuideBook.Page page) {
        return Component.translatable("book.barelystorage." + page.key, page.settings.stream().map(GuideBook::setting).toArray());
    }

    @Override
    protected void initWidgets() {
        if (chapters == null) {
            chapters = GuideBook.load().chapters;
            icons = chapters.stream().map(c -> stack(c.icon, 1)).toList();
        }
        int x = panelLeft();
        int y = panelTop();
        for (int n = 0; n < chapters.size(); n++) {
            int index = n;
            addRenderableWidget(new TextButton(x + 27, y + BODY_Y + n * ROW, SIDE - 32,
                    Component.translatable("book.barelystorage.chapter." + chapters.get(n).key), () -> open(index)));
        }
        previous = addRenderableWidget(GlyphButton.plain(x + BODY_X, y + HEIGHT - 21, 16, Glyph.CHEVRON_LEFT, () -> false, () -> turn(-1), Component.translatable("gui.barelystorage.previous")));
        next = addRenderableWidget(GlyphButton.plain(x + WIDTH - 26, y + HEIGHT - 21, 16, Glyph.CHEVRON_RIGHT, () -> false, () -> turn(1), Component.translatable("gui.barelystorage.next")));
        updateWidgets();
    }

    /** Opens a chapter at its first page. */
    public void open(int index) {
        chapter = Math.floorMod(index, chapters.size());
        page = 0;
    }

    /** Forward or back a page, running on into the neighboring chapter. False when there is no such page. */
    public boolean turn(int by) {
        int pages = chapters.get(chapter).pages.size();
        if (page + by >= 0 && page + by < pages) {
            page += by;
        } else if (chapter + by >= 0 && chapter + by < chapters.size()) {
            chapter += by;
            page = by > 0 ? 0 : chapters.get(chapter).pages.size() - 1;
        } else {
            return false;
        }
        return true;
    }

    /** The key of the open page, and by how many pixels its words are too long for it (development tour). */
    public String devPage() {
        int bottom = BODY_Y + (shown().picture.isEmpty() ? 0 : PICTURE + 7) + (shown().recipes.isEmpty() ? font.split(words(shown()), BODY_WIDTH).size() * LINE : 0);
        return shown().key + " over=" + Math.max(0, bottom - (HEIGHT - 23));
    }

    /** A click on a slot of the page (development tour). */
    public void devClick(int slot, boolean uses) {
        clicked(menu.shown.getItem(slot), uses);
    }

    @Override
    protected void updateWidgets() {
        if (chapters == null || previous == null) {
            return;
        }
        List<GuideBook.Recipe> recipes = shown().recipes;
        for (int n = 0; n < menu.shown.getContainerSize(); n++) {
            GuideBook.Recipe recipe = n / GuideMenu.SLOTS < recipes.size() ? recipes.get(n / GuideMenu.SLOTS) : null;
            int cell = n % GuideMenu.SLOTS;
            menu.shown.setItem(n, recipe == null ? ItemStack.EMPTY : cell == GuideMenu.SLOTS - 1 ? stack(recipe.result, recipe.count) : stack(recipe.cells.get(cell), 1));
        }
        previous.active = chapter > 0 || page > 0;
        next.active = chapter < chapters.size() - 1 || page < chapters.get(chapter).pages.size() - 1;
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(title, 8, 6, canvas.color(Color.TEXT));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        if (chapters == null) {
            return;
        }
        int x = panelLeft();
        int y = panelTop();
        int color = canvas.color(Color.TEXT);
        canvas.fill(x + SIDE, y + 22, x + SIDE + 1, y + HEIGHT - 8, 0x40808080);
        for (int n = 0; n < chapters.size(); n++) {
            int top = y + BODY_Y - 2 + n * ROW;
            canvas.fakeItem(icons.get(n), x + 7, top);
            if (n == chapter) {
                canvas.fill(x + 3, top, x + 5, top + 16, ACCENT);
            }
        }
        GuideBook.Page shown = shown();
        int bx = x + BODY_X;
        int by = y + BODY_Y;
        canvas.text(Component.translatable("book.barelystorage." + shown.key + ".title"), bx, y + BODY_Y - 16, color);
        canvas.fill(bx, by - 5, x + WIDTH - 10, by - 4, ACCENT);
        if (!shown.picture.isEmpty()) {
            int px = bx + (BODY_WIDTH - PICTURE) / 2;
            canvas.outline(px - 1, by + 1, PICTURE + 2, PICTURE + 2, ACCENT);
            canvas.image(BarelyStorage.MODID, "textures/gui/guide/" + shown.picture + ".png", px, by + 2, PICTURE, PICTURE, 256, 0xFFFFFFFF);
            by += PICTURE + 7;
        }
        for (int n = 0; n < shown.recipes.size(); n++) {
            recipe(canvas, shown.recipes.get(n), n, color);
        }
        if (shown.recipes.isEmpty()) {
            for (FormattedCharSequence line : canvas.font().split(words(shown), BODY_WIDTH)) {
                canvas.raw().text(canvas.font(), line, bx, by, color, false);
                by += LINE;
            }
        }
        Component count = Component.literal(page + 1 + " / " + chapters.get(chapter).pages.size());
        canvas.text(count, bx + (BODY_WIDTH - canvas.textWidth(count)) / 2, y + HEIGHT - 17, color);
    }

    /** The name of what a recipe makes, its places and the arrow. The items themselves are slots. */
    private void recipe(Canvas canvas, GuideBook.Recipe recipe, int index, int color) {
        int first = index * GuideMenu.SLOTS;
        boolean etched = recipe.time > 0;
        canvas.text(menu.shown.getItem(first + GuideMenu.SLOTS - 1).getHoverName(), panelLeft() + GRID_X, panelTop() + recipeY(index), color);
        for (int n = 0; n < GuideMenu.SLOTS; n++) {
            boolean result = n == GuideMenu.SLOTS - 1;
            if (etched && !result && recipe.cells.get(n).isEmpty()) {
                continue;
            }
            int left = panelLeft() + GuideMenu.x(first + n);
            int top = panelTop() + GuideMenu.y(first + n);
            canvas.fill(left, top, left + 18, top + 18, 0x50708090);
            canvas.outline(left, top, 18, 18, result ? ACCENT : 0x60808080);
        }
        int middle = panelTop() + GuideMenu.y(first + GuideMenu.SLOTS - 1);
        canvas.text(Component.literal("->"), panelLeft() + GRID_X + 71, middle + 5, color);
        if (etched) {
            canvas.text(Component.translatable("gui.barelystorage.etching", String.format(Locale.ROOT, "%,d", recipe.energy), String.format(Locale.ROOT, "%.1f", recipe.time / 20.0)),
                    panelLeft() + GRID_X, middle + 24, color);
        }
    }
}
