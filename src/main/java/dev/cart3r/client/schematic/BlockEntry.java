package dev.cart3r.client.schematic;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public record BlockEntry(BlockPos relativePos, BlockState state) { }
