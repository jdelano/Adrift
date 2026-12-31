package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.LighthouseLampBlock;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
import dev.adrift.story.SignalBellBlock;
import dev.adrift.story.StationBeaconBlock;
import dev.adrift.story.StationGeneratorBlock;
import dev.adrift.survival.RainCatcherBlock;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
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
 * The Second Light, Ida Vell's station, on her own island ({@link SecondLight}: John's calls, no two lighthouse islands
 * alike and a chain of things to do on each, from its keeper's logbook: "My lamp is failing: the generator's salted up and
 * the spare cells flooded"). On the knoll, her tower banded black and white under a copper roof, its lamp wired to the
 * generator ({@link LighthouseLampBlock#WIRED}), and her white clapboard house beside it, with a bell by its door, her note on
 * the lectern, her chest (the logbook), the station's beacon and her vault. Her steps run down the knoll's south side to the
 * old quay, awash now, a stretch of it fallen in, a bell at its end; beside it the engine house, flooded knee-deep, with
 * her generator salted up ({@link StationGeneratorBlock}), a rain catcher full on its roof, and under its floor the flooded
 * store with the spent spare cells. On the west side the keepers' old row of cottages, drowned, their street lamps standing
 * in the water and a bell at the street's end; about the low ground, the orchard's dead trees and old fence lines.
 *
 * <p>The chain: her note says the generator's salted and the cells flooded; the rain catcher's water flushes the salt out;
 * a spent cell from the store, filled again with seawater and an iron nugget, goes in; the starter pulled, the generator
 * runs and the lamp has its current; the lens lights it; her bells, rung in her evening tune, open the vault.
 */
public class SecondLightPiece extends StructurePiece {
    private static final int REACH = 80;
    private final int x, z, water;
    private final long seed;

    public SecondLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.SECOND_LIGHT_PIECE.get(), 0, new BoundingBox(x - REACH, water - 12, z - REACH, x + REACH, Lighthouses.towerFloor(water) + 22, z + REACH));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public SecondLightPiece(CompoundTag tag) {
        super(ModRegistry.SECOND_LIGHT_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.seed = tag.getLongOr("Seed", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putLong("Seed", seed);
    }

    private long island() {
        return Lighthouses.islandSeed(seed, 1);
    }

    private int ground(int dx, int dz) {
        return SecondLight.height(island(), water, dx, dz);
    }

    /** Where the flooded store's locker is, an offset from the tower and a height above the water. */
    public static BlockPos locker() {
        return new BlockPos(SecondLight.ENGINE_X0 + 1, -3, SecondLight.ENGINE_Z0 + 1);
    }

    private boolean put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (!chunk.isInside(pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }

    /** Water where the block stands at or under the water's top, air above it. */
    private BlockState flood(int y) {
        return y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        orchard(level, chunk);
        fences(level, chunk);
        row(level, chunk);
        tower(level, chunk);
        house(level, chunk);
        steps(level, chunk);
        quay(level, chunk);
        engineHouse(level, chunk);
        bells(level, chunk);
    }

    // ---------------------------------------------------------------- the tower

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    // Banded black and white, three courses to a band, on a deepslate foot.
                    BlockState shaft = up < 2 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                            : (up - 2) / 3 % 2 == 0 ? Blocks.CALCITE.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                    boolean door = dx == 0 && dz == 2 && up < 2;
                    if (!door) put(level, chunk, dx, y, dz, wall ? shaft : Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, 0, base, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, 0, base + 1, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = base; y <= base + 16; y++) put(level, chunk, 0, y, -1, ladder);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                if (ring == 3) put(level, chunk, dx, base + 17, dz, railing(dx, dz));
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.WEATHERED_CUT_COPPER_SLAB.defaultBlockState());
            }
        }
        // Her lamp, wired to the generator down on the quay.
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState().setValue(LighthouseLampBlock.WIRED, true));
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static BlockState railing(int dx, int dz) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (Math.abs(dx) == 3) bars = bars.setValue(CrossCollisionBlock.NORTH, dz > -3).setValue(CrossCollisionBlock.SOUTH, dz < 3);
        if (Math.abs(dz) == 3) bars = bars.setValue(CrossCollisionBlock.WEST, dx > -3).setValue(CrossCollisionBlock.EAST, dx < 3);
        return bars;
    }

    // ---------------------------------------------------------------- Ida's house

    /**
     * Ida's house, east of the tower: white clapboard on dark corner posts and a stone foot, a slate roof running north and
     * south, a porch on its south side with her bell beside it; inside, her bed, a workbench, her note on the lectern, a
     * shelf, a lantern, and against the back wall her chest, the station's beacon and her vault.
     */
    private void house(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = -4, z1 = 4;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1 + 2; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                if (dz > z1) {
                    // The porch: a deck, two posts, a slate roof.
                    put(level, chunk, dx, floor - 1, dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    boolean post = dz == z1 + 2 && (dx == x0 || dx == x1);
                    for (int y = floor; y < floor + 3; y++) put(level, chunk, dx, y, dz, post ? Blocks.SPRUCE_FENCE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                    put(level, chunk, dx, floor + 3, dz, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
                    continue;
                }
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    put(level, chunk, dx, y, dz, corner ? Blocks.DARK_OAK_LOG.defaultBlockState() : wall ? Blocks.BIRCH_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, wall ? Blocks.BIRCH_PLANKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // The roof: slate, its ridge over the middle, the gable ends white.
        for (int dz = z0 - 1; dz <= z1; dz++) {
            for (int step = 0; step < 3; step++) {
                put(level, chunk, x0 - 1 + step, floor + 3 + step, dz, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                put(level, chunk, x1 + 1 - step, floor + 3 + step, dz, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
            put(level, chunk, (x0 + x1) / 2, floor + 6, dz, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
        }
        for (int dz : new int[] {z0, z1}) {
            for (int dx = x0 + 1; dx < x1; dx++) put(level, chunk, dx, floor + 4, dz, Blocks.BIRCH_PLANKS.defaultBlockState());
            put(level, chunk, (x0 + x1) / 2, floor + 5, dz, Blocks.BIRCH_PLANKS.defaultBlockState());
        }
        for (int y = ground(7, z0 - 1) + 1; y <= floor + 6; y++) put(level, chunk, 7, y, z0 - 1, Blocks.BRICKS.defaultBlockState());
        // The door on the porch, and the windows.
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, 6, floor, z1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, 6, floor + 1, z1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState alongZ = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true);
        BlockState alongX = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        put(level, chunk, x0, floor + 1, -2, alongZ);
        put(level, chunk, x0, floor + 1, 2, alongZ);
        put(level, chunk, x1, floor + 1, -3, alongZ);
        put(level, chunk, x1, floor + 1, 3, alongZ);
        put(level, chunk, 6, floor + 1, z0, alongX);
        // Inside: her bed, a workbench, the lectern with her note, a shelf, a rug, a lantern.
        put(level, chunk, 5, floor, -2, Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, 5, floor, -3, Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        put(level, chunk, 5, floor, 0, Blocks.CRAFTING_TABLE.defaultBlockState());
        if (put(level, chunk, 5, floor, 2, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.EAST).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + 5, floor, z + 2)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("second_note"));
        }
        put(level, chunk, 7, floor, 3, Blocks.BOOKSHELF.defaultBlockState());
        put(level, chunk, 6, floor, -1, Blocks.LIGHT_BLUE_CARPET.defaultBlockState());
        put(level, chunk, 6, floor, 1, Blocks.LIGHT_BLUE_CARPET.defaultBlockState());
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 1));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 1));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 1));
        }
    }

    // ---------------------------------------------------------------- the steps, the line and the quay

    /**
     * Ida's steps, down the knoll's south side from the summit to the quay: three wide, a step down every block, cut into
     * the rock where it's high and built up with a parapet where it isn't; and the line's poles beside them, down to the
     * engine house.
     */
    private void steps(WorldGenLevel level, BoundingBox chunk) {
        for (int dz = SecondLight.STEPS_TOP; dz <= SecondLight.QUAY_ROOT; dz++) {
            int top = water + StoryIsland.SUMMIT - (dz - SecondLight.STEPS_TOP);
            for (int dx = -2; dx <= 2; dx++) {
                int ground = ground(dx, dz);
                boolean side = Math.abs(dx) == 2;
                if (side) {
                    if (ground < top) {
                        for (int y = ground + 1; y <= top; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                        put(level, chunk, dx, top + 1, dz, Blocks.STONE_BRICK_WALL.defaultBlockState());
                    }
                    continue;
                }
                for (int y = ground + 1; y < top; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                put(level, chunk, dx, top, dz, dz == SecondLight.STEPS_TOP ? Blocks.STONE_BRICKS.defaultBlockState()
                        : Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)
                                .setValue(StairBlock.WATERLOGGED, top <= water));
                for (int y = top + 1; y <= top + 4; y++) put(level, chunk, dx, y, dz, flood(y));
            }
        }
        // The line's poles, every six blocks, east of the steps.
        for (int dz = SecondLight.STEPS_TOP + 2; dz <= SecondLight.ENGINE_Z0; dz += 6) {
            int foot = Math.max(ground(3, dz), water);
            for (int y = ground(3, dz) + 1; y <= foot + 5; y++) put(level, chunk, 3, y, dz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            put(level, chunk, 3, foot + 6, dz, Blocks.LIGHTNING_ROD.defaultBlockState());
        }
    }

    /** The old quay, south from the steps over the drowned ground, awash: a stretch fallen in, bollards on its west edge. */
    private void quay(WorldGenLevel level, BoundingBox chunk) {
        int end = SecondLight.quayEnd(island());
        int fallen = (SecondLight.QUAY_ROOT + end) / 2 + 2;
        RandomSource stones = RandomSource.create(seed * 29 + 1);
        for (int dz = SecondLight.QUAY_ROOT + 1; dz <= end; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                float roll = stones.nextFloat();
                int top = dz >= fallen && dz < fallen + 2 ? water - 1 : water;
                for (int y = Math.min(ground(dx, dz), top) - 1; y < top; y++) put(level, chunk, dx, y, dz, Blocks.STONE.defaultBlockState());
                put(level, chunk, dx, top, dz, (roll < 0.55F ? Blocks.STONE_BRICKS : roll < 0.8F ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState());
                for (int y = top + 1; y <= water + 3; y++) put(level, chunk, dx, y, dz, flood(y));
            }
            if ((dz - SecondLight.QUAY_ROOT) % 6 == 3 && !(dz >= fallen - 1 && dz < fallen + 3)) {
                put(level, chunk, -1, water + 1, dz, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
    }

    /**
     * The engine house, beside the quay: brick walls, a flat roof with a rain catcher full on it and a ladder up its east
     * wall, its doorway on the quay, flooded knee-deep; her generator salted up, a lantern, a workbench and a barrel of
     * odds and ends; and under its floor, through a hatch, the store, flooded to the ceiling, with the old locker.
     */
    private void engineHouse(WorldGenLevel level, BoundingBox chunk) {
        int x0 = SecondLight.ENGINE_X0, x1 = SecondLight.ENGINE_X1, z0 = SecondLight.ENGINE_Z0, z1 = SecondLight.ENGINE_Z1;
        int floor = water - 1, roof = water + 4;
        int doorZ = (z0 + z1) / 2;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = Math.min(ground(dx, dz) + 1, floor - 4); y < floor; y++) put(level, chunk, dx, y, dz, Blocks.STONE.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                for (int y = floor; y <= roof; y++) {
                    BlockState block;
                    if (wall) {
                        boolean doorway = dx == x0 && dz == doorZ && (y == water || y == water + 1);
                        boolean window = y == water + 2 && ((dz == z0 || dz == z1) && dx == (x0 + x1) / 2 || dx == x1 && dz == doorZ - 1
                                || dx == x0 && Math.abs(dz - doorZ) == 2);
                        block = doorway ? flood(y) : window ? (dz == z0 || dz == z1
                                ? Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true)
                                : Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true))
                                : y == roof || y == floor ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.BRICKS.defaultBlockState();
                    } else {
                        block = y == floor ? Blocks.STONE_BRICKS.defaultBlockState() : y == roof ? Blocks.SMOOTH_STONE.defaultBlockState() : flood(y);
                    }
                    put(level, chunk, dx, y, dz, block);
                }
                if (wall && !(dx == x1 && dz == doorZ)) put(level, chunk, dx, roof + 1, dz, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        // The store under the floor, flooded, its hatch by the door.
        for (int dx = x0; dx <= x0 + 4; dx++) {
            for (int dz = z0; dz <= z0 + 4; dz++) {
                boolean wall = dx == x0 || dx == x0 + 4 || dz == z0 || dz == z0 + 4;
                for (int y = floor - 3; y < floor; y++) {
                    put(level, chunk, dx, y, dz, wall || y == floor - 3 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
                }
            }
        }
        put(level, chunk, x0 + 2, floor, z0 + 2, Blocks.WATER.defaultBlockState());
        BlockPos locker = locker();
        if (put(level, chunk, locker.getX(), water + locker.getY(), locker.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST).setValue(ChestBlock.WATERLOGGED, true))) {
            ItemStack spent = new ItemStack(ModRegistry.BRINE_CELL.get());
            spent.setDamageValue(spent.getMaxDamage());
            fill(level, new BlockPos(x + locker.getX(), water + locker.getY(), z + locker.getZ()), List.of(spent, spent.copy(),
                    new ItemStack(Items.IRON_NUGGET, 3), new ItemStack(Items.COPPER_INGOT)));
        }
        // Her generator, salted up, facing the door; a lantern; a workbench; a barrel of odds and ends.
        int[] gen = SecondLight.generator();
        put(level, chunk, gen[0], water, gen[1], ModRegistry.STATION_GENERATOR.get().defaultBlockState().setValue(StationGeneratorBlock.FACING, Direction.WEST));
        put(level, chunk, x0 + 2, roof - 1, doorZ, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, x1 - 1, water, z0 + 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        if (put(level, chunk, x1 - 1, water, z1 - 1, Blocks.BARREL.defaultBlockState())) {
            fill(level, new BlockPos(x + x1 - 1, water, z + z1 - 1), List.of(new ItemStack(ModRegistry.CUP.get(), 2), new ItemStack(Items.COAL, 4),
                    new ItemStack(Items.STRING, 3)));
        }
        // The generator's exhaust stack, up through the roof at the back.
        for (int y = roof; y <= roof + 5; y++) put(level, chunk, gen[0], y, z1, y == roof + 5 ? Blocks.STONE_BRICK_WALL.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
        // The rain catcher on the roof, full, and the ladder up to it.
        put(level, chunk, (x0 + x1) / 2 + 1, roof + 1, doorZ, ModRegistry.RAIN_CATCHER.get().defaultBlockState().setValue(RainCatcherBlock.LEVEL, 3));
        for (int y = ground(x1 + 1, doorZ) + 1; y <= roof + 1; y++) {
            put(level, chunk, x1 + 1, y, doorZ, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST).setValue(LadderBlock.WATERLOGGED, y <= water));
        }
    }

    // ---------------------------------------------------------------- the drowned row and the low ground

    /** The keepers' old row: four cottages drowned to their sills, two with their roofs fallen in; their street lamps. */
    private void row(WorldGenLevel level, BoundingBox chunk) {
        RandomSource wreck = RandomSource.create(seed * 31 + 3);
        for (int i = 0; i < SecondLight.ROW_Z.length; i++) {
            int cz = SecondLight.ROW_Z[i], cx = SecondLight.ROW_X;
            int x0 = cx - 2, x1 = cx + 2, z0 = cz - 2, z1 = cz + 2;
            int floor = water - 1;
            boolean fallen = i % 2 == 1;
            for (int dx = x0; dx <= x1; dx++) {
                for (int dz = z0; dz <= z1; dz++) {
                    for (int y = ground(dx, dz) + 1; y < floor; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                    boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                    boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                    put(level, chunk, dx, floor, dz, wall ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                    for (int y = water; y <= water + 2; y++) {
                        BlockState block;
                        if (corner) block = Blocks.OAK_LOG.defaultBlockState();
                        else if (wall) {
                            boolean door = dx == x1 && dz == cz && y <= water + 1;
                            boolean window = y == water + 1 && (dz == z0 || dz == z1) && dx == cx;
                            block = door || window ? flood(y) : y == water ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
                        } else block = flood(y);
                        put(level, chunk, dx, y, dz, block);
                    }
                }
            }
            for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
                for (int step = 0; step < 3; step++) {
                    boolean gone = fallen && wreck.nextFloat() < 0.5F;
                    if (!gone) put(level, chunk, x0 - 1 + step, water + 3 + step, dz, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                    gone = fallen && wreck.nextFloat() < 0.5F;
                    if (!gone) put(level, chunk, x1 + 1 - step, water + 3 + step, dz, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
                }
                if (!(fallen && wreck.nextFloat() < 0.6F)) put(level, chunk, cx, water + 6, dz, Blocks.OAK_SLAB.defaultBlockState());
            }
            for (int dz : new int[] {z0, z1}) {
                for (int dx = x0 + 1; dx < x1; dx++) {
                    put(level, chunk, dx, water + 3, dz, Blocks.OAK_PLANKS.defaultBlockState());
                    if (!(fallen && wreck.nextFloat() < 0.5F)) put(level, chunk, dx, water + 4, dz, Blocks.OAK_PLANKS.defaultBlockState());
                }
                put(level, chunk, cx, water + 5, dz, Blocks.OAK_PLANKS.defaultBlockState());
            }
            // What the keepers left: a locker of stores in two of them.
            if (i % 2 == 0 && put(level, chunk, x0 + 1, water, z0 + 1,
                    Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST).setValue(ChestBlock.WATERLOGGED, true))) {
                fill(level, new BlockPos(x + x0 + 1, water, z + z0 + 1), i == 0
                        ? List.of(new ItemStack(Items.BREAD, 3), new ItemStack(Items.STRING, 4), new ItemStack(Items.TORCH, 5), new ItemStack(Items.IRON_NUGGET, 4))
                        : List.of(new ItemStack(Items.WHEAT_SEEDS, 5), new ItemStack(Items.LEATHER, 2), new ItemStack(Items.COAL, 4), new ItemStack(Items.COPPER_INGOT, 2)));
            }
        }
        // The street's lamps, standing in the water, one with its lantern gone.
        for (int lamp = 0; lamp < 4; lamp++) {
            int dz = -20 + lamp * 12, dx = SecondLight.ROW_X + 5;
            for (int y = ground(dx, dz) + 1; y <= water + 2; y++) {
                put(level, chunk, dx, y, dz, Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.WATERLOGGED, y <= water));
            }
            if (lamp != 2) put(level, chunk, dx, water + 3, dz, Blocks.LANTERN.defaultBlockState());
        }
    }

    /** True where the low ground's kept clear of trees and fences (the row, the quay, the engine house and the steps). */
    private static boolean kept(int dx, int dz) {
        return (Math.abs(dx - SecondLight.ROW_X) < 9 && Math.abs(dz) < 26) || (Math.abs(dx) < 14 && dz > 8)
                || dx * dx + dz * dz < (SecondLight.KNOLL + 2) * (SecondLight.KNOLL + 2);
    }

    /** The old orchard's dead trees, bare, standing out of the water and the salt-killed grass. */
    private void orchard(WorldGenLevel level, BoundingBox chunk) {
        RandomSource trees = RandomSource.create(seed * 23 + 9);
        for (int i = 0; i < 18; i++) {
            double angle = trees.nextDouble() * Math.PI * 2, out = SecondLight.KNOLL + 3 + trees.nextDouble() * 22;
            int dx = (int) Math.round(Math.cos(angle) * out), dz = (int) Math.round(Math.sin(angle) * out);
            int tall = 2 + trees.nextInt(3), branch = trees.nextInt(4);
            boolean bleached = trees.nextFloat() < 0.4F;
            if (kept(dx, dz) || SecondLight.distance(island(), dx, dz) > 0.93F) continue;
            int foot = ground(dx, dz), top = Math.max(foot, water) + tall;
            BlockState log = (bleached ? Blocks.STRIPPED_OAK_LOG : Blocks.OAK_LOG).defaultBlockState();
            for (int y = foot + 1; y <= top; y++) put(level, chunk, dx, y, dz, log);
            Direction side = Direction.from2DDataValue(branch);
            put(level, chunk, dx + side.getStepX(), top - 1, dz + side.getStepZ(), log.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            if (tall > 2) put(level, chunk, dx - side.getStepX(), top, dz - side.getStepZ(), log.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
        }
    }

    /** The old fields' fence lines, running out into the water, gapped where they've rotted. */
    private void fences(WorldGenLevel level, BoundingBox chunk) {
        RandomSource lines = RandomSource.create(seed * 37 + 5);
        for (int i = 0; i < 4; i++) {
            double angle = lines.nextDouble() * Math.PI * 2, out = SecondLight.KNOLL + 4 + lines.nextDouble() * 16;
            int sx = (int) Math.round(Math.cos(angle) * out), sz = (int) Math.round(Math.sin(angle) * out);
            boolean alongX = lines.nextBoolean();
            int length = 6 + lines.nextInt(5);
            boolean[] standing = new boolean[length];
            for (int k = 0; k < length; k++) standing[k] = lines.nextFloat() > 0.3F;
            for (int k = 0; k < length; k++) {
                int dx = sx + (alongX ? k : 0), dz = sz + (alongX ? 0 : k);
                if (!standing[k] || kept(dx, dz) || SecondLight.distance(island(), dx, dz) > 0.97F) continue;
                int foot = ground(dx, dz), top = Math.max(foot + 1, water + 1);
                boolean before = k > 0 && standing[k - 1], after = k < length - 1 && standing[k + 1];
                for (int y = foot + 1; y <= top; y++) {
                    BlockState fence = Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.WATERLOGGED, y <= water);
                    fence = alongX ? fence.setValue(CrossCollisionBlock.WEST, before).setValue(CrossCollisionBlock.EAST, after)
                            : fence.setValue(CrossCollisionBlock.NORTH, before).setValue(CrossCollisionBlock.SOUTH, after);
                    put(level, chunk, dx, y, dz, fence);
                }
            }
        }
    }

    /** Ida's three bells, each on its post: by her door, at the drowned row's street's end, at the quay's end. */
    private void bells(WorldGenLevel level, BoundingBox chunk) {
        List<Lighthouses.Piece> pieces = Lighthouses.puzzle(seed, 1).pieces();
        for (int i = 0; i < pieces.size(); i++) {
            Lighthouses.Piece piece = pieces.get(i);
            int foot = i == 2 ? water : ground(piece.dx(), piece.dz());
            int top = Math.max(foot + 1, water + 1);
            for (int y = foot + 1; y <= top; y++) {
                put(level, chunk, piece.dx(), y, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.WATERLOGGED, y <= water));
            }
            put(level, chunk, piece.dx(), top + 1, piece.dz(), ModRegistry.SIGNAL_BELL.get().defaultBlockState().setValue(SignalBellBlock.METAL, piece.value()));
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
