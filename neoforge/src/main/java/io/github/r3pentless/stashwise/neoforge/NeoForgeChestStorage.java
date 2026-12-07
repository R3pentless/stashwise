package io.github.r3pentless.stashwise.neoforge;

import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** {@link ChestStorage} na capability przedmiotow NeoForge (ResourceHandler), wiec dziala z kontenerami modow. */
final class NeoForgeChestStorage implements ChestStorage {

    private final ResourceHandler<ItemResource> handler;

    NeoForgeChestStorage(ResourceHandler<ItemResource> handler) {
        this.handler = handler;
    }

    @Override
    public List<ItemStack> contents() {
        List<ItemStack> result = new ArrayList<>();
        for (int i = 0; i < handler.size(); i++) {
            ItemResource resource = handler.getResource(i);
            int amount = handler.getAmountAsInt(i);
            if (!resource.isEmpty() && amount > 0) {
                result.add(resource.toStack(amount));
            }
        }
        return result;
    }

    @Override
    public int insert(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = handler.insert(ItemResource.of(stack), stack.getCount(), tx);
            tx.commit();
            return inserted;
        }
    }

    @Override
    public List<ItemStack> extract(Predicate<ItemStack> filter, int max) {
        List<ItemStack> result = new ArrayList<>();
        int remaining = max;
        for (int i = 0; i < handler.size() && remaining > 0; i++) {
            ItemResource resource = handler.getResource(i);
            if (resource.isEmpty() || handler.getAmountAsInt(i) <= 0 || !filter.test(resource.toStack())) {
                continue;
            }
            int stackSize = Math.max(1, resource.toStack().getMaxStackSize());
            int extracted;
            try (Transaction tx = Transaction.openRoot()) {
                extracted = handler.extract(i, resource, Math.min(remaining, stackSize), tx);
                tx.commit();
            }
            if (extracted > 0) {
                result.add(resource.toStack(extracted));
                remaining -= extracted;
            }
        }
        return result;
    }
}
