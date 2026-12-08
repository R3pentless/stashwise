package io.github.r3pentless.stashwise.fabric;

import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** {@link ChestStorage} na Fabric Transfer API (dziala z kazdym kontenerem, ktory je udostepnia). */
final class FabricChestStorage implements ChestStorage {

    private final Storage<ItemVariant> storage;

    FabricChestStorage(Storage<ItemVariant> storage) {
        this.storage = storage;
    }

    @Override
    public List<ItemStack> contents() {
        List<ItemStack> result = new ArrayList<>();
        for (StorageView<ItemVariant> view : storage.nonEmptyViews()) {
            result.add(view.getResource().toStack((int) Math.min(Integer.MAX_VALUE, view.getAmount())));
        }
        return result;
    }

    @Override
    public int insert(ItemStack stack) {
        if (stack.isEmpty() || !storage.supportsInsertion()) {
            return 0;
        }
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), tx);
            tx.commit();
            return (int) inserted;
        }
    }

    @Override
    public List<ItemStack> extract(Predicate<ItemStack> filter, int max) {
        List<ItemStack> result = new ArrayList<>();
        if (max <= 0 || !storage.supportsExtraction()) {
            return result;
        }
        // Najpierw zbieramy pasujace rodzaje, potem wyjmujemy: nie modyfikujemy magazynu w trakcie iteracji.
        List<ItemVariant> variants = new ArrayList<>();
        for (StorageView<ItemVariant> view : storage.nonEmptyViews()) {
            ItemVariant variant = view.getResource();
            if (!variants.contains(variant) && filter.test(variant.toStack())) {
                variants.add(variant);
            }
        }
        int remaining = max;
        for (ItemVariant variant : variants) {
            if (remaining <= 0) {
                break;
            }
            int stackSize = Math.max(1, variant.toStack().getMaxStackSize());
            while (remaining > 0) {
                long extracted;
                try (Transaction tx = Transaction.openOuter()) {
                    extracted = storage.extract(variant, Math.min(remaining, stackSize), tx);
                    tx.commit();
                }
                if (extracted <= 0) {
                    break;
                }
                result.add(variant.toStack((int) extracted));
                remaining -= (int) extracted;
            }
        }
        return result;
    }
}
