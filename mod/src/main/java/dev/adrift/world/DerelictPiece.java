package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Fleet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * One of the fleet's lost boats ({@link Fleet}): a hull nine blocks long, its ends tapered (so it's convex, and a raft
 * that meets it slides round it, as round an island), lying swamped at the waterline: its keel just under the surface,
 * its gunwale awash, water inside; its mast snapped short with the sail furled on it, a few posts of its rail still
 * standing, and in the water inside, her chest (her log and stores) and a barrel.
 */
public class DerelictPiece extends StructurePiece {
    private final int n, x, z, water, turn;

    public DerelictPiece(int n, int x, int z, int water, int turn) {
        super(ModRegistry.DERELICT_PIECE.get(), 0, new BoundingBox(x - 6, water - 2, z - 6, x + 6, water + 5, z + 6));
        this.n = n;
        this.x = x;
        this.z = z;
        this.water = water;
        this.turn = turn;
    }

    public DerelictPiece(CompoundTag tag) {
        super(ModRegistry.DERELICT_PIECE.get(), tag);
        this.n = tag.getIntOr("N", 0);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.turn = tag.getIntOr("Turn", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("N", n);
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putInt("Turn", turn);
    }

    /** Whether a place along the hull (a, -4 to 4) and across it (b) is in it. */
    private static boolean hull(int a, int b) {
        return Math.abs(a) <= 4 && Math.abs(b) <= (Math.abs(a) == 4 ? 0 : 1);
    }

    private static boolean edge(int a, int b) {
        return hull(a, b) && (!hull(a + 1, b) || !hull(a - 1, b) || !hull(a, b + 1) || !hull(a, b - 1));
    }

    /** A place on the hull, turned the boat's way, in the world. */
    private BlockPos at(int a, int y, int b) {
        return switch (turn) {
            case 1 -> new BlockPos(x - b, y, z + a);
            case 2 -> new BlockPos(x - a, y, z - b);
            case 3 -> new BlockPos(x + b, y, z - a);
            default -> new BlockPos(x + a, y, z + b);
        };
    }

    /** Where her chest is. */
    public BlockPos chest() {
        return at(-2, water, 0);
    }

    private void put(WorldGenLevel level, BoundingBox chunk, int a, int y, int b, BlockState state) {
        BlockPos pos = at(a, y, b);
        if (chunk.isInside(pos)) level.setBlock(pos, state, 2);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        RandomSource cell = RandomSource.create(x * 341873128712L + z * 132897987541L + n);
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
        for (int a = -4; a <= 4; a++) {
            for (int b = -1; b <= 1; b++) {
                if (!hull(a, b)) continue;
                put(level, chunk, a, water - 1, b, plank);
                if (edge(a, b)) {
                    put(level, chunk, a, water, b, plank);
                    // What's left of her rail: a post here and there.
                    if (cell.nextFloat() < 0.45F) put(level, chunk, a, water + 1, b, Blocks.SPRUCE_FENCE.defaultBlockState());
                } else {
                    cell.nextFloat();
                }
            }
        }
        // The mast, snapped, the sail furled on it.
        for (int y = water; y <= water + 2; y++) put(level, chunk, 0, y, 0, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        put(level, chunk, 0, water + 3, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(level, chunk, 1, water + 2, 0, Blocks.WHITE_WOOL.defaultBlockState());
        // Her chest, in the water inside, and a barrel at the stern.
        Direction facing = switch (turn) {
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            case 3 -> Direction.NORTH;
            default -> Direction.EAST;
        };
        BlockPos chestAt = chest();
        if (chunk.isInside(chestAt)) {
            level.setBlock(chestAt, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true).setValue(ChestBlock.FACING, facing), 2);
            if (level.getBlockEntity(chestAt) instanceof Container container) {
                List<ItemStack> items = Fleet.chest(level.getSeed(), n);
                for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2, items.get(i));
            }
        }
        BlockPos barrelAt = at(2, water, 0);
        if (chunk.isInside(barrelAt)) {
            level.setBlock(barrelAt, Blocks.BARREL.defaultBlockState(), 2);
            if (level.getBlockEntity(barrelAt) instanceof Container container) container.setItem(4, new ItemStack(Items.STRING, 2 + n));
        }
    }
}
