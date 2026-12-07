package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.mixin.AbstractContainerScreenAccessor;
import io.github.r3pentless.stashwise.server.Operations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * Dodatki Stashwise do okien kontenerow: pole wyszukiwania nad oknem, male przyciski w pasku tytulu,
 * blokowanie slotow oraz przelacznik "Uzyj skrzyn" w stole rzemieslniczym. Wolane z hakow ekranu loadera.
 */
public final class ContainerAddon {

    private static final Map<Screen, ContainerAddon> ADDONS = new WeakHashMap<>();
    private static final int SLOT_SIZE = 16;
    private static final int MATCH_COLOR = 0x80FFC83D;
    private static final int DIM_COLOR = 0xB0181818;
    private static final int LOCK_COLOR = 0x60B02E26;

    private final AbstractContainerScreen<?> screen;
    private final boolean storage;
    private final boolean crafting;
    private @Nullable SearchField search;
    private final List<AbstractWidget> titleButtons = new ArrayList<>();
    private @Nullable IconButton craftToggle;
    private static boolean craftFromChests;

    private ContainerAddon(AbstractContainerScreen<?> screen) {
        this.screen = screen;
        this.storage = screen.getMenu() instanceof ChestMenu || screen.getMenu() instanceof ShulkerBoxMenu;
        this.crafting = screen.getMenu() instanceof CraftingMenu;
    }

    private static AbstractContainerScreenAccessor acc(AbstractContainerScreen<?> screen) {
        return (AbstractContainerScreenAccessor) screen;
    }

    // ------------------------------------------------------------------ haki

    public static void onInit(Screen screen, Consumer<AbstractWidget> addWidget) {
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen) || screen instanceof CreativeModeInventoryScreen) {
            return;
        }
        ContainerAddon addon = new ContainerAddon(containerScreen);
        ADDONS.put(screen, addon);
        addon.createWidgets(addWidget);
    }

    public static void onRender(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        ContainerAddon addon = ADDONS.get(screen);
        if (addon != null) {
            addon.render(graphics);
        }
    }

    /** Zwraca {@code true}, gdy klawisz zostal obsluzony i ekran ma go juz nie dostac. */
    public static boolean onKeyPressed(Screen screen, KeyEvent event) {
        ContainerAddon addon = ADDONS.get(screen);
        return addon != null && addon.keyPressed(event);
    }

    /** Zwraca {@code true}, gdy klikniecie zostalo obsluzone i ekran ma go juz nie dostac. */
    public static boolean onMouseClicked(Screen screen, MouseButtonEvent event) {
        ContainerAddon addon = ADDONS.get(screen);
        return addon != null && addon.mouseClicked(event);
    }

    public static void onRemoved(Screen screen) {
        ADDONS.remove(screen);
    }

    // ------------------------------------------------------------------ widzety

    private void createWidgets(Consumer<AbstractWidget> addWidget) {
        StashwiseConfig config = StashwiseConfig.get();
        AbstractContainerScreenAccessor a = acc(screen);
        int left = a.stashwise$leftPos();
        int top = a.stashwise$topPos();
        int width = a.stashwise$imageWidth();
        Minecraft mc = Minecraft.getInstance();

        if (storage) {
            int[] frame = searchFramePosition(left, top, width, config.showButtons ? 4 : 0);
            SearchField box = new SearchField(mc.font, frame[0], frame[1], frame[2],
                    Component.translatable("stashwise.search.narration"));
            box.setMaxLength(64);
            box.setHint(Component.translatable("stashwise.search.hint"));
            box.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("stashwise.search.tooltip")));
            this.search = box;
            addWidget.accept(box);

            if (config.showButtons) {
                int x = left + width - 7 - IconButton.SIZE;
                int y = top + 4;
                List<IconButton> buttons = new ArrayList<>();
                buttons.add(new IconButton(x, y, "sort", Component.translatable("stashwise.button.sort"),
                        () -> ClickActions.sort(screen.getMenu()), null));
                buttons.add(new IconButton(x, y, "take", Component.translatable("stashwise.button.take"),
                        () -> ClickActions.takeMatching(screen.getMenu()), null));
                buttons.add(new IconButton(x, y, "deposit", Component.translatable("stashwise.button.deposit"),
                        () -> ClickActions.depositMatching(screen.getMenu()), null));
                if (config.enableGlobalSearch) {
                    IconButton global = new IconButton(x, y, "search", Component.translatable("stashwise.button.global_search"),
                            () -> GlobalSearchScreen.open(search != null ? search.getValue() : ""), null);
                    global.active = ClientBridge.available();
                    buttons.add(global);
                }
                for (int i = 0; i < buttons.size(); i++) {
                    IconButton button = buttons.get(i);
                    button.setX(x - i * (IconButton.SIZE + 1));
                    titleButtons.add(button);
                    addWidget.accept(button);
                }
            }
        }

        if (crafting && config.enableCraftFromChests && config.showButtons) {
            IconButton toggle = new IconButton(left + width - 7 - IconButton.SIZE, top + 4, "craft",
                    Component.translatable("stashwise.button.craft"), ContainerAddon::toggleCraftFromChests, () -> craftFromChests);
            toggle.active = ClientBridge.available();
            if (!toggle.active) {
                toggle.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("stashwise.singleplayer_only")));
            }
            this.craftToggle = toggle;
            addWidget.accept(toggle);
        }
    }

    /**
     * Miejsce na pole wyszukiwania: nad oknem; gdy przy duzej skali GUI nie ma tam miejsca, z lewej albo z prawej
     * strony okna, a w ostatecznosci w pasku tytulu miedzy nazwa a przyciskami. Zwraca x, y i szerokosc ramki.
     */
    private int[] searchFramePosition(int left, int top, int width, int buttonCount) {
        int fieldWidth = Math.min(120, width);
        if (top - SearchField.FRAME_HEIGHT - 1 >= 0) {
            return new int[]{left, top - SearchField.FRAME_HEIGHT - 1, fieldWidth};
        }
        if (left - fieldWidth - 4 >= 0) {
            return new int[]{left - fieldWidth - 4, top + 2, fieldWidth};
        }
        if (left + width + 4 + fieldWidth <= screen.width) {
            return new int[]{left + width + 4, top + 2, fieldWidth};
        }
        int titleEnd = left + 8 + Minecraft.getInstance().font.width(screen.getTitle()) + 4;
        int buttonsStart = left + width - 7 - buttonCount * (IconButton.SIZE + 1);
        return new int[]{titleEnd, top + 3, Math.max(40, buttonsStart - titleEnd - 2)};
    }

    private static void toggleCraftFromChests() {
        if (!ClientBridge.available()) {
            return;
        }
        craftFromChests = !craftFromChests;
        syncCraftToggle();
        ClickActions.report(Component.translatable(craftFromChests ? "stashwise.craft.on" : "stashwise.craft.off"));
    }

    /** Przekazuje stan przelacznika na serwer zintegrowany (ten sam proces). */
    public static void syncCraftToggle() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        UUID id = player.getUUID();
        if (craftFromChests && ClientBridge.available()) {
            Operations.CRAFT_FROM_CHESTS.add(id);
        } else {
            Operations.CRAFT_FROM_CHESTS.remove(id);
        }
    }

    // ------------------------------------------------------------------ rysowanie

    private void render(GuiGraphicsExtractor graphics) {
        AbstractContainerScreenAccessor a = acc(screen);
        int left = a.stashwise$leftPos();
        int top = a.stashwise$topPos();
        int width = a.stashwise$imageWidth();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        // Ksiega receptur przesuwa okno: trzymamy przelacznik przy prawej krawedzi.
        if (craftToggle != null) {
            craftToggle.setX(left + width - 7 - IconButton.SIZE);
            craftToggle.setY(top + 4);
        }

        if (search != null) {
            String query = search.getValue();
            if (!query.isBlank()) {
                List<Slot> slots = ClickActions.containerSlots(screen.getMenu(), player);
                boolean[] match = new boolean[slots.size()];
                for (int i = 0; i < slots.size(); i++) {
                    match[i] = ItemTexts.matches(query, slots.get(i).getItem());
                }
                // Zlote tlo pod pasujacymi przedmiotami, potem (w nastepnej warstwie) przyciemnienie reszty nad przedmiotami.
                for (int i = 0; i < slots.size(); i++) {
                    if (match[i]) {
                        int x = left + slots.get(i).x;
                        int y = top + slots.get(i).y;
                        graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, MATCH_COLOR);
                    }
                }
                graphics.nextStratum();
                for (int i = 0; i < slots.size(); i++) {
                    int x = left + slots.get(i).x;
                    int y = top + slots.get(i).y;
                    if (match[i]) {
                        graphics.outline(x - 1, y - 1, SLOT_SIZE + 2, SLOT_SIZE + 2, 0xFFFFC83D);
                    } else {
                        graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, DIM_COLOR);
                    }
                }
            }
        }

        var locked = StashwiseConfig.get().lockedSlots;
        if (!locked.isEmpty()) {
            for (Map.Entry<Integer, Slot> e : ClickActions.playerSlots(screen.getMenu(), player).entrySet()) {
                if (locked.contains(e.getKey())) {
                    Slot slot = e.getValue();
                    int x = left + slot.x;
                    int y = top + slot.y;
                    graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, LOCK_COLOR);
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, io.github.r3pentless.stashwise.Stashwise.id("slot_locked"),
                            x + SLOT_SIZE - 7, y, 7, 8);
                }
            }
        }
    }

    // ------------------------------------------------------------------ wejscie

    private boolean keyPressed(KeyEvent event) {
        if (search != null && search.isFocused()) {
            if (event.isEscape() || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) {
                search.setFocused(false);
                screen.setFocused(null);
                return true;
            }
            // Wszystkie inne klawisze idą tylko do pola tekstowego: 'E' nie zamyka okna, cyfry nie przenosza przedmiotow.
            search.keyPressed(event);
            return true;
        }
        if (!storage) {
            return false;
        }
        if (StashwiseKeys.SORT.matches(event)) {
            ClickActions.sort(screen.getMenu());
            return true;
        }
        if (StashwiseKeys.DEPOSIT_MATCHING.matches(event)) {
            ClickActions.depositMatching(screen.getMenu());
            return true;
        }
        if (StashwiseKeys.TAKE_MATCHING.matches(event)) {
            ClickActions.takeMatching(screen.getMenu());
            return true;
        }
        return false;
    }

    private boolean mouseClicked(MouseButtonEvent event) {
        if (search != null && search.isFocused() && !search.isMouseOver(event.x(), event.y())) {
            search.setFocused(false);
            screen.setFocused(null);
        }
        if (StashwiseKeys.isHeld(StashwiseKeys.LOCK_SLOT)) {
            Slot hovered = acc(screen).stashwise$hoveredSlot();
            LocalPlayer player = Minecraft.getInstance().player;
            if (hovered != null && player != null && hovered.container == player.getInventory()
                    && hovered.getContainerSlot() < Inventory.INVENTORY_SIZE) {
                toggleLock(hovered.getContainerSlot());
                return true;
            }
        }
        return false;
    }

    private static void toggleLock(int inventorySlot) {
        StashwiseConfig updated = StashwiseConfig.get().copy();
        boolean nowLocked;
        if (updated.lockedSlots.contains(inventorySlot)) {
            updated.lockedSlots.remove(inventorySlot);
            nowLocked = false;
        } else {
            updated.lockedSlots.add(inventorySlot);
            nowLocked = true;
        }
        StashwiseConfig.apply(updated);
        ClickActions.report(Component.translatable(nowLocked ? "stashwise.lock.on" : "stashwise.lock.off"));
    }

    /** Wylaczenie przelacznika craftingu po wyjsciu ze swiata. */
    public static void reset() {
        craftFromChests = false;
    }
}
