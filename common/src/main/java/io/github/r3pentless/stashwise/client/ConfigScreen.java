package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.logic.SortMode;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Prosty ekran ustawien bez zaleznosci (Mod Menu na Fabric, lista modow na NeoForge, /stashwise config). */
public class ConfigScreen extends Screen {

    private final @Nullable Screen parent;
    private final StashwiseConfig edited;
    private final List<Label> labels = new ArrayList<>();

    private record Label(Component text, int x, int y) {
    }

    public ConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("stashwise.config.title"));
        this.parent = parent;
        this.edited = StashwiseConfig.get().copy();
    }

    @Override
    protected void init() {
        labels.clear();
        int columnWidth = 150;
        int leftX = this.width / 2 - columnWidth - 10;
        int rightX = this.width / 2 + 10;
        int y = 36;
        int step = 24;

        intField(leftX, y, "searchRadius", edited.searchRadius, v -> edited.searchRadius = v);
        intField(leftX, y + step, "craftRadius", edited.craftRadius, v -> edited.craftRadius = v);
        intField(leftX, y + step * 2, "depositRadius", edited.depositRadius, v -> edited.depositRadius = v);
        intField(leftX, y + step * 3, "maxChestsScanned", edited.maxChestsScanned, v -> edited.maxChestsScanned = v);
        intField(leftX, y + step * 4, "highlightSeconds", edited.highlightSeconds, v -> edited.highlightSeconds = v);
        EditBox color = textField(leftX, y + step * 5, "highlightColor", edited.highlightColor);
        color.setResponder(v -> edited.highlightColor = v);

        toggle(rightX, y, "enableGlobalSearch", edited.enableGlobalSearch, v -> edited.enableGlobalSearch = v);
        toggle(rightX, y + step, "enableAutoDeposit", edited.enableAutoDeposit, v -> edited.enableAutoDeposit = v);
        toggle(rightX, y + step * 2, "enableCraftFromChests", edited.enableCraftFromChests, v -> edited.enableCraftFromChests = v);
        toggle(rightX, y + step * 3, "showButtons", edited.showButtons, v -> edited.showButtons = v);
        addRenderableWidget(CycleButton.<SortMode>builder(m -> Component.translatable("stashwise.sort_mode." + m.name().toLowerCase(Locale.ROOT)), edited.sortMode)
                .withValues(SortMode.values())
                .withTooltip(m -> Tooltip.create(Component.translatable("stashwise.config.sortMode.tooltip")))
                .create(rightX, y + step * 4, columnWidth, 20, Component.translatable("stashwise.config.sortMode"), (b, v) -> edited.sortMode = v));
        EditBox excluded = textField(rightX, y + step * 5, "excludedBlocks", String.join(", ", edited.excludedBlocks));
        excluded.setMaxLength(1024);
        excluded.setResponder(v -> edited.excludedBlocks = Arrays.stream(v.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).toList());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            StashwiseConfig.apply(edited);
            onClose();
        }).bounds(this.width / 2 - 154, this.height - 28, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(this.width / 2 + 4, this.height - 28, 150, 20).build());
    }

    private EditBox textField(int x, int y, String key, String value) {
        labels.add(new Label(Component.translatable("stashwise.config." + key), x, y + 6));
        EditBox box = new EditBox(this.font, x + 90, y, 60, 20, Component.translatable("stashwise.config." + key));
        box.setMaxLength(32);
        box.setValue(value);
        box.setTooltip(Tooltip.create(Component.translatable("stashwise.config." + key + ".tooltip")));
        addRenderableWidget(box);
        return box;
    }

    private void intField(int x, int y, String key, int value, IntConsumer setter) {
        EditBox box = textField(x, y, key, Integer.toString(value));
        box.setMaxLength(4);
        box.setResponder(s -> {
            if (s.matches("\\d{1,4}")) {
                setter.accept(Integer.parseInt(s));
                box.setTextColor(0xFFE0E0E0);
            } else {
                box.setTextColor(0xFFFF5555);
            }
        });
    }

    private void toggle(int x, int y, String key, boolean value, java.util.function.Consumer<Boolean> setter) {
        addRenderableWidget(CycleButton.onOffBuilder(value)
                .withTooltip(v -> Tooltip.create(Component.translatable("stashwise.config." + key + ".tooltip")))
                .create(x, y, 150, 20, Component.translatable("stashwise.config." + key), (b, v) -> setter.accept(v)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF);
        for (Label label : labels) {
            graphics.text(this.font, label.text(), label.x(), label.y(), 0xFFE0E0E0);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(parent);
        }
    }
}
