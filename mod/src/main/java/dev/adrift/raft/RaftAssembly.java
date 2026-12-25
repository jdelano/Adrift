package dev.adrift.raft;

import dev.adrift.registry.ModRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Setting sail (a raft's blocks become a {@link RaftEntity}) and dropping anchor (they become blocks again). */
public final class RaftAssembly {
    /** How far below the helm the water can be. */
    private static final int WATER_SEARCH = 16;
    /** Removing a raft's blocks: tell clients, but don't touch neighbours, drop anything or empty containers. */
    private static final int LIFT_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
            | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
    private static final Rotation[] QUARTERS = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    private RaftAssembly() {}

    /**
     * Sets sail from the helm at {@code helm}: everything joined to it, face to face, above the water's surface becomes
     * the raft. Returns why it couldn't, or null once it's sailing.
     */
    public static @Nullable Component setSail(ServerLevel level, BlockPos helm) {
        BlockState helmState = level.getBlockState(helm);
        if (!(helmState.getBlock() instanceof HelmBlock)) return Component.translatable("message.adrift.no_helm");
        int surface = Integer.MIN_VALUE;
        for (int y = helm.getY() - 1; y >= helm.getY() - WATER_SEARCH; y--) {
            if (!level.getFluidState(new BlockPos(helm.getX(), y, helm.getZ())).isEmpty()) {
                surface = y;
                break;
            }
        }
        if (surface == Integer.MIN_VALUE) return Component.translatable("message.adrift.not_on_water");
        int lowest = surface + 1;

        Set<BlockPos> found = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        found.add(helm);
        queue.add(helm);
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = at.relative(direction);
                if (next.getY() < lowest || found.contains(next)) continue;
                BlockState state = level.getBlockState(next);
                if (state.isAir() || state.getBlock() instanceof LiquidBlock) continue;
                found.add(next);
                if (found.size() > RaftEntity.MAX_BLOCKS) return Component.translatable("message.adrift.too_big", RaftEntity.MAX_BLOCKS);
                queue.add(next);
            }
        }
        for (BlockPos at : found) {
            BlockPos below = at.below();
            if (found.contains(below)) continue;
            BlockState under = level.getBlockState(below);
            if (!under.isAir() && under.getFluidState().isEmpty()) return Component.translatable("message.adrift.aground");
        }

        List<RaftBlock> blocks = new ArrayList<>(found.size());
        for (BlockPos at : found) {
            BlockEntity blockEntity = level.getBlockEntity(at);
            Optional<CompoundTag> data = blockEntity == null ? Optional.empty() : Optional.of(blockEntity.saveWithoutMetadata(level.registryAccess()));
            blocks.add(new RaftBlock(at.subtract(helm), level.getBlockState(at), data));
        }
        RaftEntity raft = new RaftEntity(ModRegistry.RAFT.get(), level);
        raft.setBlocks(blocks, helmState.getValue(HelmBlock.FACING));
        if (raft.boxCount() > RaftEntity.MAX_PARTS) return Component.translatable("message.adrift.too_complex");
        raft.snapTo(helm.getX() + 0.5, helm.getY(), helm.getZ() + 0.5, 0, 0);

        // Top down, so nothing is left hanging from a block already gone.
        List<BlockPos> order = new ArrayList<>(found);
        order.sort(Comparator.comparingInt((BlockPos at) -> at.getY()).reversed());
        for (BlockPos at : order) {
            BlockEntity blockEntity = level.getBlockEntity(at);
            if (blockEntity instanceof Clearable contents) contents.clearContent();
            level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), LIFT_FLAGS);
        }
        level.addFreshEntity(raft);
        return null;
    }

    /**
     * Drops anchor: the raft's blocks go back into the world where it is, turned to the nearest quarter, and everything
     * on board moves with them. Returns why it couldn't (something in the way), or null once it's anchored.
     */
    public static @Nullable Component dropAnchor(ServerLevel level, RaftEntity raft) {
        int quarters = Math.floorMod(Math.round(raft.getYRot() / 90.0F), 4);
        Rotation rotation = QUARTERS[quarters];
        BlockPos helm = BlockPos.containing(raft.getX(), raft.getY() + 0.5, raft.getZ());
        List<BlockPos> targets = new ArrayList<>(raft.blocks().size());
        for (RaftBlock block : raft.blocks()) {
            BlockPos target = helm.offset(block.local().rotate(rotation));
            BlockState there = level.getBlockState(target);
            if (!there.isAir() && !there.canBeReplaced()) return Component.translatable("message.adrift.no_room");
            targets.add(target);
        }

        Vec3 oldPivot = raft.position();
        float oldYaw = raft.getYRot();
        Vec3 newPivot = new Vec3(helm.getX() + 0.5, helm.getY(), helm.getZ() + 0.5);
        float newYaw = quarters * 90.0F;
        List<Entity> aboard = level.getEntities(raft, raft.cullingBox().inflate(1),
                e -> !(e instanceof RaftPart) && !e.isPassenger() && raft.isAboard(e.position(), oldPivot, oldYaw));
        raft.ejectPassengers();

        // Bottom up, so what hangs from a block goes in after it.
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < targets.size(); i++) order.add(i);
        order.sort(Comparator.comparingInt(i -> targets.get(i).getY()));
        for (int i : order) {
            RaftBlock block = raft.blocks().get(i);
            BlockPos target = targets.get(i);
            level.setBlock(target, block.state().rotate(level, target, rotation), Block.UPDATE_ALL);
            if (block.data().isPresent()) {
                BlockEntity blockEntity = level.getBlockEntity(target);
                if (blockEntity != null) {
                    blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), block.data().get()));
                    blockEntity.setChanged();
                }
            }
        }

        for (Entity entity : aboard) {
            Vec3 to = RaftEntity.carry(entity.position(), oldPivot, oldYaw, newPivot, newYaw);
            float yaw = entity.getYRot() + newYaw - oldYaw;
            if (entity instanceof ServerPlayer player) {
                player.teleportTo(level, to.x, to.y + 0.01, to.z, Set.of(), yaw, player.getXRot(), false);
            } else {
                entity.snapTo(to.x, to.y, to.z, yaw, entity.getXRot());
            }
        }
        raft.discard();
        return null;
    }
}
