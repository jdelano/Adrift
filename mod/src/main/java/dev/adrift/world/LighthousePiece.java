package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.BrazierBlock;
import dev.adrift.story.KeeperLeverBlock;
import dev.adrift.story.Lights;
import dev.adrift.story.SignalBellBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A lighthouse, built on its island (an {@link IslandPiece}, built first): a tower banded red and white with a ladder
 * up the inside, a gallery and a glassed lamp room at the top with the lamp, dark; the keeper's hut beside it, with the
 * chest (their logbook, supplies, and on the first island its lens) and the vault, locked; and the island's puzzle.
 * Laid out from the tower's middle as {@link Lighthouses} says, and built in whichever chunks it crosses.
 */
public class LighthousePiece extends StructurePiece {
    private final int n;
    private final int x;
    private final int z;
    private final int water;
    private final long seed;

    public LighthousePiece(int n, int x, int z, int water, long seed) {
        super(ModRegistry.LIGHTHOUSE_PIECE.get(), 0, new BoundingBox(x - (int) (Lighthouses.A * 0.75), water - 2, z - (int) (Lighthouses.A * 0.75),
                x + (int) (Lighthouses.A * 0.75), Lighthouses.towerFloor(water) + 22, z + (int) (Lighthouses.A * 0.75)));
        this.n = n;
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public LighthousePiece(CompoundTag tag) {
        super(ModRegistry.LIGHTHOUSE_PIECE.get(), tag);
        this.n = tag.getIntOr("N", 0);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.seed = tag.getLongOr("Seed", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("N", n);
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putLong("Seed", seed);
    }

    /** Puts a block at an offset from the tower's middle, if it's in the chunk being built. */
    private boolean put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (!chunk.isInside(pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }

    /** The island's surface in a column (the island piece is built first): the first solid block down from up high. */
    private int surface(WorldGenLevel level, int dx, int dz) {
        for (int y = Lighthouses.towerFloor(water) + 2; y > water - 3; y--) {
            BlockState state = level.getBlockState(new BlockPos(x + dx, y, z + dz));
            if (!state.isAir() && state.getFluidState().isEmpty()) return y;
        }
        return water - 1;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        int base = Lighthouses.towerFloor(water);
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();
        // The tower: an octagon five across, banded white and red every four blocks, a door on the south.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = surface(level, dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, brick);
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    boolean door = dx == 0 && dz == 2 && y < base + 2;
                    BlockState band = ((y - base) / 4) % 2 == 0 ? Blocks.WHITE_TERRACOTTA.defaultBlockState() : Blocks.RED_TERRACOTTA.defaultBlockState();
                    put(level, chunk, dx, y, dz, wall && !door ? band : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // A ladder up the north wall, through a hole in the gallery into the lamp room.
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = base; y <= base + 16; y++) put(level, chunk, 0, y, -1, ladder);
        // The gallery, a low rim round it, and the lamp room: glass round the lamp, the way in from the ladder open.
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, brick);
                if (ring == 3) put(level, chunk, dx, base + 17, dz, slab);
                if (ring == 1) {
                    boolean way = dx == 0 && dz == -1;
                    put(level, chunk, dx, base + 17, dz, way ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState());
                    put(level, chunk, dx, base + 18, dz, way ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState());
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, slab);
            }
        }
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
        // The keeper's hut, east of the tower, its door facing it.
        int floor = Lighthouses.hutFloor(water);
        for (int dx = Lighthouses.HUT_X0; dx <= Lighthouses.HUT_X1; dx++) {
            for (int dz = Lighthouses.HUT_Z0; dz <= Lighthouses.HUT_Z1; dz++) {
                for (int y = surface(level, dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.DIRT.defaultBlockState());
                put(level, chunk, dx, floor - 1, dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                boolean wall = dx == Lighthouses.HUT_X0 || dx == Lighthouses.HUT_X1 || dz == Lighthouses.HUT_Z0 || dz == Lighthouses.HUT_Z1;
                for (int y = floor; y < floor + 3; y++) {
                    boolean door = dx == Lighthouses.HUT_X0 && dz == 0 && y < floor + 2;
                    put(level, chunk, dx, y, dz, wall && !door ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        put(level, chunk, 5, floor, 1, Blocks.LANTERN.defaultBlockState());
        // The station's radio beacon, against the back wall between the chest and the vault, still sending.
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(dev.adrift.story.StationBeaconBlock.FACING, Direction.WEST)
                .setValue(dev.adrift.story.StationBeaconBlock.STATION, n));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, n));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, n));
        }
        // The puzzle's pieces, on the island.
        Lighthouses.Puzzle puzzle = Lighthouses.puzzle(seed, n);
        for (Lighthouses.Piece piece : puzzle.pieces()) {
            int top = surface(level, piece.dx(), piece.dz());
            switch (puzzle.kind()) {
                case BRAZIERS -> put(level, chunk, piece.dx(), top + 1, piece.dz(), ModRegistry.BRAZIER.get().defaultBlockState().setValue(BrazierBlock.LIT, false));
                case BELLS -> {
                    put(level, chunk, piece.dx(), top + 1, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState());
                    put(level, chunk, piece.dx(), top + 2, piece.dz(), ModRegistry.SIGNAL_BELL.get().defaultBlockState().setValue(SignalBellBlock.METAL, piece.value()));
                }
                case LEVERS -> put(level, chunk, piece.dx(), top + 1, piece.dz(), ModRegistry.KEEPER_LEVER.get().defaultBlockState().setValue(KeeperLeverBlock.UP, false));
            }
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
