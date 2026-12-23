package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.RedstoneButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.menu.EtcherMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The Etcher's screen: what goes in, how far it is, what comes out, and its energy. */
public class EtcherScreen extends CoreContainerScreen<EtcherMenu> {
    public EtcherScreen(EtcherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, EtcherMenu.WIDTH, EtcherMenu.HEIGHT);
        titleLabelX = 12;
        titleLabelY = 6;
    }

    @Override
    protected int rightExtra() {
        return EtcherMenu.STRIP.right() - EtcherMenu.WIDTH;
    }

    @Override
    protected void initWidgets() {
        addRenderableWidget(new UpgradeStrip(leftPos, topPos, EtcherMenu.STRIP, slot -> menu.slots.get(slot).getItem(), slot -> EtcherMenu.cards()));
        Rect redstone = EtcherMenu.STRIP.button();
        addRenderableWidget(new RedstoneButton(leftPos + redstone.x(), topPos + redstone.y(), redstone.width(), menu::redstone, () -> sendButton(EtcherMenu.REDSTONE)));
        Rect left = new Rect(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, GlyphButton.SIZE);
        addRenderableWidget(GlyphButton.plain(left.x(), left.y(), GlyphButton.SIZE, Glyph.MODE_EXPORT, menu::gives, () -> sendButton(EtcherMenu.GIVES),
                Component.translatable("gui.barelystorage.gives")));
        addExtraArea(() -> new Rect(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, GlyphButton.SIZE));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        Looks.bar(canvas, leftPos + 52, topPos + 44, 46, 2, menu.done(), Math.max(1, menu.time()), canvas.color(Color.ACCENT));
        canvas.glyph(Glyph.ARROW_RIGHT, leftPos + 99, topPos + 40, canvas.color(menu.done() > 0 ? Color.ACCENT : Color.TEXT_MUTED));
        canvas.glyph(Glyph.ENERGY, leftPos + 12, topPos + 77, canvas.color(Color.ACCENT));
        Looks.bar(canvas, leftPos + 24, topPos + 79, 70, 3, menu.energy(), menu.most(), canvas.color(Color.ACCENT));
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        canvas.text(Component.literal(GuiMath.compact(menu.energy()) + " / " + GuiMath.compact(menu.most())), 100, 77, canvas.color(Color.TEXT));
    }
}
