package dev.adrift.world;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The nine lighthouses, each where {@link Lighthouses#at} puts it: the structure set looks at every chunk, and this
 * finds the light whose tower is in it (if any), and builds its island and then its lighthouse ({@link LighthousePiece}).
 */
public class LighthouseStructure extends Structure {
    public static final MapCodec<LighthouseStructure> CODEC = simpleCodec(LighthouseStructure::new);

    public LighthouseStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            BlockPos at = Lighthouses.at(context.seed(), n);
            if (at.getX() >> 4 != context.chunkPos().x() || at.getZ() >> 4 != context.chunkPos().z()) continue;
            var generator = context.chunkGenerator();
            int surface = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            int water = surface - 1;
            List<StructurePiece> pieces = pieces(context.seed(), n, at.getX(), at.getZ(), water);
            return Optional.of(new GenerationStub(at.atY(water), builder -> pieces.forEach(builder::addPiece)));
        }
        return Optional.empty();
    }

    /**
     * Light n's island and lighthouse, in the order they're built: the First Light's her own (Tomas's rock and his station,
     * {@link FirstLightPiece}), the Second's (Ida's drowning island, {@link SecondLightPiece}) and the Third's (Oren's
     * sundered island, {@link ThirdLightPiece}, with the Tern on its reef) and the Fourth's (Bea's ridge,
     * {@link FourthLightPiece}), the Fifth's (Kasimir's quarry, {@link FifthLightPiece}) and the Sixth's (Nell's garden on the
     * hill, slipped, {@link SixthLightPiece}), the Seventh's (Arlo's rock, {@link SeventhLightPiece}), the Eighth's (Sefa's
     * fields and tor, {@link EighthLightPiece}) and the Ninth's (Maren's muster island, {@link NinthLightPiece}).
     * {@link LighthousePiece}, a green hill and a lighthouse alike but for its puzzle, is no island's now.
     */
    public static List<StructurePiece> pieces(long seed, int n, int x, int z, int water) {
        if (n == 0) {
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n), StoryIslandPiece.ROCK), new FirstLightPiece(x, z, water, seed));
        }
        if (n == 1) {
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n), StoryIslandPiece.DROWNED), new SecondLightPiece(x, z, water, seed));
        }
        if (n == 8) {
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n), StoryIslandPiece.CAMP), new NinthLightPiece(x, z, water, seed));
        }
        if (n == 7) {
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n), StoryIslandPiece.FIELDS), new EighthLightPiece(x, z, water, seed));
        }
        if (n == 6) {
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n), StoryIslandPiece.STACK), new SeventhLightPiece(x, z, water, seed));
        }
        if (n == 5) {
            // Nell's island keeps the hill her puzzle's figures are scratched about (its spring, grotto and old cottages).
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n)), new SixthLightPiece(x, z, water, seed));
        }
        if (n == 4) {
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n), StoryIslandPiece.QUARRY), new FifthLightPiece(x, z, water, seed));
        }
        if (n == 3) {
            return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n), StoryIslandPiece.RIDGE), new FourthLightPiece(x, z, water, seed));
        }
        if (n == 2) {
            // Oren's sundered island, his station, and the supply ship Tern wrecked on its reef with her log.
            long island = Lighthouses.islandSeed(seed, n);
            int[] tern = ThirdLight.tern(island, water);
            return List.of(new StoryIslandPiece(x, z, water, island, StoryIslandPiece.SUNDERED), new ThirdLightPiece(x, z, water, seed),
                    new WreckPiece(x + tern[0], z + tern[1], water - ThirdLight.TERN_KEEL, water - 40, false, 1, island * 3 + 1, "Log of the Tern"));
        }
        return List.of(new StoryIslandPiece(x, z, water, Lighthouses.islandSeed(seed, n)), new LighthousePiece(n, x, z, water, seed));
    }

    @Override
    public StructureType<?> type() {
        return ModRegistry.LIGHTHOUSE.get();
    }
}
