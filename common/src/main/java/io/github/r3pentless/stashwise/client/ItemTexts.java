package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.logic.Matching;
import io.github.r3pentless.stashwise.logic.SortKey;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Teksty i klucze przedmiotow uzywane przez wyszukiwanie i sortowanie po stronie klienta. */
public final class ItemTexts {

    private ItemTexts() {
    }

    /** Teksty, po ktorych mozna znalezc przedmiot: nazwa wyswietlana (z paczki jezykowej), nazwa bazowa, id. */
    public static List<String> texts(ItemStack stack) {
        List<String> texts = new ArrayList<>(3);
        texts.add(stack.getHoverName().getString());
        texts.add(stack.getItemName().getString());
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        texts.add(id.replace('_', ' '));
        return texts;
    }

    /** Pasuje sam przedmiot albo cos, co lezy w nim (shulker, worek). */
    public static boolean matches(String query, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (Matching.matchesQuery(query, texts(stack))) {
            return true;
        }
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null && container.nonEmptyItemCopyStream().anyMatch(inner -> Matching.matchesQuery(query, texts(inner)))) {
            return true;
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return bundle != null && bundle.itemCopies().anyMatch(inner -> Matching.matchesQuery(query, texts(inner)));
    }

    /** Kategoria do sortowania: bron, narzedzia, pancerz, jedzenie, mikstury, bloki, reszta. */
    public static int category(ItemStack stack) {
        if (stack.has(DataComponents.WEAPON)) {
            return 0;
        }
        if (stack.has(DataComponents.TOOL)) {
            return 1;
        }
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null && equippable.slot().isArmor()) {
            return 2;
        }
        if (stack.has(DataComponents.FOOD)) {
            return 3;
        }
        if (stack.has(DataComponents.POTION_CONTENTS) || stack.has(DataComponents.CONSUMABLE)) {
            return 4;
        }
        if (stack.getItem() instanceof BlockItem) {
            return 5;
        }
        return 6;
    }

    /** Klucz sortowania; {@code totals} = laczna ilosc danego rodzaju w sortowanym kontenerze. */
    public static SortKey sortKey(ItemStack stack, Map<StackIdentity, Integer> totals) {
        StackIdentity identity = new StackIdentity(stack.copyWithCount(1));
        return new SortKey(identity, category(stack), stack.getHoverName().getString(),
                BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getComponentsPatch().toString(),
                totals.getOrDefault(identity, stack.getCount()));
    }

    /** Rownosc "ten sam przedmiot i te same komponenty", czyli "mozna polaczyc w stack". */
    public record StackIdentity(ItemStack stack) {
        @Override
        public boolean equals(Object o) {
            return o instanceof StackIdentity other && ItemStack.isSameItemSameComponents(stack, other.stack);
        }

        @Override
        public int hashCode() {
            return ItemStack.hashItemAndComponents(stack);
        }
    }
}
