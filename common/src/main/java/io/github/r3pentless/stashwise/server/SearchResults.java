package io.github.r3pentless.stashwise.server;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Wynik skanu do wyszukiwania globalnego. Same kopie stackow, bez odwolan do swiata. */
public record SearchResults(BlockPos origin, List<Chest> chests, boolean truncated) {

    /** Jeden kontener. {@code icon} to przedmiot bloku (do listy wynikow). */
    public record Chest(BlockPos pos, ItemStack icon, List<Entry> entries) {
    }

    /** Laczna ilosc jednego rodzaju przedmiotu w kontenerze; {@code nested} = lezy w shulkerze lub worku w srodku. */
    public record Entry(ItemStack stack, int count, boolean nested) {
    }
}
