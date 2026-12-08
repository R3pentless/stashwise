package io.github.r3pentless.stashwise.neoforge;

import io.github.r3pentless.stashwise.platform.Platform;
import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

public final class NeoForgePlatform implements Platform {

    @Override
    public String loaderName() {
        return "neoforge";
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public @Nullable ChestStorage storageAt(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, state, blockEntity, null);
        if (handler == null) {
            handler = level.getCapability(Capabilities.Item.BLOCK, pos, state, blockEntity, Direction.UP);
        }
        return handler == null ? null : new NeoForgeChestStorage(handler);
    }

    @Override
    public boolean allowsBlockUse(ServerPlayer player, BlockHitResult hit) {
        PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, hit.getBlockPos(), hit);
        return !event.isCanceled() && event.getUseBlock() != TriState.FALSE;
    }
}
