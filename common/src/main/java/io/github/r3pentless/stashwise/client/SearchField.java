package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.Stashwise;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/**
 * Pole wyszukiwania w stylu vanilli: wlasna ramka z lupa (sprite {@code stashwise:search_field}),
 * w srodku zwykly EditBox bez ramki. Pozycja widzetu to obszar tekstu; ramka wychodzi 14 px w lewo i 3 px w gore.
 */
public class SearchField extends EditBox {

    public static final int FRAME_LEFT = 14;
    public static final int FRAME_HEIGHT = 14;

    public SearchField(Font font, int frameX, int frameY, int frameWidth, Component narration) {
        super(font, frameX + FRAME_LEFT, frameY + 3, frameWidth - FRAME_LEFT - 2, 9, narration);
        setBordered(false);
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        if (!this.isVisible()) {
            return;
        }
        int frameX = getX() - FRAME_LEFT;
        int frameY = getY() - 3;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Stashwise.id(isFocused() ? "search_field_focused" : "search_field"),
                frameX, frameY, getWidth() + FRAME_LEFT + 2, FRAME_HEIGHT);
        super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        int frameX = getX() - FRAME_LEFT;
        int frameY = getY() - 3;
        return this.isVisible() && mouseX >= frameX && mouseX < frameX + getWidth() + FRAME_LEFT + 2
                && mouseY >= frameY && mouseY < frameY + FRAME_HEIGHT;
    }
}
