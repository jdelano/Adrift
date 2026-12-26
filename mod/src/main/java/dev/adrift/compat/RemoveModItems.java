package dev.adrift.compat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * A global loot modifier that takes every item of one mod out of all loot: chests, fishing, mobs, suspicious sand.
 * {@code data/adrift/loot_modifiers/no_tombstone_loot.json} uses it for Corail Tombstone, whose items (all but its
 * graves are turned off in the pack) it also adds to loot in code, where no data file reaches.
 */
public class RemoveModItems extends LootModifier {
    public static final MapCodec<RemoveModItems> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance)
            .and(Codec.STRING.fieldOf("namespace").forGetter(modifier -> modifier.namespace))
            .apply(instance, RemoveModItems::new));

    private final String namespace;

    public RemoveModItems(LootItemCondition[] conditions, int priority, String namespace) {
        super(conditions, priority);
        this.namespace = namespace;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        loot.removeIf(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(namespace));
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
