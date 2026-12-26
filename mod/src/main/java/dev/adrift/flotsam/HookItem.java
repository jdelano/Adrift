package dev.adrift.flotsam;

import dev.adrift.registry.ModRegistry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The hook: right-click to throw it, right-click again to reel it in with whatever it caught ({@link HookEntity}).
 * Crafted from the first flotsam (John's call): driftwood, scrap and seaweed for a line.
 */
public class HookItem extends Item {
    public HookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            HookEntity out = HookEntity.of(player);
            if (out != null) {
                if (!out.reeling()) {
                    out.reelIn();
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.8F, 0.9F);
                }
            } else {
                level.addFreshEntity(HookEntity.thrown(ModRegistry.HOOK.get(), player));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.6F, 0.7F);
                ItemStack stack = player.getItemInHand(hand);
                stack.hurtAndBreak(1, player, hand);
            }
        }
        player.swing(hand);
        return InteractionResult.SUCCESS;
    }
}
