package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
import dev.adrift.story.StationBeaconBlock;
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
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The Sixth Light, Nell Penhallow's station, on her own island (John's calls: no two lighthouse islands alike and a chain of
 * things to do on each, from its keeper's logbook: the boats from the south going past to the Ninth, three lashed together,
 * and the coast that "didn't sink so much as fall"). The lighthouse island's hill as ever ({@link StoryIsland}, its path,
 * ruined cottages, grotto and spring, where her puzzle's figures are), and on it her own: her tower of brick under a sandstone
 * band and a copper roof; her cottage beside it, its window boxes, her note on the lectern, her chest (the logbook), the
 * station's beacon, her vault and its combination lock; her glasshouse on the yard and her shed, a spade in it; her garden
 * beds stepping down one slope, walled and watered, her crops still growing in them. The hill slipped in the shaking in two
 * places: over the grotto's mouth, filling its passage, and down onto the old cottage where the last figure is scratched,
 * burying it. And on the beach by the landing, the three boats that went past lashed together, wrecked.
 *
 * <p>The chain: her note says the hill slipped over the grotto and the cottage and where her spade is; the figures found (by
 * the spring, dug out of the grotto, dug out of the cottage); the lens lights the lamp; the figures set on the lock open the
 * vault.
 */
public class SixthLightPiece extends StructurePiece {
    private final int x, z, water;
    private final long seed;

    public SixthLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.SIXTH_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public SixthLightPiece(CompoundTag tag) {
        super(ModRegistry.SIXTH_LIGHT_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.seed = tag.getLongOr("Seed", 0);
    }

    private static BoundingBox box(int x, int z, int water) {
        int reach = StoryIsland.reach() + 12;
        return new BoundingBox(x - reach, water - 32, z - reach, x + reach, Lighthouses.towerFloor(water) + 22, z + reach);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putLong("Seed", seed);
    }

    private long island() {
        return Lighthouses.islandSeed(seed, 5);
    }

    private int ground(int dx, int dz) {
        return StoryIsland.height(island(), water, dx, dz);
    }

    /** Where her garden steps down: round from the landing, between the second old cottage and the path. */
    public static double gardenAngle(long island) {
        return StoryIslandPiece.layout(island).landing() + Math.PI * 1.8;
    }

    /** Where the three boats lie on the beach: by the landing, beside the path. */
    public static int[] boats(long island) {
        double angle = StoryIslandPiece.layout(island).landing();
        int[] at = StoryIslandPiece.toward(angle, Lighthouses.A * 0.7);
        for (double out = Lighthouses.A * 0.6; out < Lighthouses.A * 1.4; out += 0.5) {
            at = StoryIslandPiece.toward(angle, out);
            if (StoryIsland.distance(island, at[0], at[1]) >= 0.96F) break;
        }
        return new int[] {at[0] + (int) Math.round(-Math.sin(angle) * 6), at[1] + (int) Math.round(Math.cos(angle) * 6)};
    }

    private boolean put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (!chunk.isInside(pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        tower(level, chunk);
        cottage(level, chunk);
        glasshouse(level, chunk);
        garden(level, chunk);
        slips(level, chunk);
        figures(level, chunk);
        boatsWreck(level, chunk);
    }

    // ---------------------------------------------------------------- the tower and her cottage

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    BlockState shaft = up < 2 ? Blocks.STONE_BRICKS.defaultBlockState()
                            : up == 12 || up == 13 ? Blocks.CUT_SANDSTONE.defaultBlockState() : Blocks.BRICKS.defaultBlockState();
                    boolean door = dx == 0 && dz == 2 && up < 2;
                    if (!door) put(level, chunk, dx, y, dz, wall ? shaft : Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, 0, base, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, 0, base + 1, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = base; y <= base + 16; y++) put(level, chunk, 0, y, -1, ladder);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                if (ring == 3) put(level, chunk, dx, base + 17, dz, railing(dx, dz));
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB.defaultBlockState());
            }
        }
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static BlockState railing(int dx, int dz) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (Math.abs(dx) == 3) bars = bars.setValue(CrossCollisionBlock.NORTH, dz > -3).setValue(CrossCollisionBlock.SOUTH, dz < 3);
        if (Math.abs(dz) == 3) bars = bars.setValue(CrossCollisionBlock.WEST, dx > -3).setValue(CrossCollisionBlock.EAST, dx < 3);
        return bars;
    }

    /**
     * Nell's cottage, east of the tower: warm mud brick on dark oak posts, a red-brown roof, flowers in boxes under its
     * windows; inside, her bed, a table, her note on the lectern, a shelf, a lantern, and her chest, the station's beacon, her
     * vault and the combination lock over it.
     */
    private void cottage(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = -4, z1 = 3;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    put(level, chunk, dx, y, dz, corner ? Blocks.DARK_OAK_LOG.defaultBlockState() : wall ? Blocks.MUD_BRICKS.defaultBlockState()
                            : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, wall ? Blocks.MUD_BRICKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
            for (int step = 0; step < 3; step++) {
                put(level, chunk, x0 - 1 + step, floor + 3 + step, dz, Blocks.MANGROVE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                put(level, chunk, x1 + 1 - step, floor + 3 + step, dz, Blocks.MANGROVE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
            put(level, chunk, (x0 + x1) / 2, floor + 6, dz, Blocks.MANGROVE_SLAB.defaultBlockState());
        }
        for (int dz : new int[] {z0, z1}) {
            for (int dx = x0 + 1; dx < x1; dx++) put(level, chunk, dx, floor + 4, dz, Blocks.MUD_BRICKS.defaultBlockState());
            put(level, chunk, (x0 + x1) / 2, floor + 5, dz, Blocks.MUD_BRICKS.defaultBlockState());
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, x0, floor, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, x0, floor + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState alongZ = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true);
        BlockState alongX = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        // The windows, a flower box under each on the outside.
        int[][] windows = {{x0, -2, -1, 0}, {x0, 2, -1, 0}, {x1, -3, 1, 0}, {6, z0, 0, -1}, {6, z1, 0, 1}};
        Block[] flowers = {Blocks.POTTED_POPPY, Blocks.POTTED_CORNFLOWER, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_ALLIUM, Blocks.POTTED_BLUE_ORCHID};
        for (int i = 0; i < windows.length; i++) {
            int[] w = windows[i];
            put(level, chunk, w[0], floor + 1, w[1], w[2] != 0 ? alongZ : alongX);
            put(level, chunk, w[0] + w[2], floor, w[1] + w[3], flowers[i].defaultBlockState());
        }
        put(level, chunk, 5, floor, -2, Blocks.GREEN_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, 5, floor, -3, Blocks.GREEN_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        if (put(level, chunk, 5, floor, 2, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.EAST).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + 5, floor, z + 2)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("sixth_note"));
        }
        put(level, chunk, 6, floor, 2, Blocks.BOOKSHELF.defaultBlockState());
        put(level, chunk, 7, floor, 2, Blocks.COMPOSTER.defaultBlockState());
        put(level, chunk, 6, floor, -1, Blocks.GREEN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor, 1, Blocks.GREEN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 5));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 5));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 5));
        }
    }

    // ---------------------------------------------------------------- her garden

    /**
     * Her glasshouse on the yard, west of the tower: an oak frame glazed all over; inside, beds of flowers and herbs, a potting
     * bench, a composter; and her shed against it, her spade and her seeds in its chest.
     */
    private void glasshouse(WorldGenLevel level, BoundingBox chunk) {
        int floor = water + StoryIsland.SUMMIT + 1;
        int x0 = -10, x1 = -5, z0 = -3, z1 = 3;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean post = (dx == x0 || dx == x1) && (dz == z0 || dz == z1 || dz == 0);
                for (int y = floor; y < floor + 3; y++) {
                    boolean doorway = dx == x1 && dz == 0 && y < floor + 2;
                    put(level, chunk, dx, y, dz, doorway ? Blocks.AIR.defaultBlockState() : post ? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                            : wall ? Blocks.GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, wall ? Blocks.STRIPPED_OAK_LOG.defaultBlockState() : Blocks.GLASS.defaultBlockState());
                // Beds along its long sides, a walk down the middle, a pool to water them in one.
                boolean pool = dx == x0 + 3 && dz == 2;
                if (pool) put(level, chunk, dx, floor - 1, dz, Blocks.WATER.defaultBlockState());
                if (!wall && dz != 0 && !pool) {
                    put(level, chunk, dx, floor - 1, dz, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
                    Block[] plants = {Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS, Blocks.WHEAT};
                    put(level, chunk, dx, floor, dz, plants[Math.floorMod(dx * 3 + dz, plants.length)].defaultBlockState());
                }
            }
        }
        // Her shed, against the glasshouse's north end: a lean-to of spruce, its chest.
        for (int dx = x0; dx <= x0 + 3; dx++) {
            for (int dz = z0 - 3; dz <= z0 - 1; dz++) {
                boolean wall = dx == x0 || dx == x0 + 3 || dz == z0 - 3;
                for (int y = floor; y < floor + 3; y++) {
                    boolean doorway = dz == z0 - 1 && dx == x0 + 2 && y < floor + 2;
                    if (dz == z0 - 1 && !doorway && dx != x0 && dx != x0 + 3) put(level, chunk, dx, y, dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    else put(level, chunk, dx, y, dz, wall ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        if (put(level, chunk, x0 + 1, floor, z0 - 2, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST))) {
            fill(level, new BlockPos(x + x0 + 1, floor, z + z0 - 2), List.of(new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.WHEAT_SEEDS, 8),
                    new ItemStack(Items.BONE_MEAL, 6), new ItemStack(Items.CARROT, 3)));
        }
    }

    /** Her garden beds stepping down the slope, each walled with stone and watered from its middle, her crops growing on. */
    private void garden(WorldGenLevel level, BoundingBox chunk) {
        double angle = gardenAngle(island());
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
        for (int b = 0; b < 3; b++) {
            int[] at = StoryIslandPiece.toward(angle, 17 + b * 6);
            int top = ground(at[0], at[1]);
            if (top <= water + 1) continue;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int px = at[0] + dx, pz = at[1] + dz;
                    for (int y = ground(px, pz) + 1; y < top; y++) put(level, chunk, px, y, pz, Blocks.DIRT.defaultBlockState());
                    boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    BlockState bed = rim ? Blocks.STONE_BRICKS.defaultBlockState() : dx == 0 && dz == 0 ? Blocks.WATER.defaultBlockState()
                            : Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);
                    put(level, chunk, px, top, pz, bed);
                    for (int y = top + 1; y <= top + 3; y++) put(level, chunk, px, y, pz, Blocks.AIR.defaultBlockState());
                    if (!rim && !(dx == 0 && dz == 0)) {
                        CropBlock crop = (CropBlock) crops[(b + Math.abs(dx) + Math.abs(dz)) % crops.length];
                        put(level, chunk, px, top + 1, pz, crop.getStateForAge(Math.min(crop.getMaxAge(), 3 + Math.floorMod(px * 5 + pz, 5))));
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- the slips, the figures and the boats

    /** A block of the slipped hillside: earth mostly, some gravel and stones. */
    private static BlockState debris(int px, int y, int pz) {
        int roll = Math.floorMod(px * 734287 + y * 912931 + pz * 198491, 10);
        return roll < 5 ? Blocks.DIRT.defaultBlockState() : roll < 7 ? Blocks.COARSE_DIRT.defaultBlockState()
                : roll < 9 ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
    }

    /**
     * The two slips: one over the grotto's mouth, filling its passage and heaped outside it, the hillside above it torn to
     * earth; one down onto the old cottage with the last figure in it, heaped over it to its walls' tops.
     */
    private void slips(WorldGenLevel level, BoundingBox chunk) {
        var layout = StoryIslandPiece.layout(island());
        double angle = layout.grotto();
        double in = StoryIsland.SUMMIT_RADIUS + 10;
        int[] mouth = layout.grottoMouth();
        int floor = ground(mouth[0], mouth[1]);
        double sideX = -Math.sin(angle), sideZ = Math.cos(angle);
        for (double along = in - 5; along <= in + 9; along += 0.5) {
            int[] at = StoryIslandPiece.toward(angle, along);
            int high = along <= in + 1 ? floor + 3 : floor + 3 - (int) Math.round((along - in - 1) / 2.5);
            for (int w = -2; w <= 3; w++) {
                if (along <= in + 1 && (w < 0 || w > 1)) continue;
                int px = at[0] + (int) Math.round(sideX * w), pz = at[1] + (int) Math.round(sideZ * w);
                for (int y = Math.min(ground(px, pz), floor) + 1; y <= high; y++) {
                    BlockPos pos = new BlockPos(x + px, y, z + pz);
                    if (chunk.isInside(pos) && level.getBlockState(pos).canBeReplaced()) level.setBlock(pos, debris(px, y, pz), 2);
                }
            }
        }
        // The torn hillside above the mouth.
        for (double along = in - 9; along < in; along += 0.5) {
            int[] at = StoryIslandPiece.toward(angle, along);
            for (int w = -2; w <= 3; w++) {
                int px = at[0] + (int) Math.round(sideX * w), pz = at[1] + (int) Math.round(sideZ * w);
                BlockPos top = new BlockPos(x + px, ground(px, pz), z + pz);
                if (chunk.isInside(top) && level.getBlockState(top).is(Blocks.GRASS_BLOCK)) level.setBlock(top, debris(px, top.getY(), pz), 2);
            }
        }
        // The slip onto the old cottage.
        int[] cottage = layout.cottageAt();
        int g = ground(cottage[0], cottage[1]);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double out = Math.sqrt(dx * dx + dz * dz);
                int high = g + (int) Math.round(4 - out * 0.6);
                for (int y = g + 1; y <= high; y++) {
                    BlockPos pos = new BlockPos(x + cottage[0] + dx, y, z + cottage[1] + dz);
                    if (chunk.isInside(pos) && level.getBlockState(pos).canBeReplaced()) level.setBlock(pos, debris(cottage[0] + dx, y, cottage[1] + dz), 2);
                }
            }
        }
    }

    /** Her figures, scratched on signs (by the spring; in the grotto; in the old cottage, now buried), and the lock. */
    private void figures(WorldGenLevel level, BoundingBox chunk) {
        Lighthouses.Puzzle puzzle = Lighthouses.puzzle(seed, 5);
        var layout = StoryIslandPiece.layout(island());
        for (Lighthouses.Piece piece : puzzle.pieces()) {
            if (piece.value() == 3) {
                put(level, chunk, piece.dx(), Lighthouses.hutFloor(water) + Lighthouses.LOCK.getY(), piece.dz(), ModRegistry.COMBINATION_LOCK.get().defaultBlockState());
                continue;
            }
            int[] from = piece.value() == 0 ? layout.springAt() : piece.value() == 1 ? layout.grottoMouth() : layout.cottageAt();
            BlockPos at = new BlockPos(x + piece.dx(), ground(from[0], from[1]) + 1, z + piece.dz());
            if (chunk.isInside(at)) LighthousePiece.figureSign(level, at, piece.value(), puzzle.answer().get(piece.value()));
        }
    }

    /** The three boats that went past to the Ninth, lashed together, wrecked on the beach: their hulls, the lashings, a sea chest. */
    private void boatsWreck(WorldGenLevel level, BoundingBox chunk) {
        int[] at = boats(island());
        for (int b = -1; b <= 1; b++) {
            int bx = at[0] + b * 3, bz = at[1];
            for (int u = -3; u <= 3; u++) {
                for (int v = -1; v <= 1; v++) {
                    int px = bx + v, pz = bz + u;
                    int top = ground(px, pz);
                    boolean side = Math.abs(v) == 1 && Math.abs(u) <= 2, keel = v == 0;
                    if (!(side || keel) || top < water - 2) continue;
                    put(level, chunk, px, top + 1, pz, (b == 0 ? Blocks.OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState());
                    if (side && Math.floorMod(u * 3 + b, 4) != 0) put(level, chunk, px, top + 2, pz, Blocks.SPRUCE_SLAB.defaultBlockState());
                }
            }
            // Lashed to the next: a rope (a fence rail) across between them.
            if (b < 1) put(level, chunk, bx + 2, ground(bx + 2, bz) + 2, bz, Blocks.SPRUCE_FENCE.defaultBlockState()
                    .setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true));
        }
        BlockPos chest = new BlockPos(x + at[0], ground(at[0], at[1] + 1) + 2, z + at[1] + 1);
        if (chunk.isInside(chest)) {
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
            fill(level, chest, List.of(new ItemStack(Items.BREAD, 2), new ItemStack(Items.WHITE_WOOL, 3), new ItemStack(Items.STRING, 4),
                    new ItemStack(Items.DRIED_KELP, 6)));
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }

}
