package dev.adrift.registry;

import dev.adrift.Adrift;
import dev.adrift.raft.HelmBlock;
import dev.adrift.raft.RaftEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything the mod registers: the raft's blocks and items, the raft entity and the creative tab. */
public final class ModRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Adrift.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Adrift.MODID);
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(Adrift.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Adrift.MODID);

    /** The raft's floor: placed straight onto the water, like a lily pad. */
    public static final DeferredBlock<Block> RAFT_PLANK = BLOCKS.registerSimpleBlock("raft_plank", () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(1.5F, 3.0F).sound(SoundType.WOOD).ignitedByLava());
    /** The raft's 3x3 heart, which every raft starts as: nothing can break it, the predator included. */
    public static final DeferredBlock<Block> RAFT_CORE = BLOCKS.registerSimpleBlock("raft_core", () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).noLootTable());
    /** Where a player takes the wheel and steers the raft. */
    public static final DeferredBlock<HelmBlock> HELM = BLOCKS.registerBlock("helm", HelmBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());

    public static final DeferredItem<BlockItem> RAFT_PLANK_ITEM = ITEMS.registerItem("raft_plank",
            properties -> new PlaceOnWaterBlockItem(RAFT_PLANK.get(), properties.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> HELM_ITEM = ITEMS.registerSimpleBlockItem(HELM);
    public static final DeferredItem<BlockItem> RAFT_CORE_ITEM = ITEMS.registerSimpleBlockItem(RAFT_CORE);

    /** A raft's ship: the raft as it sails the ocean, drawn from its blocks in the hold. See {@link RaftEntity}. */
    public static final DeferredHolder<EntityType<?>, EntityType<RaftEntity>> RAFT = ENTITIES.registerEntityType("raft",
            RaftEntity::new, MobCategory.MISC, builder -> builder.sized(1.0F, 1.0F).noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(16).updateInterval(1));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.adrift"))
            .icon(() -> HELM_ITEM.get().getDefaultInstance())
            .displayItems((params, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModRegistry() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        TABS.register(modBus);
    }
}
