package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.server.Operations;
import io.github.r3pentless.stashwise.server.SearchResults;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Wyszukiwanie globalne: lista "przedmiot x ilosc, wspolrzedne skrzyni" ze wszystkich kontenerow w promieniu.
 * Klikniecie wiersza zamyka ekran i obrysowuje skrzynie w swiecie; Enter obrysowuje wszystkie wyniki.
 */
public class GlobalSearchScreen extends Screen {

    private static final int ROW_HEIGHT = 20;
    private static final int LIST_WIDTH = 300;

    private final String initialQuery;
    private SearchField query;
    private @Nullable SearchResults results;
    private final List<Row> rows = new ArrayList<>();
    private int scroll;

    private record Row(BlockPos pos, SearchResults.Entry entry, double distance) {
    }

    public GlobalSearchScreen(String initialQuery) {
        super(Component.translatable("stashwise.global.title"));
        this.initialQuery = initialQuery == null ? "" : initialQuery;
    }

    /** Otwiera ekran, jesli funkcja jest wlaczona i dostepna (singiel/LAN host). */
    public static void open(String initialQuery) {
        Minecraft mc = Minecraft.getInstance();
        if (!StashwiseConfig.get().enableGlobalSearch) {
            ClickActions.report(Component.translatable("stashwise.disabled"));
            return;
        }
        if (!ClientBridge.available()) {
            ClickActions.report(Component.translatable("stashwise.singleplayer_only"));
            return;
        }
        mc.gui.setScreen(new GlobalSearchScreen(initialQuery));
    }

    @Override
    protected void init() {
        int left = (this.width - LIST_WIDTH) / 2;
        String previous = this.query != null ? this.query.getValue() : initialQuery;
        this.query = new SearchField(this.font, left, 24, LIST_WIDTH, Component.translatable("stashwise.search.narration"));
        this.query.setMaxLength(64);
        this.query.setHint(Component.translatable("stashwise.global.hint"));
        this.query.setValue(previous);
        this.query.setResponder(text -> refilter());
        addRenderableWidget(this.query);
        setInitialFocus(this.query);

        addRenderableWidget(Button.builder(Component.translatable("stashwise.global.highlight_all"), b -> highlightAll())
                .bounds(left, this.height - 28, LIST_WIDTH / 2 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(left + LIST_WIDTH / 2 + 2, this.height - 28, LIST_WIDTH / 2 - 2, 20).build());

        if (results == null) {
            ClientBridge.run(Operations::globalSearch, r -> {
                this.results = r;
                refilter();
            });
        }
    }

    private void refilter() {
        rows.clear();
        scroll = 0;
        if (results == null || this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        String q = query.getValue();
        var origin = this.minecraft.player.position();
        for (SearchResults.Chest chest : results.chests()) {
            double distance = Math.sqrt(chest.pos().distToCenterSqr(origin));
            for (SearchResults.Entry entry : chest.entries()) {
                if (q.isBlank() || ItemTexts.matches(q, entry.stack())) {
                    rows.add(new Row(chest.pos(), entry, distance));
                }
            }
        }
        rows.sort(Comparator.comparingDouble(Row::distance).thenComparing(r -> r.entry().stack().getHoverName().getString()));
    }

    private int listTop() {
        return 44;
    }

    private int visibleRows() {
        return Math.max(1, (this.height - 36 - listTop()) / ROW_HEIGHT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        int left = (this.width - LIST_WIDTH) / 2;
        graphics.centeredText(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);

        if (results == null) {
            graphics.centeredText(this.font, Component.translatable("stashwise.global.scanning"), this.width / 2, listTop() + 8, 0xFFAAAAAA);
            return;
        }
        if (rows.isEmpty()) {
            graphics.centeredText(this.font, Component.translatable("stashwise.global.none"), this.width / 2, listTop() + 8, 0xFFAAAAAA);
        }
        int visible = visibleRows();
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            Row row = rows.get(scroll + i);
            int y = listTop() + i * ROW_HEIGHT;
            boolean hovered = mouseX >= left && mouseX < left + LIST_WIDTH && mouseY >= y && mouseY < y + ROW_HEIGHT;
            graphics.fill(left, y, left + LIST_WIDTH, y + ROW_HEIGHT - 1, hovered ? 0x60FFC83D : 0x40000000);
            graphics.item(row.entry().stack(), left + 2, y + 1);
            Component name = Component.literal(row.entry().stack().getHoverName().getString() + " x" + row.entry().count());
            if (row.entry().nested()) {
                name = name.copy().append(Component.translatable("stashwise.global.nested").withStyle(ChatFormatting.GRAY));
            }
            graphics.text(this.font, name, left + 22, y + 6, 0xFFFFFFFF);
            String where = row.pos().getX() + ", " + row.pos().getY() + ", " + row.pos().getZ() + "  (" + Math.round(row.distance()) + " m)";
            graphics.text(this.font, where, left + LIST_WIDTH - 4 - this.font.width(where), y + 6, 0xFFB0B0B0);
            if (hovered) {
                graphics.setTooltipForNextFrame(this.font, Component.translatable("stashwise.global.click"), mouseX, mouseY);
            }
        }
        if (results.truncated()) {
            graphics.centeredText(this.font, Component.translatable("stashwise.global.truncated", StashwiseConfig.get().maxChestsScanned),
                    this.width / 2, this.height - 40, 0xFFAAAAAA);
        }
        if (rows.size() > visible) {
            int barHeight = Math.max(8, visible * ROW_HEIGHT * visible / rows.size());
            int maxScroll = rows.size() - visible;
            int barY = listTop() + (visible * ROW_HEIGHT - barHeight) * scroll / Math.max(1, maxScroll);
            graphics.fill(left + LIST_WIDTH + 2, barY, left + LIST_WIDTH + 4, barY + barHeight, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        int left = (this.width - LIST_WIDTH) / 2;
        if (event.x() >= left && event.x() < left + LIST_WIDTH && event.y() >= listTop()) {
            int index = scroll + (int) ((event.y() - listTop()) / ROW_HEIGHT);
            if ((int) ((event.y() - listTop()) / ROW_HEIGHT) < visibleRows() && index >= 0 && index < rows.size()) {
                Highlights.show(List.of(rows.get(index).pos()));
                onClose();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, rows.size() - visibleRows());
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
            highlightAll();
            return true;
        }
        if (event.key() == InputConstants.KEY_PAGEDOWN) {
            scroll = Mth.clamp(scroll + visibleRows(), 0, Math.max(0, rows.size() - visibleRows()));
            return true;
        }
        if (event.key() == InputConstants.KEY_PAGEUP) {
            scroll = Math.max(0, scroll - visibleRows());
            return true;
        }
        return super.keyPressed(event);
    }

    private void highlightAll() {
        Set<BlockPos> positions = new LinkedHashSet<>();
        for (Row row : rows) {
            positions.add(row.pos());
        }
        if (!positions.isEmpty() && !query.getValue().isBlank()) {
            Highlights.show(positions);
            ClickActions.report(Component.translatable("stashwise.global.highlighted", positions.size()));
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
