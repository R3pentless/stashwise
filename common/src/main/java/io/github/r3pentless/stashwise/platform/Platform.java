package io.github.r3pentless.stashwise.platform;

import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

/** Rzeczy zalezne od loadera. Implementacje: FabricPlatform i NeoForgePlatform (ServiceLoader). */
public interface Platform {

    String loaderName();

    Path configDir();

    boolean isModLoaded(String modId);

    /**
     * Magazyn przedmiotow bloku przez standardowe API loadera (Fabric Transfer API / NeoForge capabilities),
     * wiec dziala tez z kontenerami z innych modow. {@code null}, gdy blok nie ma magazynu.
     */
    @Nullable ChestStorage storageAt(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity);

    /**
     * Wywoluje zdarzenie uzycia bloku tak, jakby gracz kliknal go prawym przyciskiem. Mody od claimow i zamkow
     * slychaja tego zdarzenia. Zwraca {@code false}, gdy ktorys z nich odmowil.
     */
    boolean allowsBlockUse(ServerPlayer player, BlockHitResult hit);
}
