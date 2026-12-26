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
    /** How far its line reaches, how fast it's reeled in (blocks a tick), how near flotsam must come to be caught, and
     *  how hard it's thrown. The driftwood hook's: 24, 0.4, 1.25, 0.9. */
    public final double line, reel, reach, throwSpeed;

    public HookItem(Properties properties) {
        this(properties, HookEntity.LINE, 0.4, HookEntity.CATCH, 0.9);
    }

    /** A better hook (the iron hook, learned from its plan: John's call, the story's recipes). */
    public HookItem(Properties properties, double line, double reel, double reach, double throwSpeed) {
        super(properties);
        this.line = line;
        this.reel = reel;
        this.reach = reach;
        this.throwSpeed = throwSpeed;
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
                level.addFreshEntity(HookEntity.thrown(ModRegistry.HOOK.get(), player, this));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.6F, 0.7F);
                ItemStack stack = player.getItemInHand(hand);
                stack.hurtAndBreak(1, player, hand);
            }
        }
        player.swing(hand);
        return InteractionResult.SUCCESS;
    }
}
