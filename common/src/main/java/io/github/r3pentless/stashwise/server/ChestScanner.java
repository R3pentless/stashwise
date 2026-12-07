package io.github.r3pentless.stashwise.server;

import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.platform.Services;
import io.github.r3pentless.stashwise.storage.ChestStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Szuka kontenerow wokol gracza. Tylko na zadanie gracza, nigdy co tick: przeglada block entities
 * w juz zaladowanych chunkach (nie laduje nowych), od najblizszych, z limitem {@code maxChestsScanned}.
 */
public final class ChestScanner {

    private ChestScanner() {
    }

    public static List<ScannedChest> scan(ServerPlayer player, int radius) {
        StashwiseConfig config = StashwiseConfig.get();
        ServerLevel level = player.level();
        BlockPos center = player.blockPosition();
        double radiusSq = (double) radius * radius;

        List<Candidate> candidates = new ArrayList<>();
        int minCx = SectionPos.blockToSectionCoord(center.getX() - radius);
        int maxCx = SectionPos.blockToSectionCoord(center.getX() + radius);
        int minCz = SectionPos.blockToSectionCoord(center.getZ() - radius);
        int maxCz = SectionPos.blockToSectionCoord(center.getZ() + radius);
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (Map.Entry<BlockPos, BlockEntity> e : chunk.getBlockEntities().entrySet()) {
                    BlockPos pos = e.getKey();
                    double d = pos.distToCenterSqr(player.position());
                    if (d <= radiusSq) {
                        candidates.add(new Candidate(pos.immutable(), e.getValue(), d));
                    }
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::distanceSq));

        List<ScannedChest> result = new ArrayList<>();
        for (Candidate c : candidates) {
            if (result.size() >= config.maxChestsScanned) {
                break;
            }
            BlockState state = level.getBlockState(c.pos());
            if (!isEligible(player, level, c.pos(), state, c.blockEntity(), config)) {
                continue;
            }
            ChestStorage storage = Services.PLATFORM.storageAt(level, c.pos(), state, c.blockEntity());
            if (storage == null) {
                continue;
            }
            if (!AccessGuard.canUse(player, c.pos())) {
                continue;
            }
            result.add(new ScannedChest(c.pos(), state, storage, c.distanceSq()));
        }
        return result;
    }

    private static boolean isEligible(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state,
                                      BlockEntity be, StashwiseConfig config) {
        if (be.isRemoved()) {
            return false;
        }
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (config.excludedBlocks.contains(blockId)) {
            return false;
        }
        // Skrzynie z lootem, ktorego jeszcze nikt nie wygenerowal: nie ruszamy (otwarcie wygenerowaloby loot).
        if (be instanceof RandomizableContainer randomizable && randomizable.getLootTable() != null) {
            return false;
        }
        // Zamek vanilli (komponent LOCK): bez pasujacego klucza w rece nie ruszamy.
        if (be instanceof BaseContainerBlockEntity container && container.isLocked() && !container.canOpen(player)) {
            return false;
        }
        // Podwojna skrzynia: obie polowki daja ten sam wspolny magazyn, bierzemy tylko jedna.
        if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            Direction toOther = ChestBlock.getConnectedDirection(state);
            BlockPos other = pos.relative(toOther);
            if (level.getBlockState(other).is(state.getBlock()) && other.compareTo(pos) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Hit result jak przy kliknieciu w srodek gornej sciany bloku. */
    static BlockHitResult hitFor(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }

    private record Candidate(BlockPos pos, BlockEntity blockEntity, double distanceSq) {
    }
}
