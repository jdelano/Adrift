package dev.adrift.survival;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * A strip of dried kelp bound with string: hold it to your wounds for two seconds and it heals three hearts. Health
 * doesn't come back from eating in Adrift (see {@link Survival}), so this is how to patch yourself up quickly.
 */
public class KelpBandageItem extends Item {
    /** How much it heals: three hearts. */
    public static final float HEALS = 6;
    private static final int USE_TICKS = 40;

    public KelpBandageItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.getHealth() >= player.getMaxHealth()) return InteractionResult.FAIL;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BRUSH;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel) {
            entity.heal(HEALS);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F);
            if (!(entity instanceof Player player && player.hasInfiniteMaterials())) stack.shrink(1);
            if (entity instanceof Player player) player.getCooldowns().addCooldown(stack, 20);
        }
        return stack;
    }
}
