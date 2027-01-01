package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A lighthouse's island, big enough to explore (John's call), shaped by {@link StoryIsland}: its beach, plateau, hills and
 * summit, grass where it's gentle and bare stone where it's steep, the summit paved as the lighthouse's yard (no tree
 * takes root there). And things to find on it, placed from the island's seed: a path up from the beach to the summit, two
 * ruined cottages of the keepers who came before (their stores in a chest), a grotto cut into the middle hill with the
 * station's old cache, a spring of fresh water, and a few sheep, chickens and pigs. The lighthouse, its hut and its
 * puzzle are built after it by {@link LighthousePiece}. Trees, grass and flowers grow on it from the ocean biomes'
 * features, as on every island.
 */
public class StoryIslandPiece extends StructurePiece {
    /**
     * Its style: a green hill (every lighthouse island but those of their own), the First Light's rock ({@link FirstLight}),
     * the Second's drowning island ({@link SecondLight}), the Third's sundered island ({@link ThirdLight}), the Fourth's
     * windswept ridge ({@link FourthLight}), the Fifth's quarried hill ({@link FifthLight}), the Seventh's rock station
     * ({@link SeventhLight}), the Eighth's fields and tor ({@link EighthLight}), or the Ninth's muster island
     * ({@link NinthLight}).
     */
    public static final int HILL = 0, ROCK = 1, DROWNED = 2, SUNDERED = 3, RIDGE = 4, QUARRY = 5, STACK = 6, FIELDS = 7, CAMP = 8;
    private final int x, z, water, style;
    private final long seed;

    public StoryIslandPiece(int x, int z, int water, long seed) {
        this(x, z, water, seed, HILL);
    }

    public StoryIslandPiece(int x, int z, int water, long seed, int style) {
        super(ModRegistry.STORY_ISLAND_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
        this.style = style;
    }

    public StoryIslandPiece(CompoundTag tag) {
        super(ModRegistry.STORY_ISLAND_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.seed = tag.getLongOr("Seed", 0);
        // Islands begun before the First had her own were all hills: those keep their style.
        this.style = tag.getIntOr("Style", HILL);
    }

    private static BoundingBox box(int x, int z, int water) {
        int reach = StoryIsland.reach();
        return new BoundingBox(x - reach, water - 48, z - reach, x + reach, water + StoryIsland.SUMMIT + 6, z + reach);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putLong("Seed", seed);
        tag.putInt("Style", style);
    }

    /** The island's top at an offset from the middle. */
    private int height(int dx, int dz) {
        return switch (style) {
            case ROCK -> FirstLight.height(seed, water, dx, dz);
            case DROWNED -> SecondLight.height(seed, water, dx, dz);
            case SUNDERED -> ThirdLight.height(seed, water, dx, dz);
            case RIDGE -> FourthLight.height(seed, water, dx, dz);
            case QUARRY -> FifthLight.height(seed, water, dx, dz);
            case STACK -> SeventhLight.height(seed, water, dx, dz);
            case FIELDS -> EighthLight.height(seed, water, dx, dz);
            case CAMP -> NinthLight.height(seed, water, dx, dz);
            default -> StoryIsland.height(seed, water, dx, dz);
        };
    }

    private void put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (chunk.isInside(pos)) level.setBlock(pos, state, 2);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int bx = Math.max(chunk.minX(), boundingBox.minX()); bx <= Math.min(chunk.maxX(), boundingBox.maxX()); bx++) {
            for (int bz = Math.max(chunk.minZ(), boundingBox.minZ()); bz <= Math.min(chunk.maxZ(), boundingBox.maxZ()); bz++) {
                int dx = bx - x, dz = bz - z;
                int top = height(dx, dz);
                if (top == Integer.MIN_VALUE) continue;
                int bottom = level.getHeight(level instanceof net.minecraft.server.level.ServerLevel ? Heightmap.Types.OCEAN_FLOOR
                        : Heightmap.Types.OCEAN_FLOOR_WG, bx, bz);
                if (top < bottom) continue;
                float d = style == ROCK ? FirstLight.distance(seed, dx, dz) : StoryIsland.distance(seed, dx, dz);
                RandomSource column = RandomSource.create(seed ^ (bx * 341873128712L + bz * 132897987541L));
                float roll = column.nextFloat();
                int steep = 0;
                for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) steep = Math.max(steep, Math.abs(top - height(dx + side[0], dz + side[1])));
                BlockState surface, under;
                if (style == ROCK && top > water && !StoryIsland.summit(dx, dz)) {
                    // Tomas's rock: bare stone, grass only well up it where it's gentle, gravel and sand down in the cove.
                    under = Blocks.STONE.defaultBlockState();
                    float cove = FirstLight.cove(seed, dx, dz);
                    if (steep >= 2) {
                        surface = roll < 0.5F ? Blocks.STONE.defaultBlockState() : roll < 0.75F ? Blocks.ANDESITE.defaultBlockState()
                                : roll < 0.88F ? Blocks.COBBLESTONE.defaultBlockState() : roll < 0.95F ? Blocks.TUFF.defaultBlockState() : Blocks.GRANITE.defaultBlockState();
                    } else if (cove > 0.3F && d > FirstLight.LANDING) {
                        surface = roll < 0.6F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.85F ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.SAND.defaultBlockState();
                    } else if (FirstLight.inland(seed, dx, dz) >= 0.55F && roll < 0.85F) {
                        surface = roll < 0.04F ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                        under = Blocks.DIRT.defaultBlockState();
                    } else {
                        surface = roll < 0.4F ? Blocks.STONE.defaultBlockState() : roll < 0.6F ? Blocks.ANDESITE.defaultBlockState()
                                : roll < 0.7F ? Blocks.COBBLESTONE.defaultBlockState() : roll < 0.78F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                                : roll < 0.86F ? Blocks.GRAVEL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                        if (surface.is(Blocks.GRASS_BLOCK)) under = Blocks.DIRT.defaultBlockState();
                    }
                } else if (style == DROWNED && d <= 1 && !(top > water && StoryIsland.summit(dx, dz))) {
                    // Ida's island: crags and grass on the knoll, salt-killed ground on the low hummocks, and the drowned
                    // fields' mud and dirt under the sea.
                    under = Blocks.DIRT.defaultBlockState();
                    if (top > water + 1 && steep >= 2) {
                        surface = roll < 0.45F ? Blocks.STONE.defaultBlockState() : roll < 0.7F ? Blocks.ANDESITE.defaultBlockState()
                                : roll < 0.82F ? Blocks.COBBLESTONE.defaultBlockState() : roll < 0.92F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.TUFF.defaultBlockState();
                        under = Blocks.STONE.defaultBlockState();
                    } else if (top > water + 1) {
                        surface = roll < 0.75F ? Blocks.GRASS_BLOCK.defaultBlockState() : roll < 0.85F ? Blocks.COARSE_DIRT.defaultBlockState()
                                : roll < 0.93F ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    } else if (top >= water) {
                        surface = roll < 0.5F ? Blocks.GRASS_BLOCK.defaultBlockState() : roll < 0.75F ? Blocks.COARSE_DIRT.defaultBlockState()
                                : roll < 0.85F ? Blocks.ROOTED_DIRT.defaultBlockState() : roll < 0.93F ? Blocks.MUD.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                    } else {
                        surface = roll < 0.3F ? Blocks.MUD.defaultBlockState() : roll < 0.55F ? Blocks.DIRT.defaultBlockState()
                                : roll < 0.7F ? Blocks.COARSE_DIRT.defaultBlockState() : roll < 0.85F ? Blocks.CLAY.defaultBlockState()
                                : roll < 0.95F ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
                    }
                } else if (style == STACK && d <= 1 && !(top > water && StoryIsland.summit(dx, dz))) {
                    // Arlo's rock: bare cliffs, a little turf on the stack's top, boulders and the reef's gravel and sand.
                    under = Blocks.STONE.defaultBlockState();
                    if (top > water + 2 && steep >= 2) {
                        surface = roll < 0.45F ? Blocks.STONE.defaultBlockState() : roll < 0.7F ? Blocks.ANDESITE.defaultBlockState()
                                : roll < 0.85F ? Blocks.TUFF.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                    } else if (top > water + 2) {
                        surface = roll < 0.6F ? Blocks.GRASS_BLOCK.defaultBlockState() : roll < 0.75F ? Blocks.MOSS_BLOCK.defaultBlockState()
                                : roll < 0.85F ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
                        if (surface.is(Blocks.GRASS_BLOCK) || surface.is(Blocks.COARSE_DIRT)) under = Blocks.DIRT.defaultBlockState();
                    } else if (top >= water) {
                        surface = roll < 0.4F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : roll < 0.7F ? Blocks.STONE.defaultBlockState()
                                : roll < 0.9F ? Blocks.ANDESITE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                    } else {
                        surface = roll < 0.35F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.6F ? Blocks.STONE.defaultBlockState()
                                : roll < 0.85F ? Blocks.SAND.defaultBlockState() : Blocks.CLAY.defaultBlockState();
                        under = Blocks.SAND.defaultBlockState();
                    }
                } else if (style == CAMP && d <= 1 && !(top > water && StoryIsland.summit(dx, dz))) {
                    // Maren's island: the meadow's turf, worn where the camp stood, and the beach's sand.
                    under = Blocks.DIRT.defaultBlockState();
                    if (top > water) {
                        surface = roll < 0.05F ? Blocks.COARSE_DIRT.defaultBlockState() : roll < 0.07F ? Blocks.PODZOL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                    } else {
                        surface = top == water || roll < 0.75F ? Blocks.SAND.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                        under = Blocks.SAND.defaultBlockState();
                    }
                } else if (style == FIELDS && d <= 1 && !(top > water && StoryIsland.summit(dx, dz))) {
                    // Sefa's island: the tor's rock on its flanks, her fields' turf, the beach's sand.
                    under = Blocks.DIRT.defaultBlockState();
                    if (EighthLight.flank(dx, dz) && steep >= 2) {
                        surface = roll < 0.45F ? Blocks.STONE.defaultBlockState() : roll < 0.65F ? Blocks.ANDESITE.defaultBlockState()
                                : roll < 0.8F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.GRANITE.defaultBlockState();
                        under = Blocks.STONE.defaultBlockState();
                    } else if (top > water) {
                        surface = roll < 0.03F ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                    } else {
                        surface = top == water || roll < 0.7F ? Blocks.SAND.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                        under = Blocks.SAND.defaultBlockState();
                    }
                } else if (style == QUARRY && top > water && top < StoryIsland.height(seed, water, dx, dz)) {
                    // The quarry, cut: fresh stone in its faces, gravel and chippings on its benches and floor.
                    under = Blocks.STONE.defaultBlockState();
                    surface = steep >= 2 ? (roll < 0.7F ? Blocks.STONE.defaultBlockState() : roll < 0.9F ? Blocks.ANDESITE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState())
                            : roll < 0.45F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.75F ? Blocks.STONE.defaultBlockState()
                            : roll < 0.9F ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
                } else if (style == RIDGE && d <= 1 && top >= water && !(top > water && StoryIsland.summit(dx, dz))) {
                    // Bea's ridge: grass up its sides to the crest, chalk where it's steep and in the cliffs at its ends, a
                    // beach of sand and shingle along its foot.
                    under = Blocks.DIRT.defaultBlockState();
                    if (d > StoryIsland.BEACH && top <= water + 2) {
                        surface = roll < 0.7F ? Blocks.SAND.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                        under = Blocks.SAND.defaultBlockState();
                    } else if (steep >= 2) {
                        surface = roll < 0.5F ? Blocks.CALCITE.defaultBlockState() : roll < 0.8F ? Blocks.DIORITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                        under = Blocks.CALCITE.defaultBlockState();
                    } else {
                        surface = roll < 0.9F ? Blocks.GRASS_BLOCK.defaultBlockState() : roll < 0.95F ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
                    }
                } else if (style == SUNDERED && d <= 1 && !(top > water && StoryIsland.summit(dx, dz))) {
                    // Oren's island: a moor of grass, heath and moss on both halves, bare rock where it's steep (the rift's
                    // walls, the cliffs), and gravel and stone on the rift's floor.
                    under = Blocks.DIRT.defaultBlockState();
                    if (top < water) {
                        surface = roll < 0.6F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.9F ? Blocks.STONE.defaultBlockState() : Blocks.SAND.defaultBlockState();
                        under = Blocks.STONE.defaultBlockState();
                    } else if (steep >= 2) {
                        surface = roll < 0.45F ? Blocks.STONE.defaultBlockState() : roll < 0.7F ? Blocks.ANDESITE.defaultBlockState()
                                : roll < 0.8F ? Blocks.TUFF.defaultBlockState() : roll < 0.9F ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                        under = Blocks.STONE.defaultBlockState();
                    } else {
                        surface = roll < 0.6F ? Blocks.GRASS_BLOCK.defaultBlockState() : roll < 0.72F ? Blocks.COARSE_DIRT.defaultBlockState()
                                : roll < 0.82F ? Blocks.PODZOL.defaultBlockState() : roll < 0.9F ? Blocks.MOSS_BLOCK.defaultBlockState()
                                : roll < 0.95F ? Blocks.STONE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                    }
                } else if (top > water && StoryIsland.summit(dx, dz)) {
                    // The lighthouse's yard, paved.
                    surface = roll < 0.55F ? Blocks.STONE_BRICKS.defaultBlockState() : roll < 0.8F ? Blocks.COBBLESTONE.defaultBlockState()
                            : Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                    under = Blocks.STONE.defaultBlockState();
                } else if (top > water && steep >= 3) {
                    // Cliffs: bare rock.
                    surface = roll < 0.6F ? Blocks.STONE.defaultBlockState() : roll < 0.85F ? Blocks.ANDESITE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                    under = Blocks.STONE.defaultBlockState();
                } else if (top > water && d <= StoryIsland.BEACH) {
                    surface = roll < 0.04F ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                    under = Blocks.DIRT.defaultBlockState();
                } else if (top >= water) {
                    surface = Blocks.SAND.defaultBlockState();
                    under = Blocks.SAND.defaultBlockState();
                } else {
                    surface = d <= StoryIsland.SHELF && roll < 0.2F ? Blocks.CLAY.defaultBlockState()
                            : roll > 0.9F ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
                    under = Blocks.SAND.defaultBlockState();
                }
                for (int y = bottom; y <= top; y++) {
                    pos.set(bx, y, bz);
                    BlockState fill = y == top ? surface : y >= top - 3 ? under : Blocks.STONE.defaultBlockState();
                    if (style == STACK && y < top && y >= water - 3 && under.is(Blocks.STONE)) fill = stratum(y, column.nextFloat());
                    level.setBlock(pos, fill, 2);
                }
                if (style == RIDGE && d <= 1 && top > water + 2 && !StoryIsland.summit(dx, dz)) {
                    // The ridge's windswept grass, and a few flowers in its lee.
                    float plant = column.nextFloat();
                    pos.set(bx, top + 1, bz);
                    if (surface.is(Blocks.GRASS_BLOCK) && level.getBlockState(pos).isAir()) {
                        if (plant < 0.3F) level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), 2);
                        else if (plant < 0.33F) level.setBlock(pos, Blocks.CORNFLOWER.defaultBlockState(), 2);
                        else if (plant < 0.35F) level.setBlock(pos, Blocks.OXEYE_DAISY.defaultBlockState(), 2);
                    }
                }
                if (style == SUNDERED && d <= 1 && top > water && !StoryIsland.summit(dx, dz)) {
                    // The moor's ferns and grass.
                    float plant = column.nextFloat();
                    pos.set(bx, top + 1, bz);
                    if ((surface.is(Blocks.GRASS_BLOCK) || surface.is(Blocks.PODZOL)) && level.getBlockState(pos).isAir()) {
                        if (plant < 0.1F) level.setBlock(pos, Blocks.FERN.defaultBlockState(), 2);
                        else if (plant < 0.25F) level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), 2);
                    }
                }
                if (style == CAMP && d <= 1 && top > water && surface.is(Blocks.GRASS_BLOCK) && !StoryIsland.summit(dx, dz)) {
                    // The meadow's grass, long now, and its flowers.
                    float plant = column.nextFloat();
                    pos.set(bx, top + 1, bz);
                    if (level.getBlockState(pos).isAir()) {
                        if (plant < 0.3F) level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), 2);
                        else if (plant < 0.32F) level.setBlock(pos, Blocks.OXEYE_DAISY.defaultBlockState(), 2);
                        else if (plant < 0.335F) level.setBlock(pos, Blocks.CORNFLOWER.defaultBlockState(), 2);
                    }
                }
                if (style == FIELDS && d <= 1 && top > water && surface.is(Blocks.GRASS_BLOCK) && !StoryIsland.summit(dx, dz)) {
                    // The fields' grass, and their flowers.
                    float plant = column.nextFloat();
                    pos.set(bx, top + 1, bz);
                    if (level.getBlockState(pos).isAir()) {
                        if (plant < 0.18F) level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), 2);
                        else if (plant < 0.2F) level.setBlock(pos, Blocks.DANDELION.defaultBlockState(), 2);
                        else if (plant < 0.215F) level.setBlock(pos, Blocks.POPPY.defaultBlockState(), 2);
                        else if (plant < 0.225F) level.setBlock(pos, Blocks.AZURE_BLUET.defaultBlockState(), 2);
                    }
                }
                if (style == STACK && d <= 1 && top < water && top >= water - 3 && column.nextFloat() < 0.3F) {
                    // The reef's seagrass.
                    pos.set(bx, top + 1, bz);
                    level.setBlock(pos, Blocks.SEAGRASS.defaultBlockState(), 2);
                }
                if (style == DROWNED && d <= 1 && !StoryIsland.summit(dx, dz)) {
                    // The drowned fields' seagrass, and on the low ground the salt-killed bushes and the grass that's left.
                    float plant = column.nextFloat();
                    pos.set(bx, top + 1, bz);
                    if (top < water && top >= water - 3 && plant < 0.3F) {
                        level.setBlock(pos, Blocks.SEAGRASS.defaultBlockState(), 2);
                    } else if (top >= water && top <= water + 1 && !surface.is(Blocks.GRAVEL) && level.getBlockState(pos).isAir()) {
                        if (plant < 0.12F) level.setBlock(pos, Blocks.DEAD_BUSH.defaultBlockState(), 2);
                        else if (plant < 0.3F && surface.is(Blocks.GRASS_BLOCK)) level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), 2);
                    }
                }
            }
        }
        RandomSource finds = RandomSource.create(seed * 31 + 11);
        Layout layout = layout(finds);
        if (style == ROCK) {
            // Tomas's rock: the cove's wreckage and its steps are the lighthouse's (FirstLightPiece); the grotto and the spring
            // round to either side of the cove.
            double cove = FirstLight.coveAngle(seed);
            grotto(level, chunk, cove + 1.0);
            spring(level, chunk, cove - 1.1);
        } else if (style == CAMP) {
            // Maren's island: a path worn from the landing up the hill; the camp, the hall and the boatyard are the
            // lighthouse's (NinthLightPiece).
            path(level, chunk, NinthLight.landingAngle(seed));
        } else if (style == STACK || style == FIELDS) {
            // Arlo's rock: no hill, so no path, ruins, grotto or spring; the stack and the reef are all there is. Sefa's
            // island: her stair, her fields and her buildings are the lighthouse's (EighthLightPiece).
        } else if (style == QUARRY) {
            // Kasimir's quarried hill: no ruins or path where the quarry's cut; the grotto runs into the hill from the west,
            // the spring wells up on its north side.
            grotto(level, chunk, Math.PI);
            spring(level, chunk, -Math.PI / 2 - 0.3);
        } else if (style == RIDGE) {
            // Bea's ridge: the charger, the store and the blades are the lighthouse's (FourthLightPiece); the grotto runs
            // into the ridge's side, the spring wells up on the other.
            double along = StoryIsland.rotation(seed);
            grotto(level, chunk, along + Math.PI / 2 + 0.5);
            spring(level, chunk, along - Math.PI / 2 - 0.4);
        } else if (style == SUNDERED) {
            // Oren's island: the paths, the bridge and the landing are the lighthouse's (ThirdLightPiece); the grotto runs into
            // the moor from the north-west, the spring wells up on it to the north-east.
            grotto(level, chunk, -Math.PI / 2 - 0.8);
            spring(level, chunk, -Math.PI / 2 + 0.9);
        } else if (style == DROWNED) {
            // Ida's island: the drowned row, the quay and the steps are the lighthouse's (SecondLightPiece); the grotto runs
            // into the knoll from the north-east, and the spring went salt when the sea came over the low ground.
            grotto(level, chunk, -Math.PI / 2 + 0.7);
        } else {
            path(level, chunk, layout.landing());
            for (int i = 0; i < 2; i++) ruin(level, chunk, layout.ruins()[i], i);
            grotto(level, chunk, layout.grotto());
            spring(level, chunk, layout.spring());
        }
        if (style != STACK && style != FIELDS && style != CAMP) animals(level, chunk, finds);
        for (int i = 0; i < 4; i++) stack(level, chunk, finds.nextDouble() * Math.PI * 2, i);
    }

    /**
     * Arlo's rock's cliffs, in bands: stone and andesite and tuff in layers a few blocks thick, weathered to cobble and
     * moss near the water.
     */
    private BlockState stratum(int y, float roll) {
        int band = Math.floorMod(y - water + (int) (seed & 3), 11);
        if (y <= water + 1) return roll < 0.35F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : roll < 0.6F ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        BlockState layer = band < 4 ? Blocks.STONE.defaultBlockState() : band < 6 ? Blocks.TUFF.defaultBlockState()
                : band < 9 ? Blocks.ANDESITE.defaultBlockState() : band < 10 ? Blocks.DIORITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        return roll < 0.08F ? Blocks.COBBLESTONE.defaultBlockState() : roll < 0.12F ? Blocks.ANDESITE.defaultBlockState() : layer;
    }

    /** A sea stack off the coast: a pillar of rock from the seafloor up out of the water, to steer round. */
    private void stack(WorldGenLevel level, BoundingBox chunk, double angle, int which) {
        int[] at = null;
        for (double out = Lighthouses.B * 0.8; out < StoryIsland.reach(); out += 1) {
            int[] here = toward(angle, out);
            if (StoryIsland.distance(seed, here[0], here[1]) >= 1.3F) {
                at = here;
                break;
            }
        }
        if (at == null) return;
        RandomSource cell = RandomSource.create(seed * 13 + which);
        int high = water + 5 + cell.nextInt(6);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) >= 3 && (Math.abs(dx) + Math.abs(dz) == 4 || cell.nextBoolean())) continue;
                BlockPos column = new BlockPos(x + at[0] + dx, 0, z + at[1] + dz);
                if (!chunk.isInside(column.atY(water))) continue;
                int bottom = level.getHeight(level instanceof net.minecraft.server.level.ServerLevel ? Heightmap.Types.OCEAN_FLOOR
                        : Heightmap.Types.OCEAN_FLOOR_WG, column.getX(), column.getZ());
                int top = high - 2 * (Math.abs(dx) + Math.abs(dz)) - cell.nextInt(2);
                for (int y = bottom; y <= top; y++) {
                    level.setBlock(column.atY(y), y > water && cell.nextFloat() < 0.3F ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
    }

    /**
     * Which way from the middle an island's features lie, from its seed: the path's landing, the two ruined cottages, the
     * grotto and the spring (so a lighthouse's puzzle can use them: the Sixth's figures are scratched there).
     */
    public record Layout(double landing, double[] ruins, double grotto, double spring) {
        /** The spring's middle, the first ruined cottage's, and the grotto's mouth and chamber: offsets from the middle. */
        public int[] springAt() {
            return toward(spring, Lighthouses.B * 0.42);
        }

        public int[] cottageAt() {
            return toward(ruins[0], Lighthouses.B * 0.5);
        }

        public int[] grottoMouth() {
            return toward(grotto, StoryIsland.SUMMIT_RADIUS + 10);
        }

        public int[] grottoChamber() {
            return toward(grotto, StoryIsland.SUMMIT_RADIUS + 10 - 11);
        }
    }

    /** An island's layout, from its seed. */
    public static Layout layout(long seed) {
        return layout(RandomSource.create(seed * 31 + 11));
    }

    private static Layout layout(RandomSource finds) {
        double landing = finds.nextDouble() * Math.PI * 2;
        double[] ruins = new double[2];
        for (int i = 0; i < 2; i++) ruins[i] = landing + Math.PI * (0.55 + i * 0.75) + finds.nextDouble() * 0.3;
        double grotto = landing + Math.PI * 1.05 + finds.nextDouble() * 0.4;
        double spring = landing + Math.PI * 0.2 + finds.nextDouble() * 0.3;
        return new Layout(landing, ruins, grotto, spring);
    }

    /** An offset at an angle and a distance (in blocks) from the middle. */
    public static int[] toward(double angle, double distance) {
        return new int[] {(int) Math.round(Math.cos(angle) * distance), (int) Math.round(Math.sin(angle) * distance)};
    }

    /** The path from the beach up to the summit, two wide, trodden into the grass. */
    private void path(WorldGenLevel level, BoundingBox chunk, double angle) {
        double sideX = -Math.sin(angle), sideZ = Math.cos(angle);
        for (double along = Lighthouses.A * 1.2; along > StoryIsland.SUMMIT_RADIUS - 1; along -= 0.5) {
            int[] at = toward(angle, along);
            if (StoryIsland.distance(seed, at[0], at[1]) > StoryIsland.BEACH) continue;
            for (int w = 0; w <= 1; w++) {
                int px = at[0] + (int) Math.round(sideX * w), pz = at[1] + (int) Math.round(sideZ * w);
                int top = height(px, pz);
                BlockPos here = new BlockPos(x + px, top, z + pz);
                if (!chunk.isInside(here)) continue;
                if (level.getBlockState(here).is(Blocks.GRASS_BLOCK)) level.setBlock(here, Blocks.DIRT_PATH.defaultBlockState(), 2);
            }
        }
    }

    /** A keepers' cottage fallen to ruin: mossy walls, some gone, a doorway, part of a roof, and a chest of stores. */
    private void ruin(WorldGenLevel level, BoundingBox chunk, double angle, int which) {
        int[] at = toward(angle, Lighthouses.B * 0.5);
        int g = height(at[0], at[1]);
        if (g <= water + 1) return;
        RandomSource cell = RandomSource.create(seed * 17 + which);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int px = at[0] + dx, pz = at[1] + dz, top = height(px, pz);
                for (int y = Math.min(top, g) - 1; y < g; y++) put(level, chunk, px, y, pz, Blocks.DIRT.defaultBlockState());
                boolean inside = Math.abs(dx) <= 2 && Math.abs(dz) <= 2, wall = inside && (Math.abs(dx) == 2 || Math.abs(dz) == 2);
                put(level, chunk, px, g, pz, inside ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                for (int y = g + 1; y <= Math.max(top, g) + 4; y++) put(level, chunk, px, y, pz, Blocks.AIR.defaultBlockState());
                if (wall) {
                    boolean doorway = dz == 2 && dx == 0;
                    int high = doorway ? 0 : 1 + cell.nextInt(3);
                    for (int y = 1; y <= high; y++) {
                        put(level, chunk, px, g + y, pz, cell.nextFloat() < 0.6F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                    }
                } else if (inside && cell.nextFloat() < 0.15F && !(dx == -1 && dz == -1)) {
                    // Rubble from the fallen roof.
                    put(level, chunk, px, g + 1, pz, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                }
            }
        }
        BlockPos chest = new BlockPos(x + at[0] - 1, g + 1, z + at[1] - 1);
        if (chunk.isInside(chest)) {
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
            fill(level, chest, which == 0
                    ? List.of(new ItemStack(Items.BREAD, 4), new ItemStack(Items.STRING, 4), new ItemStack(Items.TORCH, 6), new ItemStack(Items.IRON_INGOT, 2))
                    : List.of(new ItemStack(Items.WHEAT_SEEDS, 6), new ItemStack(Items.LEATHER, 3), new ItemStack(Items.COAL, 5), new ItemStack(Items.BUCKET)));
        }
    }

    /** A grotto cut into the middle hill's side: a passage in, and a chamber with the station's old cache. */
    private void grotto(WorldGenLevel level, BoundingBox chunk, double angle) {
        double in = StoryIsland.SUMMIT_RADIUS + 10;
        int[] mouth = toward(angle, in);
        int floor = height(mouth[0], mouth[1]);
        if (floor <= water + StoryIsland.PLATEAU) return;
        double sideX = -Math.sin(angle), sideZ = Math.cos(angle);
        // The passage, two wide and three high, level, straight toward the middle.
        for (double along = in + 1; along >= in - 8; along -= 0.5) {
            int[] at = toward(angle, along);
            for (int w = 0; w <= 1; w++) {
                int px = at[0] + (int) Math.round(sideX * w), pz = at[1] + (int) Math.round(sideZ * w);
                put(level, chunk, px, floor, pz, Blocks.COBBLESTONE.defaultBlockState());
                for (int y = floor + 1; y <= floor + 3; y++) put(level, chunk, px, y, pz, Blocks.AIR.defaultBlockState());
            }
        }
        // The chamber.
        int[] room = toward(angle, in - 11);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                put(level, chunk, room[0] + dx, floor, room[1] + dz, Blocks.COBBLESTONE.defaultBlockState());
                for (int y = floor + 1; y <= floor + 3; y++) {
                    put(level, chunk, room[0] + dx, y, room[1] + dz, edge ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, room[0] + dx, floor + 4, room[1] + dz, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        // Its doorway, from the passage.
        int[] door = toward(angle, in - 8);
        for (int w = 0; w <= 1; w++) {
            for (int y = floor + 1; y <= floor + 2; y++) {
                put(level, chunk, door[0] + (int) Math.round(sideX * w), y, door[1] + (int) Math.round(sideZ * w), Blocks.AIR.defaultBlockState());
            }
        }
        put(level, chunk, room[0], floor + 3, room[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BlockPos chest = new BlockPos(x + room[0] + 1, floor + 1, z + room[1] + 1);
        if (chunk.isInside(chest)) {
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), 2);
            fill(level, chest, List.of(new ItemStack(Items.IRON_INGOT, 5), new ItemStack(Items.GOLD_INGOT, 2), new ItemStack(Items.COAL, 10),
                    new ItemStack(Items.COPPER_INGOT, 6), new ItemStack(Items.DIAMOND), new ItemStack(Items.REDSTONE, 4)));
        }
    }

    /** A spring: a little pool of fresh water, sunk into the plateau, with a stone rim. */
    private void spring(WorldGenLevel level, BoundingBox chunk, double angle) {
        int[] at = toward(angle, Lighthouses.B * 0.42);
        int g = height(at[0], at[1]);
        if (g <= water + 1) return;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int px = at[0] + dx, pz = at[1] + dz, top = height(px, pz);
                boolean pool = Math.abs(dx) <= 2 && Math.abs(dz) <= 1, rim = !pool;
                for (int y = Math.min(top, g) - 2; y < g; y++) put(level, chunk, px, y, pz, Blocks.STONE.defaultBlockState());
                put(level, chunk, px, g, pz, rim ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : ModRegistry.FRESH_WATER_BLOCK.get().defaultBlockState());
                if (pool) put(level, chunk, px, g - 1, pz, ModRegistry.FRESH_WATER_BLOCK.get().defaultBlockState());
                for (int y = g + 1; y <= Math.max(top, g) + 3; y++) put(level, chunk, px, y, pz, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** A few animals gone wild since the keepers left: sheep, chickens and pigs, on the grass. */
    private void animals(WorldGenLevel level, BoundingBox chunk, RandomSource finds) {
        List<EntityType<? extends Mob>> kinds = List.of(EntityType.SHEEP, EntityType.SHEEP, EntityType.CHICKEN, EntityType.CHICKEN, EntityType.PIG, EntityType.PIG);
        for (EntityType<? extends Mob> kind : kinds) {
            int[] at = toward(finds.nextDouble() * Math.PI * 2, Lighthouses.B * (0.25 + finds.nextDouble() * 0.35));
            int top = height(at[0], at[1]);
            BlockPos spot = new BlockPos(x + at[0], top + 1, z + at[1]);
            if (!chunk.isInside(spot) || top <= water || StoryIsland.summit(at[0], at[1])) continue;
            Mob animal = kind.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (animal == null) continue;
            animal.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, finds.nextFloat() * 360, 0);
            animal.setPersistenceRequired();
            level.addFreshEntity(animal);
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2, items.get(i));
        }
    }
}
