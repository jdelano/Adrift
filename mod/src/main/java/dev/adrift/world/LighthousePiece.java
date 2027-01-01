package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.BrazierBlock;
import dev.adrift.story.KeeperLeverBlock;
import dev.adrift.story.Lights;
import dev.adrift.story.SignalBellBlock;
import dev.adrift.story.SteppingStoneBlock;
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
        super(ModRegistry.LIGHTHOUSE_PIECE.get(), 0, box(n, x, z, water));
        this.n = n;
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    /** Its box: the tower, the hut and the island's middle; for the Fifth, out to its sunken strongbox and down to the bottom. */
    private static BoundingBox box(int n, int x, int z, int water) {
        boolean key = Lighthouses.kind(n) == Lighthouses.Kind.KEY;
        int reach = key ? StoryIsland.reach() : (int) (Lighthouses.A * 0.75);
        return new BoundingBox(x - reach, key ? water - 64 : water - 2, z - reach, x + reach, Lighthouses.towerFloor(water) + 22, z + reach);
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

    /**
     * The island's surface in a column (the island piece is built first): the first solid block down from up high. Only
     * a column in the chunk being built is read (nothing's put in any other, and one further off than its neighbours
     * can't be read while it's built: the Fifth's key lies far out off the shore).
     */
    private int surface(WorldGenLevel level, BoundingBox chunk, int dx, int dz) {
        if (x + dx < chunk.minX() || x + dx > chunk.maxX() || z + dz < chunk.minZ() || z + dz > chunk.maxZ()) return water - 1;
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
                for (int y = surface(level, chunk, dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, brick);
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
                for (int y = surface(level, chunk, dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.DIRT.defaultBlockState());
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
        if (puzzle.kind() == Lighthouses.Kind.STONES) pond(level, chunk, floor);
        for (int i = 0; i < puzzle.pieces().size(); i++) {
            Lighthouses.Piece piece = puzzle.pieces().get(i);
            // Bells hang where this island has their posts (a Second begun before she had her own island builds hers here:
            // a bell rung says its own metal, wherever it hangs).
            if (puzzle.kind() == Lighthouses.Kind.BELLS) piece = new Lighthouses.Piece(Lighthouses.BELL_POSTS[i][0], Lighthouses.BELL_POSTS[i][1], piece.value());
            // Likewise the signal lamp (a Fourth begun before builds hers above the western shore).
            if (puzzle.kind() == Lighthouses.Kind.SIGNAL) piece = new Lighthouses.Piece(Lighthouses.SIGNAL_X, Lighthouses.SIGNAL_Z, piece.value());
            int top = surface(level, chunk, piece.dx(), piece.dz());
            switch (puzzle.kind()) {
                case BRAZIERS -> put(level, chunk, piece.dx(), top + 1, piece.dz(), ModRegistry.BRAZIER.get().defaultBlockState().setValue(BrazierBlock.LIT, false));
                case BELLS -> {
                    put(level, chunk, piece.dx(), top + 1, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState());
                    put(level, chunk, piece.dx(), top + 2, piece.dz(), ModRegistry.SIGNAL_BELL.get().defaultBlockState().setValue(SignalBellBlock.METAL, piece.value()));
                }
                case LEVERS -> put(level, chunk, piece.dx(), top + 1, piece.dz(), ModRegistry.KEEPER_LEVER.get().defaultBlockState().setValue(KeeperLeverBlock.UP, false));
                case SIGNAL -> {
                    put(level, chunk, piece.dx(), top + 1, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState());
                    put(level, chunk, piece.dx(), top + 2, piece.dz(), ModRegistry.SIGNAL_LAMP.get().defaultBlockState());
                }
                case KEY -> strongbox(level, chunk, piece.dx(), piece.dz());
                case CODE -> figure(level, chunk, piece, puzzle, floor);
                case VANES -> {
                    put(level, chunk, piece.dx(), top + 1, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState());
                    // Set wrong: on the far side from its light.
                    int bearing = puzzle.answer().get(puzzle.pieces().indexOf(piece));
                    put(level, chunk, piece.dx(), top + 2, piece.dz(), ModRegistry.SIGHTING_VANE.get().defaultBlockState()
                            .setValue(dev.adrift.story.SightingVaneBlock.POINT, (Math.round(bearing / 45.0F) + 4) % 8));
                }
                case TITHE -> {
                    // A frame on the hut's wall, empty: the first two on the north wall, facing in, the last on the south.
                    BlockPos at = new BlockPos(x + piece.dx(), floor + 1, z + piece.dz());
                    if (chunk.isInside(at)) {
                        var frame = new net.minecraft.world.entity.decoration.ItemFrame(level.getLevel(), at, piece.value() < 2 ? Direction.SOUTH : Direction.NORTH);
                        level.addFreshEntity(frame);
                    }
                }
                case STONES -> {
                    // The far bank's stone, the way's end.
                    if (piece.value() == puzzle.pieces().size() - 1) {
                        put(level, chunk, piece.dx(), floor - 1, piece.dz(), ModRegistry.STEPPING_STONE.get().defaultBlockState().setValue(SteppingStoneBlock.END, true));
                    }
                }
            }
        }
    }

    /** The Fifth's key: the keeper's toolbox on the bottom off the shore, with the vault's key, and a red buoy over it. */
    private void strongbox(WorldGenLevel level, BoundingBox chunk, int dx, int dz) {
        strongbox(level, chunk, x, z, water, Lighthouses.islandSeed(seed, n), dx, dz);
    }

    /**
     * The Fifth's strongbox, on the bottom at an offset from a light (at x, z, the water's top at water), under its red buoy
     * and lantern, holding her vault's key; shared with her own island's piece (world/FifthLightPiece).
     */
    public static void strongbox(WorldGenLevel level, BoundingBox chunk, int x, int z, int water, long island, int dx, int dz) {
        // A sea stack stands as far out as the strongbox (StoryIslandPiece#stack): one on its spot would carry the box on its
        // top, where the buoy's lantern would take its place, and the key would be lost. The wave knocked any stack there
        // down to the seabed (the island's built first in every chunk).
        for (int sx = -3; sx <= 3; sx++) {
            for (int sz = -3; sz <= 3; sz++) {
                BlockPos at = new BlockPos(x + dx + sx, water, z + dz + sz);
                if (!chunk.isInside(at)) continue;
                int ground = StoryIsland.height(island, water, dx + sx, dz + sz);
                if (ground == Integer.MIN_VALUE) continue;
                for (int y = water + 12; y > ground; y--) {
                    BlockState state = level.getBlockState(at.atY(y));
                    if (state.is(Blocks.STONE) || state.is(Blocks.ANDESITE)) level.setBlock(at.atY(y), y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        BlockPos column = new BlockPos(x + dx, water, z + dz);
        if (!chunk.isInside(column)) return;
        int y = water;
        while (y > water - 60) {
            BlockState state = level.getBlockState(column.atY(y));
            if (!state.isAir() && state.getFluidState().isEmpty()) break;
            y--;
        }
        BlockPos box = column.atY(y + 1);
        level.setBlock(box, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.WATERLOGGED, true), 2);
        fill(level, box, List.of(new ItemStack(ModRegistry.VAULT_KEY.get()), new ItemStack(Items.IRON_NUGGET, 6), new ItemStack(Items.STRING, 3),
                new ItemStack(Items.SHEARS)));
        level.setBlock(column, Blocks.RED_WOOL.defaultBlockState(), 2);
        level.setBlock(column.above(), Blocks.LANTERN.defaultBlockState(), 2);
    }

    /** The Sixth's: a figure scratched on a sign (by the spring, in the grotto, in the old cottage), or the lock over the vault. */
    private void figure(WorldGenLevel level, BoundingBox chunk, Lighthouses.Piece piece, Lighthouses.Puzzle puzzle, int floor) {
        if (piece.value() == 3) {
            put(level, chunk, piece.dx(), floor + Lighthouses.LOCK.getY(), piece.dz(), ModRegistry.COMBINATION_LOCK.get().defaultBlockState());
            return;
        }
        long island = Lighthouses.islandSeed(seed, n);
        var layout = dev.adrift.world.StoryIslandPiece.layout(island);
        // The ground the island piece built there: the spring's rim and the cottage's floor at their middles' height, the
        // grotto's chamber at its mouth's.
        int[] from = piece.value() == 0 ? layout.springAt() : piece.value() == 1 ? layout.grottoMouth() : layout.cottageAt();
        int ground = StoryIsland.height(island, water, from[0], from[1]);
        BlockPos at = new BlockPos(x + piece.dx(), ground + 1, z + piece.dz());
        if (!chunk.isInside(at)) return;
        figureSign(level, at, piece.value(), puzzle.answer().get(piece.value()));
    }

    /**
     * One of the Sixth's figures, scratched on a sign (its rotation by which it is), signed with her initials; shared with her
     * own island's piece (world/SixthLightPiece).
     */
    public static void figureSign(WorldGenLevel level, BlockPos at, int which, int figure) {
        level.setBlock(at, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, 8 + which * 2), 2);
        if (level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign) {
            // Its text loaded as saved data, as world generation loads a structure's block entities (setText would send a
            // block update through the sign's level, which a chunk still generating doesn't have).
            var text = new net.minecraft.world.level.block.entity.SignText()
                    .setMessage(1, net.minecraft.network.chat.Component.literal(String.valueOf(figure)))
                    .setMessage(3, net.minecraft.network.chat.Component.literal("- N.P."));
            var ops = net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, level.registryAccess());
            CompoundTag tag = new CompoundTag();
            net.minecraft.world.level.block.entity.SignText.DIRECT_CODEC.encodeStart(ops, text).ifSuccess(front -> tag.put("front_text", front));
            tag.putBoolean("is_waxed", true);
            sign.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag));
            // Built in a live level (the in-game test's), its players' games told.
            if (level instanceof net.minecraft.server.level.ServerLevel live) live.sendBlockUpdated(at, sign.getBlockState(), sign.getBlockState(), 2);
        }
    }

    /** The Ninth's pond in the yard: a stone rim, two blocks of water, and a stepping stone in every cell of it. */
    private void pond(WorldGenLevel level, BoundingBox chunk, int floor) {
        for (int dx = Lighthouses.POND_X0 - 1; dx <= Lighthouses.POND_X1 + 1; dx++) {
            for (int dz = Lighthouses.POND_Z0 - 1; dz <= Lighthouses.POND_Z1 + 1; dz++) {
                boolean rim = dx < Lighthouses.POND_X0 || dx > Lighthouses.POND_X1 || dz < Lighthouses.POND_Z0 || dz > Lighthouses.POND_Z1;
                for (int y = floor; y <= floor + 2; y++) put(level, chunk, dx, y, dz, Blocks.AIR.defaultBlockState());
                if (rim) {
                    put(level, chunk, dx, floor - 1, dz, Blocks.STONE_BRICKS.defaultBlockState());
                    continue;
                }
                put(level, chunk, dx, floor - 1, dz, ModRegistry.STEPPING_STONE.get().defaultBlockState().setValue(SteppingStoneBlock.WATERLOGGED, true));
                put(level, chunk, dx, floor - 2, dz, Blocks.WATER.defaultBlockState());
                put(level, chunk, dx, floor - 3, dz, Blocks.WATER.defaultBlockState());
                put(level, chunk, dx, floor - 4, dz, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
