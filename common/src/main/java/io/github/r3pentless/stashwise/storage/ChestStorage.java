package io.github.r3pentless.stashwise.storage;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Predicate;

/** Wspolny widok magazynu przedmiotow niezalezny od loadera. Uzywany tylko na watku serwera. */
public interface ChestStorage {

    /** Kopie niepustych stackow w magazynie (moga przekraczac 64 dla magazynow z modow). */
    List<ItemStack> contents();

    /** Wklada ile sie da z {@code stack} (stack nie jest zmieniany). Zwraca liczbe wlozonych sztuk. */
    int insert(ItemStack stack);

    /**
     * Wyjmuje do {@code max} sztuk przedmiotow spelniajacych filtr. Zwraca wyjete stacki
     * (kazdy o rozmiarze najwyzej maksymalnego stacka danego przedmiotu).
     */
    List<ItemStack> extract(Predicate<ItemStack> filter, int max);
}
