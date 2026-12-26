package dev.adrift.client;

import com.mojang.serialization.MapCodec;
import dev.adrift.flotsam.HookEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Whether the hook in a player's hand is out (thrown): the item model's {@code adrift:hook_out}, which draws it as the
 * coil of line it was thrown from, the line running out to the hook (as a fishing rod has its cast look).
 */
public record HookOut() implements ConditionalItemModelProperty {
    public static final MapCodec<HookOut> MAP_CODEC = MapCodec.unit(new HookOut());

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
        return owner instanceof Player player && HookEntity.clientOut(player) != null
                && (player.getMainHandItem() == stack || player.getOffhandItem() == stack);
    }

    @Override
    public MapCodec<HookOut> type() {
        return MAP_CODEC;
    }
}
