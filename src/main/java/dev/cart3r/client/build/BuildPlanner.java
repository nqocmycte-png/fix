package dev.cart3r.client.build;

import dev.cart3r.client.schematic.BlockEntry;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * Dependency-aware ordering heuristic.
 * Solid support blocks are scheduled before attachables; gravity blocks later;
 * fluids are deliberately deferred to the final phase.
 */
public final class BuildPlanner {
    public enum Phase { FOUNDATION, SOLID, ATTACHABLE, GRAVITY, FLUID }

    public record PlannedBlock(BlockPos pos, BlockState state, Phase phase) { }

    public List<PlannedBlock> plan(List<BlockEntry> entries, BlockPos origin) {
        List<PlannedBlock> result = new ArrayList<>();
        for (BlockEntry e : entries) {
            BlockState state = e.state();
            Phase phase = classify(state);
            result.add(new PlannedBlock(origin.add(e.relativePos()), state, phase));
        }
        result.sort(Comparator.comparing(PlannedBlock::phase)
                .thenComparingInt(p -> p.pos().getY())
                .thenComparingInt(p -> p.pos().getZ())
                .thenComparingInt(p -> p.pos().getX()));
        return result;
    }

    private Phase classify(BlockState s) {
        if (s.isOf(Blocks.WATER) || s.isOf(Blocks.LAVA)) return Phase.FLUID;
        if (s.getBlock() instanceof net.minecraft.block.FallingBlock) return Phase.GRAVITY;
        if (s.isOf(Blocks.TORCH) || s.isOf(Blocks.WALL_TORCH) ||
                s.isOf(Blocks.LADDER) || s.isOf(Blocks.LEVER) ||
                s.isOf(Blocks.STONE_BUTTON) || s.isOf(Blocks.OAK_BUTTON)) return Phase.ATTACHABLE;
        if (s.isOf(Blocks.BEDROCK) || s.isOf(Blocks.OBSIDIAN)) return Phase.FOUNDATION;
        return Phase.SOLID;
    }
}
