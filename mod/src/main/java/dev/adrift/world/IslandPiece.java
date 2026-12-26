package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.util.RandomSource;

/**
 * One island, built block by block from a few numbers: its centre, the sea's top water block and floor there, the two
 * radii and turn of the ellipse it's shaped on, and how high it rises.
 *
 * <p>Every column's height depends only on how far out it is on that ellipse ({@code d}: 0 at the centre, 1 at the
 * shoreline), and never rises going outward: a dome of grass and dirt, a sand beach level with the water, a shallow
 * shelf one block under it, then a steep slope down to the seafloor. So every level of the island, above the water
 * and below it, is an ellipse: convex, with no bay or hook for a raft to stick in.
 *
 * <p>Trees, grass, flowers and sugar cane grow on it from the ocean biomes' own features
 * ({@code data/adrift/neoforge/biome_modifier/island_plants.json}, with placed features of their own), and ores from Minecraft's, after it's built.
 *
 * <p>Something to find on every island: a washed-up crate on the beach (a barrel, its loot
 * {@code data/adrift/loot_table/chests/island_crate.json}: iron, a chain for an anchor, seeds, tools), and a little food
 * on the grass (a melon or two, sweet berry bushes). Placed by angle and distance from the island's seed, so a find that
 * straddles chunks is the same whichever builds it.
 */
public class IslandPiece extends StructurePiece {
    /** What a washed-up crate holds. */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> CRATE =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, dev.adrift.Adrift.id("chests/island_crate"));
    /** The iron ore off the coast: how many veins of two, and how deep the water over them must be at least. */
    public static final int ORE_VEINS = 2, ORE_DEPTH = 5;
    /** How far out the shallow shelf reaches, and the slope to the seafloor, on the ellipse's scale. */
    public static final float SHELF = 1.15F;
    public static final float SKIRT = 1.6F;

    private final int x;
    private final int z;
    private final int water;
    private final int floor;
    private final float a;
    private final float b;
    private final float rotation;
    private final int peak;
    private final long seed;

    public IslandPiece(int x, int z, int water, int floor, float a, float b, float rotation, int peak, long seed) {
        super(ModRegistry.ISLAND_PIECE.get(), 0, box(x, z, water, floor, a, peak));
        this.x = x;
        this.z = z;
        this.water = water;
        this.floor = floor;
        this.a = a;
        this.b = b;
        this.rotation = rotation;
        this.peak = peak;
        this.seed = seed;
    }

    public IslandPiece(CompoundTag tag) {
        super(ModRegistry.ISLAND_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.floor = tag.getIntOr("Floor", 0);
        this.a = tag.getFloatOr("A", 8);
        this.b = tag.getFloatOr("B", 6);
        this.rotation = tag.getFloatOr("Rotation", 0);
        this.peak = tag.getIntOr("Peak", 4);
        this.seed = tag.getLongOr("Seed", 0);
    }

    private static BoundingBox box(int x, int z, int water, int floor, float a, int peak) {
        int reach = Mth.ceil(a * SKIRT) + 1;
        return new BoundingBox(x - reach, floor - 16, z - reach, x + reach, water + peak + 1, z + reach);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putInt("Floor", floor);
        tag.putFloat("A", a);
        tag.putFloat("B", b);
        tag.putFloat("Rotation", rotation);
        tag.putInt("Peak", peak);
        tag.putLong("Seed", seed);
    }

    public int x() {
        return x;
    }

    public int z() {
        return z;
    }

    public int water() {
        return water;
    }

    public int floor() {
        return floor;
    }

    /** The island's top block in a column, or below its floor off it (for a wreck: {@link WreckPiece}). */
    public int heightAt(int bx, int bz) {
        return height(distance(bx, bz));
    }

    /** How far out x, z is on the island's ellipse: 0 at its centre, 1 at the shoreline. */
    private float distance(int bx, int bz) {
        float dx = bx - x, dz = bz - z;
        float cos = Mth.cos(rotation), sin = Mth.sin(rotation);
        float u = (dx * cos + dz * sin) / a;
        float v = (-dx * sin + dz * cos) / b;
        return Mth.sqrt(u * u + v * v);
    }

    /** The height of the island's top block at distance d, or below the floor where there's no island. */
    private int height(float d) {
        if (d <= 1) return water + Math.round(peak * (1 - d * d));
        if (d <= SHELF) return water - 1;
        if (d <= SKIRT) return water - 1 - Math.round((d - SHELF) / (SKIRT - SHELF) * (water - 1 - floor));
        return Integer.MIN_VALUE;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int bx = Math.max(chunk.minX(), boundingBox.minX()); bx <= Math.min(chunk.maxX(), boundingBox.maxX()); bx++) {
            for (int bz = Math.max(chunk.minZ(), boundingBox.minZ()); bz <= Math.min(chunk.maxZ(), boundingBox.maxZ()); bz++) {
                float d = distance(bx, bz);
                int top = height(d);
                // This column's own seafloor: the island rises from it. (A world being generated keeps the "WG" height
                // maps; a live one, which the in-game test builds an island into, keeps the others.)
                int bottom = level.getHeight(level instanceof net.minecraft.server.level.ServerLevel
                        ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.OCEAN_FLOOR_WG, bx, bz);
                if (top < bottom) continue;
                // The same column always gets the same blocks, whichever chunk builds it.
                RandomSource column = RandomSource.create(seed ^ (bx * 341873128712L + bz * 132897987541L));
                boolean land = top >= water;
                boolean grass = top > water && d < 0.82F;
                BlockState surface, under;
                if (grass) {
                    surface = Blocks.GRASS_BLOCK.defaultBlockState();
                    under = Blocks.DIRT.defaultBlockState();
                } else if (land) {
                    surface = Blocks.SAND.defaultBlockState();
                    under = Blocks.SAND.defaultBlockState();
                } else {
                    float roll = column.nextFloat();
                    surface = d <= SHELF && roll < 0.2F ? Blocks.CLAY.defaultBlockState()
                            : roll > 0.9F ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
                    under = Blocks.SAND.defaultBlockState();
                }
                for (int y = bottom; y <= top; y++) {
                    BlockState state = y == top ? surface : y >= top - 3 ? under : Blocks.STONE.defaultBlockState();
                    pos.set(bx, y, bz);
                    level.setBlock(pos, state, 2);
                }
            }
        }
        placeFinds(level, chunk);
    }

    /** The point at an angle (from the island's own seeded angles) and distance out on its ellipse. */
    BlockPos at(double angle, float d) {
        float u = (float) Math.cos(angle) * a * d, v = (float) Math.sin(angle) * b * d;
        float cos = Mth.cos(rotation), sin = Mth.sin(rotation);
        return new BlockPos(x + Math.round(u * cos - v * sin), 0, z + Math.round(u * sin + v * cos));
    }

    private void placeFinds(WorldGenLevel level, BoundingBox chunk) {
        RandomSource finds = RandomSource.create(seed * 31 + 7);
        // The crate, washed up: on the outermost land block along one of the island's angles (on a small, steep island the
        // sand at the water's level can be a ring thinner than a block, so it's wherever the land ends).
        double angle = finds.nextDouble() * Math.PI * 2;
        BlockPos shore = null;
        for (float d = 0.5F; d <= 1.2F; d += 0.02F) {
            BlockPos spot = at(angle, d);
            if (height(distance(spot.getX(), spot.getZ())) >= water) shore = spot;
            else if (shore != null) break;
        }
        if (shore != null) {
            BlockPos crate = shore.atY(height(distance(shore.getX(), shore.getZ())) + 1);
            if (chunk.isInside(crate) && level.getBlockState(crate).isAir()) {
                level.setBlock(crate, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING,
                        net.minecraft.core.Direction.UP), 2);
                net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, finds, crate, CRATE);
            }
        }
        // Iron ore on the seabed just off the coast (John's call): two veins of two, where the shelf drops away and the water's
        // deep enough for the eel (Predator.DEEP), so going down for them is a risk, but one a swimmer has time for.
        for (int vein = 0; vein < ORE_VEINS; vein++) {
            double veinAngle = finds.nextDouble() * Math.PI * 2;
            BlockPos shallower = null;
            for (float d = SHELF; d <= SKIRT; d += 0.01F) {
                BlockPos spot = at(veinAngle, d);
                int top = height(distance(spot.getX(), spot.getZ()));
                if (top == Integer.MIN_VALUE) break;
                if (water - top < ORE_DEPTH) {
                    shallower = spot;
                    continue;
                }
                // On the slope's top where it's no deeper than a few blocks more; where the slope drops away steeply, into the
                // side of the last shallower column instead, at the depth wanted, facing the deep water.
                int y = top;
                if (water - top > ORE_DEPTH + 3 && shallower != null) {
                    spot = shallower;
                    y = water - ORE_DEPTH - 1;
                }
                for (int down = 0; down < 2; down++) {
                    BlockPos ore = spot.atY(y - down);
                    if (chunk.isInside(ore) && !level.getBlockState(ore).isAir() && level.getFluidState(ore).isEmpty()) {
                        level.setBlock(ore, Blocks.IRON_ORE.defaultBlockState(), 2);
                    }
                }
                break;
            }
        }
        // Food on the grass: a melon or two and a few sweet berry bushes.
        int melons = 1 + finds.nextInt(2), berries = 2 + finds.nextInt(3);
        for (int i = 0; i < melons + berries; i++) {
            BlockPos spot = at(finds.nextDouble() * Math.PI * 2, 0.15F + finds.nextFloat() * 0.5F);
            int top = height(distance(spot.getX(), spot.getZ()));
            BlockPos on = spot.atY(top + 1);
            if (top <= water || !chunk.isInside(on) || !level.getBlockState(on.below()).is(Blocks.GRASS_BLOCK) || !level.getBlockState(on).isAir()) continue;
            level.setBlock(on, i < melons ? Blocks.MELON.defaultBlockState()
                    : Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE, 3), 2);
        }
    }
}
