package dev.adrift.survival;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

/**
 * Minecraft's water is Adrift's salt water, so every biome's water is paled toward a light aqua (fresh water, the
 * {@code adrift:fresh_water} fluid, keeps Minecraft's everyday blue). Applied to every biome by
 * {@code data/adrift/neoforge/biome_modifier/salt_sea.json}; clients get the colours with the biomes.
 */
public record SaltSea() implements BiomeModifier {
    public static final MapCodec<SaltSea> CODEC = MapCodec.unit(SaltSea::new);

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.AFTER_EVERYTHING) return;
        builder.getSpecialEffects().waterColor(salty(builder.getSpecialEffects().waterColor()));
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }

    /** Pales a water colour 40% of the way toward a light aqua: salt water's colour. */
    public static int salty(int color) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        r += (int) ((0xA8 - r) * 0.4F);
        g += (int) ((0xE6 - g) * 0.4F);
        b += (int) ((0xFF - b) * 0.4F);
        return (color & 0xFF000000) | r << 16 | g << 8 | b;
    }
}
