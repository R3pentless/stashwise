package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.Stashwise;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.function.BooleanSupplier;

/** Maly przycisk 12x12 z ikona z atlasu GUI moda i podpowiedzia (tooltip czytany tez przez narratora). */
public class IconButton extends AbstractButton {

    public static final int SIZE = 12;

    private final String icon;
    private final Runnable action;
    private final @Nullable BooleanSupplier toggled;

    public IconButton(int x, int y, String icon, Component tooltip, Runnable action, @Nullable BooleanSupplier toggled) {
        super(x, y, SIZE, SIZE, tooltip);
        this.icon = icon;
        this.action = action;
        this.toggled = toggled;
        setTooltip(Tooltip.create(tooltip));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        String state = !this.active ? "disabled" : (this.isHoveredOrFocused() ? "hover" : "normal");
        String name = (toggled != null && toggled.getAsBoolean()) ? icon + "_on" : icon;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Stashwise.id("button/" + name + "_" + state), getX(), getY(), SIZE, SIZE);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
