package io.github.r3pentless.stashwise.fabric;

import io.github.r3pentless.stashwise.platform.Platform;
import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

public final class FabricPlatform implements Platform {

    @Override
    public String loaderName() {
        return "fabric";
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public @Nullable ChestStorage storageAt(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, state, blockEntity, null);
        if (storage == null) {
            storage = ItemStorage.SIDED.find(level, pos, state, blockEntity, Direction.UP);
        }
        return storage == null ? null : new FabricChestStorage(storage);
    }

    @Override
    public boolean allowsBlockUse(ServerPlayer player, BlockHitResult hit) {
        InteractionResult result = UseBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, hit);
        return !(result instanceof InteractionResult.Fail);
    }
}
