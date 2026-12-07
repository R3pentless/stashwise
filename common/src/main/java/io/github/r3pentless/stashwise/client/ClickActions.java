package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.logic.ClickPlanner;
import io.github.r3pentless.stashwise.logic.Matching;
import io.github.r3pentless.stashwise.logic.SortKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sortowanie i przenoszenie w otwartym kontenerze wylacznie przez zwykle klikniecia, ktore serwer i tak
 * sprawdza. Dzieki temu dziala w singlu i na kazdym serwerze, bez moda po stronie serwera i bez oszukiwania.
 */
public final class ClickActions {

    private ClickActions() {
    }

    /** Sloty kontenera (bez ekwipunku gracza). */
    public static List<Slot> containerSlots(AbstractContainerMenu menu, LocalPlayer player) {
        List<Slot> result = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (slot.container != player.getInventory()) {
                result.add(slot);
            }
        }
        return result;
    }

    /** Sloty ekwipunku gracza w menu, po indeksie w ekwipunku (0-8 pasek, 9-35 glowny). */
    public static Map<Integer, Slot> playerSlots(AbstractContainerMenu menu, LocalPlayer player) {
        Map<Integer, Slot> result = new HashMap<>();
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory() && slot.getContainerSlot() < Inventory.INVENTORY_SIZE) {
                result.put(slot.getContainerSlot(), slot);
            }
        }
        return result;
    }

    public static void sort(AbstractContainerMenu menu) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || !menu.getCarried().isEmpty()) {
            return;
        }
        List<Slot> slots = containerSlots(menu, player);
        Map<ItemTexts.StackIdentity, Integer> totals = new HashMap<>();
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) {
                totals.merge(new ItemTexts.StackIdentity(stack.copyWithCount(1)), stack.getCount(), Integer::sum);
            }
        }
        List<ClickPlanner.Slot<SortKey>> model = new ArrayList<>();
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty() || !slot.mayPickup(player) || !slot.mayPlace(stack)) {
                // Slot, ktorego nie wolno ruszac, wyklucza sortowanie: lepiej nic nie zrobic niz zostawic balagan.
                if (!stack.isEmpty()) {
                    return;
                }
                model.add(null);
            } else {
                int max = Math.max(1, Math.min(slot.getMaxStackSize(stack), stack.getMaxStackSize()));
                if (stack.getCount() > max) {
                    // Przepelniony slot (mozliwy w kontenerach z modow): klikniecia nie odtworza go wiernie.
                    return;
                }
                model.add(new ClickPlanner.Slot<>(ItemTexts.sortKey(stack, totals), stack.getCount(), max));
            }
        }
        List<Integer> clicks;
        try {
            clicks = ClickPlanner.planSort(model, StashwiseConfig.get().sortMode.comparator());
        } catch (IllegalStateException e) {
            return;
        }
        for (int index : clicks) {
            mc.gameMode.handleContainerInput(menu.containerId, slots.get(index).index, 0, ContainerInput.PICKUP, player);
        }
    }

    /** Wrzuca do kontenera przedmioty, ktore juz w nim leza. Pomija pasek szybkiego wyboru i zablokowane sloty. */
    public static int depositMatching(AbstractContainerMenu menu) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || !menu.getCarried().isEmpty()) {
            return 0;
        }
        Set<Item> containerTypes = new HashSet<>();
        for (Slot slot : containerSlots(menu, player)) {
            if (slot.hasItem()) {
                containerTypes.add(slot.getItem().getItem());
            }
        }
        Map<Integer, Slot> playerSlots = playerSlots(menu, player);
        List<Item> types = new ArrayList<>();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            Slot slot = playerSlots.get(i);
            types.add(slot == null || !slot.hasItem() ? null : slot.getItem().getItem());
        }
        List<Integer> candidates = new ArrayList<>();
        for (int i = Inventory.SELECTION_SIZE; i < Inventory.INVENTORY_SIZE; i++) {
            candidates.add(i);
        }
        List<Integer> chosen = Matching.slotsToDeposit(types, candidates, StashwiseConfig.get().lockedSlots, containerTypes);
        for (int index : chosen) {
            mc.gameMode.handleContainerInput(menu.containerId, playerSlots.get(index).index, 0, ContainerInput.QUICK_MOVE, player);
        }
        return chosen.size();
    }

    /** Zabiera z kontenera przedmioty, ktore gracz juz ma w ekwipunku (uzupelnia zapasy). */
    public static int takeMatching(AbstractContainerMenu menu) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || !menu.getCarried().isEmpty()) {
            return 0;
        }
        Set<Item> playerTypes = new HashSet<>();
        for (Slot slot : playerSlots(menu, player).values()) {
            if (slot.hasItem()) {
                playerTypes.add(slot.getItem().getItem());
            }
        }
        List<Slot> slots = containerSlots(menu, player);
        List<Item> types = new ArrayList<>();
        for (Slot slot : slots) {
            types.add(slot.hasItem() ? slot.getItem().getItem() : null);
        }
        List<Integer> chosen = Matching.slotsToTake(types, playerTypes);
        for (int index : chosen) {
            mc.gameMode.handleContainerInput(menu.containerId, slots.get(index).index, 0, ContainerInput.QUICK_MOVE, player);
        }
        return chosen.size();
    }

    static void report(Component message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(message);
        }
    }
}
