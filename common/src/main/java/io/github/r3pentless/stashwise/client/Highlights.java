package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.config.StashwiseConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Obrys znalezionej skrzyni widoczny przez sciany, tylko u tego gracza. Uzywa wbudowanych w gre "gizmos"
 * (te same co narzedzia debugowania), wiec nie potrzeba wlasnego renderera ani mixina. Obrysy trzymamy u siebie
 * i zglaszamy co tick, zeby znikaly po wyjsciu ze swiata albo zmianie wymiaru.
 */
public final class Highlights {

    private record Outline(AABB box, ResourceKey<Level> dimension, long expiresAt) {
    }

    private static final List<Outline> OUTLINES = new ArrayList<>();

    private Highlights() {
    }

    public static void show(Collection<BlockPos> positions) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || positions.isEmpty()) {
            return;
        }
        OUTLINES.clear();
        long expiresAt = System.currentTimeMillis() + StashwiseConfig.get().highlightSeconds * 1000L;
        for (BlockPos pos : positions) {
            OUTLINES.add(new Outline(boxFor(pos, mc.level.getBlockState(pos)), mc.level.dimension(), expiresAt));
        }
    }

    /** Wolane co tick klienta: zglasza zywe obrysy na jedna klatke. */
    public static void tick(Minecraft mc) {
        if (OUTLINES.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        OUTLINES.removeIf(outline -> outline.expiresAt() < now);
        if (mc.level == null) {
            OUTLINES.clear();
            return;
        }
        StashwiseConfig config = StashwiseConfig.get();
        int color = config.highlightArgb();
        int fill = (color & 0x00FFFFFF) | 0x30000000;
        try (Gizmos.TemporaryCollection ignored = mc.collectPerTickGizmos()) {
            for (Outline outline : OUTLINES) {
                if (outline.dimension() == mc.level.dimension()) {
                    Gizmos.cuboid(outline.box(), GizmoStyle.strokeAndFill(color, 2.5F, fill)).setAlwaysOnTop();
                }
            }
        }
    }

    public static void clear() {
        OUTLINES.clear();
    }

    private static AABB boxFor(BlockPos pos, BlockState state) {
        AABB box = new AABB(pos);
        if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            box = box.minmax(new AABB(pos.relative(ChestBlock.getConnectedDirection(state))));
        }
        return box.inflate(0.02);
    }
}
