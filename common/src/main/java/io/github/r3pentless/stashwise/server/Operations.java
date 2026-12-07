package io.github.r3pentless.stashwise.server;

import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Operacje na pobliskich kontenerach. Wywolywane wylacznie na watku serwera (w wersji 1.0: serwer zintegrowany
 * singla lub LAN-u). Kazda operacja wykonuje sie w calosci w jednym ticku, wiec rozlaczenie gracza nie moze
 * jej przerwac w polowie.
 */
public final class Operations {

    /** Gracze, ktorzy wlaczyli w stole rzemieslniczym przelacznik "Uzyj skrzyn". */
    public static final Set<UUID> CRAFT_FROM_CHESTS = ConcurrentHashMap.newKeySet();

    private static final Map<UUID, CachedScan> CACHE = new ConcurrentHashMap<>();

    private Operations() {
    }

    // ---------------------------------------------------------------- wyszukiwanie globalne

    public static SearchResults globalSearch(ServerPlayer player) {
        StashwiseConfig config = StashwiseConfig.get();
        long now = System.currentTimeMillis();
        CachedScan cached = CACHE.get(player.getUUID());
        if (cached != null && now - cached.time() <= config.cacheMillis && cached.origin().equals(player.blockPosition())) {
            return cached.results();
        }
        List<ScannedChest> chests = ChestScanner.scan(player, config.searchRadius);
        List<SearchResults.Chest> out = new ArrayList<>();
        for (ScannedChest chest : chests) {
            out.add(new SearchResults.Chest(chest.pos(), new ItemStack(chest.state().getBlock().asItem()), summarize(chest.storage())));
        }
        SearchResults results = new SearchResults(player.blockPosition(), out, chests.size() >= config.maxChestsScanned);
        CACHE.put(player.getUUID(), new CachedScan(now, player.blockPosition(), results));
        return results;
    }

    static List<SearchResults.Entry> summarize(ChestStorage storage) {
        Map<StackKey, int[]> direct = new LinkedHashMap<>();
        Map<StackKey, int[]> nested = new LinkedHashMap<>();
        for (ItemStack stack : storage.contents()) {
            add(direct, stack, stack.getCount());
            ItemContainerContents container = stack.get(DataComponents.CONTAINER);
            if (container != null) {
                container.nonEmptyItemCopyStream().forEach(inner -> add(nested, inner, inner.getCount() * stack.getCount()));
            }
            BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
            if (bundle != null) {
                bundle.itemCopies().forEach(inner -> add(nested, inner, inner.getCount() * stack.getCount()));
            }
        }
        List<SearchResults.Entry> entries = new ArrayList<>();
        direct.forEach((k, n) -> entries.add(new SearchResults.Entry(k.stack(), n[0], false)));
        nested.forEach((k, n) -> entries.add(new SearchResults.Entry(k.stack(), n[0], true)));
        return entries;
    }

    private static void add(Map<StackKey, int[]> map, ItemStack stack, int count) {
        if (stack.isEmpty()) {
            return;
        }
        map.computeIfAbsent(new StackKey(stack.copyWithCount(1)), k -> new int[1])[0] += count;
    }

    // ---------------------------------------------------------------- wrzucanie do pobliskich skrzyn

    /** Wynik autosortu: ile sztuk przeniesiono, do ilu kontenerow, ile slotow zostalo bez pasujacej skrzyni. */
    public record DepositResult(int moved, int chestsUsed, int leftoverSlots) {
    }

    /**
     * Wrzuca glowny ekwipunek (bez paska szybkiego wyboru, pancerza, drugiej reki i zablokowanych slotow)
     * do najblizszych kontenerow, w ktorych juz lezy przedmiot tego samego typu.
     */
    public static DepositResult depositNearby(ServerPlayer player, Set<Integer> lockedSlots) {
        StashwiseConfig config = StashwiseConfig.get();
        List<ScannedChest> chests = ChestScanner.scan(player, config.depositRadius);
        List<Set<Item>> chestTypes = new ArrayList<>();
        for (ScannedChest chest : chests) {
            Set<Item> types = new HashSet<>();
            for (ItemStack s : chest.storage().contents()) {
                types.add(s.getItem());
            }
            chestTypes.add(types);
        }

        Inventory inventory = player.getInventory();
        int moved = 0;
        int leftover = 0;
        Set<BlockPos> used = new HashSet<>();
        for (int slot = Inventory.SELECTION_SIZE; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (lockedSlots.contains(slot)) {
                continue;
            }
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            for (int i = 0; i < chests.size() && !stack.isEmpty(); i++) {
                if (!chestTypes.get(i).contains(stack.getItem())) {
                    continue;
                }
                int inserted = chests.get(i).storage().insert(stack);
                if (inserted > 0) {
                    stack.shrink(inserted);
                    moved += inserted;
                    used.add(chests.get(i).pos());
                }
            }
            if (!stack.isEmpty()) {
                leftover++;
            }
            inventory.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        inventory.setChanged();
        player.containerMenu.broadcastChanges();
        return new DepositResult(moved, used.size(), leftover);
    }

    // ---------------------------------------------------------------- crafting z pobliskich skrzyn

    /**
     * Przed ulozeniem receptury z ksiegi receptur dobiera z pobliskich skrzyn skladniki, ktorych brakuje
     * w ekwipunku. Liczy jeden komplet (albo pelne stacki przy Shift), wiec dziala tez przy kolejnych kliknieciach.
     * Zwraca liczbe dobranych sztuk.
     */
    public static int pullIngredients(ServerPlayer player, RecipeHolder<?> recipe, boolean useMaxItems) {
        StashwiseConfig config = StashwiseConfig.get();
        List<Ingredient> ingredients = recipe.value().placementInfo().ingredients();
        if (ingredients.isEmpty()) {
            return 0;
        }
        Map<Ingredient, Integer> perCraft = new LinkedHashMap<>();
        for (Ingredient ingredient : ingredients) {
            perCraft.merge(ingredient, 1, Integer::sum);
        }
        int sets = useMaxItems ? maxSets(ingredients) : 1;

        Inventory inventory = player.getInventory();
        List<ScannedChest> chests = null;
        int pulled = 0;
        for (Map.Entry<Ingredient, Integer> e : perCraft.entrySet()) {
            Ingredient ingredient = e.getKey();
            int needed = e.getValue() * sets;
            int have = 0;
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                ItemStack s = inventory.getItem(slot);
                if (!s.isEmpty() && ingredient.test(s)) {
                    have += s.getCount();
                }
            }
            int missing = needed - have;
            if (missing <= 0) {
                continue;
            }
            if (chests == null) {
                chests = ChestScanner.scan(player, config.craftRadius);
            }
            for (ScannedChest chest : chests) {
                if (missing <= 0) {
                    break;
                }
                for (ItemStack taken : chest.storage().extract(ingredient::test, missing)) {
                    int count = taken.getCount();
                    inventory.add(taken);
                    if (!taken.isEmpty()) {
                        // Ekwipunek pelny: oddajemy reszte do tej samej skrzyni i konczymy.
                        int back = chest.storage().insert(taken);
                        if (back < taken.getCount()) {
                            player.drop(taken.copyWithCount(taken.getCount() - back), false, Prediction.SERVER_ONLY);
                        }
                        count -= taken.getCount();
                        missing -= count;
                        pulled += count;
                        inventory.setChanged();
                        return pulled;
                    }
                    missing -= count;
                    pulled += count;
                }
            }
        }
        inventory.setChanged();
        return pulled;
    }

    private static int maxSets(List<Ingredient> ingredients) {
        int max = 64;
        for (Ingredient ingredient : ingredients) {
            int stack = ingredient.items().mapToInt(h -> h.value().getDefaultMaxStackSize()).min().orElse(64);
            max = Math.min(max, stack);
        }
        return Math.max(1, max);
    }

    /** Czyszczenie po wyjsciu z swiata. */
    public static void clear() {
        CACHE.clear();
        CRAFT_FROM_CHESTS.clear();
    }

    private record CachedScan(long time, BlockPos origin, SearchResults results) {
    }

    /** Klucz "ten sam przedmiot i te same komponenty" do agregacji. */
    private record StackKey(ItemStack stack) {
        @Override
        public boolean equals(Object o) {
            return o instanceof StackKey other && ItemStack.isSameItemSameComponents(stack, other.stack);
        }

        @Override
        public int hashCode() {
            return ItemStack.hashItemAndComponents(stack);
        }
    }
}
