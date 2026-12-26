package dev.adrift.flotsam;

import dev.adrift.registry.ModRegistry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/**
 * Scrap metal. Used on a raft plank, it bolts it over (one scrap), into a reinforced raft plank the predator can't bite
 * through (DESIGN: "reinforced planks keep it from biting through"). On a raft, the click happens in the hold, where
 * the plank really is.
 */
public class ScrapItem extends Item {
    public ScrapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (!level.getBlockState(pos).is(ModRegistry.RAFT_PLANK.get())) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.setBlock(pos, ModRegistry.REINFORCED_RAFT_PLANK.get().defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
