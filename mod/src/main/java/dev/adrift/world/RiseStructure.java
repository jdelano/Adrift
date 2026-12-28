package dev.adrift.world;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Survivors;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The Rise, where {@link Survivors#at} puts it, past the Ninth Light: the structure set looks at every chunk, as the
 * lights' does, and the one its middle is in builds its island (bigger and higher than a light's) and the survivors'
 * camp on top ({@link RisePiece}).
 */
public class RiseStructure extends Structure {
    public static final MapCodec<RiseStructure> CODEC = simpleCodec(RiseStructure::new);

    public RiseStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        BlockPos at = Survivors.at(context.seed());
        if (at.getX() >> 4 != context.chunkPos().x() || at.getZ() >> 4 != context.chunkPos().z()) return Optional.empty();
        var generator = context.chunkGenerator();
        int water = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()) - 1;
        int floor = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
        IslandPiece island = new IslandPiece(at.getX(), at.getZ(), water, floor, Survivors.A, Survivors.B, 0, Survivors.PEAK, context.seed() ^ 0x5157L);
        RisePiece camp = new RisePiece(at.getX(), at.getZ(), water);
        return Optional.of(new GenerationStub(at.atY(water), builder -> {
            builder.addPiece(island);
            builder.addPiece(camp);
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModRegistry.RISE.get();
    }
}
