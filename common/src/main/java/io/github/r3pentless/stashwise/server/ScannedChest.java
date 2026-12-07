package io.github.r3pentless.stashwise.server;

import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Kontener znaleziony w poblizu gracza, juz po kontroli dostepu. */
public record ScannedChest(BlockPos pos, BlockState state, ChestStorage storage, double distanceSq) {
}
