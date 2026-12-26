package dev.adrift.survival;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A driftwood cup (John's call: a cup to scoop water from the sea, that pours out as well as being drunk from). Empty,
 * it's dipped in water: the sea fills it with seawater, fresh water with fresh. Full, it's drunk from (seawater makes
 * thirst worse, fresh quenches it, as the bottles do: see {@link Survival}), poured into a still or a cauldron
 * ({@link StillBlock}, {@link Survival}), or, sneaking, tipped out. Drunk from or tipped out, it's empty even in
 * creative (where Minecraft would leave what's drunk as it was), so it always does what it says; its tooltip says how.
 */
public class CupItem extends Item {
    public enum Water { NONE, SALT, FRESH }

    private final Water water;

    public CupItem(Water water, Properties properties) {
        super(properties);
        this.water = water;
    }

    public Water water() {
        return water;
    }

    /** What a cup holds, or NONE if it isn't a cup or is empty. */
    public static Water of(ItemStack stack) {
        return stack.getItem() instanceof CupItem cup ? cup.water : Water.NONE;
    }

    public static ItemStack filled(Water water) {
        return new ItemStack(switch (water) {
            case NONE -> ModRegistry.CUP.get();
            case SALT -> ModRegistry.SEAWATER_CUP.get();
            case FRESH -> ModRegistry.FRESH_WATER_CUP.get();
        });
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (water == Water.NONE) {
            BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            FluidState fluid = level.getFluidState(pos);
            if (!fluid.is(FluidTags.WATER)) return InteractionResult.PASS;
            boolean fresh = fluid.getType().isSame(ModRegistry.FRESH_WATER.get());
            level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 0.9F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            return InteractionResult.SUCCESS.heldItemTransformedTo(ItemUtils.createFilledResult(stack, player, filled(fresh ? Water.FRESH : Water.SALT)));
        }
        // Seawater is poured out where it's aimed, onto the ground or back into the sea (John's call: it kept being drunk);
        // it's drunk only aimed at nothing in reach. Fresh water is drunk, and tipped out only sneaking.
        BlockHitResult aimed = water == Water.SALT ? getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY) : null;
        if (player.isSecondaryUseActive() || aimed != null && aimed.getType() == HitResult.Type.BLOCK) {
            if (level instanceof ServerLevel server) {
                Vec3 at = aimed != null && aimed.getType() == HitResult.Type.BLOCK ? aimed.getLocation()
                        : player.getEyePosition().add(player.getViewVector(1).scale(0.8)).add(0, -0.4, 0);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.BOTTLE_EMPTY, SoundSource.NEUTRAL, 1.0F, 0.9F);
                server.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.1, at.z, 12, 0.15, 0.1, 0.15, 0.1);
            }
            return InteractionResult.SUCCESS.heldItemTransformedTo(filled(Water.NONE));
        }
        return super.use(level, player, hand);
    }

    /** Drunk from: empty (in creative too). */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        return water != Water.NONE && entity instanceof Player player && player.hasInfiniteMaterials() ? filled(Water.NONE) : result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, java.util.function.Consumer<Component> builder,
                                TooltipFlag flag) {
        if (water == Water.NONE) {
            builder.accept(Component.translatable("item.adrift.cup.how").withStyle(net.minecraft.ChatFormatting.GRAY));
        } else if (water == Water.SALT) {
            builder.accept(Component.translatable("item.adrift.seawater_cup.pour").withStyle(net.minecraft.ChatFormatting.GRAY));
            builder.accept(Component.translatable("item.adrift.full_cup.pour").withStyle(net.minecraft.ChatFormatting.GRAY));
            builder.accept(Component.translatable("item.adrift.seawater_cup.drink").withStyle(net.minecraft.ChatFormatting.GRAY));
        } else {
            builder.accept(Component.translatable("item.adrift.full_cup.drink").withStyle(net.minecraft.ChatFormatting.GRAY));
            builder.accept(Component.translatable("item.adrift.full_cup.pour").withStyle(net.minecraft.ChatFormatting.GRAY));
            builder.accept(Component.translatable("item.adrift.full_cup.tip").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
