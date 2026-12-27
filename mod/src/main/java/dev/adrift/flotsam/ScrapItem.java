package dev.adrift.flotsam;

import dev.adrift.registry.ModRegistry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/**
 * Scrap metal: the hook's head, the hammer's, the spear's, the still's tank, smelted into iron nuggets. (Planks are
 * reinforced with an iron nugget now: raft/RaftPlankBlock.)
 */
public class ScrapItem extends Item {
    public ScrapItem(Properties properties) {
        super(properties);
    }
}
