package dev.adrift.world;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import dev.adrift.story.DrownedTower;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** The drowned tower, where {@link DrownedTower#at} puts it: the structure set looks at every chunk, as the lights' does. */
public class DrownedTowerStructure extends Structure {
    public static final MapCodec<DrownedTowerStructure> CODEC = simpleCodec(DrownedTowerStructure::new);

    public DrownedTowerStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        BlockPos at = DrownedTower.at(context.seed());
        if (at.getX() >> 4 != context.chunkPos().x() || at.getZ() >> 4 != context.chunkPos().z()) return Optional.empty();
        var generator = context.chunkGenerator();
        int water = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()) - 1;
        int floor = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
        if (water - floor < DrownedTowerPiece.STOREY * 2) return Optional.empty();
        return Optional.of(new GenerationStub(at.atY(water), builder -> builder.addPiece(new DrownedTowerPiece(at.getX(), at.getZ(), water, floor))));
    }

    @Override
    public StructureType<?> type() {
        return ModRegistry.DROWNED_TOWER.get();
    }
}
