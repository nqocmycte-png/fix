package dev.cart3r.client.build;

import dev.cart3r.client.schematic.BlockEntry;
import dev.cart3r.client.schematic.SpongeSchematicReader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

import java.nio.file.Path;
import java.util.List;

/**
 * Conservative builder: uses normal client interactions, so server permissions,
 * reach checks, cooldowns and anti-cheat rules remain authoritative.
 */
public final class SchematicBuilder {
    private List<BuildPlanner.PlannedBlock> plan = List.of();
    private int cursor;
    private boolean running;
    private int delayTicks = 4;
    private int tickWait;
    private String status = "No schematic loaded.";

    public void load(Path file, BlockPos origin) throws Exception {
        List<BlockEntry> entries = SpongeSchematicReader.read(file);
        plan = new BuildPlanner().plan(entries, origin);
        cursor = 0;
        running = false;
        status = "Loaded " + plan.size() + " blocks.";
    }

    public void start() {
        if (!plan.isEmpty()) { running = true; status = "Building..."; }
    }
    public void pause() { running = false; status = "Paused."; }
    public boolean isRunning() { return running; }
    public String status() { return status; }
    public int total() { return plan.size(); }
    public int placed() { return cursor; }
    public void setDelayTicks(int ticks) { delayTicks = Math.max(1, Math.min(20, ticks)); }

    public void tick(MinecraftClient client) {
        if (!running || client.player == null || client.world == null ||
                client.interactionManager == null) return;
        if (client.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR) {
            pause(); status = "Cannot build in spectator mode."; return;
        }
        if (tickWait-- > 0) return;
        if (cursor >= plan.size()) {
            running = false; status = "Build complete."; return;
        }

        BuildPlanner.PlannedBlock target = plan.get(cursor);
        if (!client.world.isChunkLoaded(target.pos())) {
            status = "Waiting for chunk at " + target.pos().toShortString();
            tickWait = 10; return;
        }
        BlockState existing = client.world.getBlockState(target.pos());
        if (existing.equals(target.state())) {
            cursor++; tickWait = 0; return;
        }

        int slot = findItemSlot(client.player, target.state());
        if (slot < 0) {
            running = false;
            status = "Missing item for " + target.state().getBlock().getName().getString();
            return;
        }
        client.player.getInventory().selectedSlot = slot;
        BlockHitResult hit = findSupport(client, target.pos());
        if (hit == null) {
            status = "No valid support face for " + target.pos().toShortString();
            tickWait = 10; return;
        }

        ItemStack held = client.player.getMainHandStack();
        var result = client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) {
            client.player.swingHand(Hand.MAIN_HAND);
            cursor++;
            tickWait = delayTicks;
            status = "Placed " + cursor + " / " + plan.size();
        } else {
            status = "Placement rejected; check permissions, reach and block rules.";
            tickWait = 10;
        }
    }

    private int findItemSlot(ClientPlayerEntity player, BlockState state) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            if (state.isOf(net.minecraft.block.Blocks.WATER)) {
                if (stack.isOf(Items.WATER_BUCKET)) return i;
            } else if (state.isOf(net.minecraft.block.Blocks.LAVA)) {
                if (stack.isOf(Items.LAVA_BUCKET)) return i;
            } else if (stack.getItem() instanceof BlockItem item && item.getBlock() == state.getBlock()) {
                return i;
            }
        }
        return -1;
    }

    private BlockHitResult findSupport(MinecraftClient client, BlockPos target) {
        for (Direction side : Direction.values()) {
            BlockPos neighbor = target.offset(side);
            if (!client.world.getBlockState(neighbor).isSideSolidFullSquare(client.world, neighbor, side.getOpposite()))
                continue;
            Vec3d hitPos = Vec3d.ofCenter(neighbor).add(
                    side.getOffsetX() * -0.5, side.getOffsetY() * -0.5, side.getOffsetZ() * -0.5);
            return new BlockHitResult(hitPos, side.getOpposite(), neighbor, false);
        }
        return null;
    }
}
