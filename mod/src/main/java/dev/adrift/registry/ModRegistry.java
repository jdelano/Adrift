package dev.adrift.registry;

import dev.adrift.Adrift;
import com.mojang.serialization.Codec;
import dev.adrift.raft.AnchorBlock;
import dev.adrift.raft.HelmBlock;
import com.mojang.serialization.MapCodec;
import dev.adrift.compat.RemoveModItems;
import dev.adrift.flotsam.FlotsamEntity;
import dev.adrift.flotsam.FlotsamNetBlock;
import dev.adrift.flotsam.FlotsamNetBlockEntity;
import dev.adrift.flotsam.ScrapItem;
import dev.adrift.flotsam.HookEntity;
import dev.adrift.flotsam.HookItem;
import dev.adrift.world.IslandPiece;
import dev.adrift.world.IslandStructure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import dev.adrift.survival.KelpBandageItem;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import dev.adrift.survival.SaltSea;
import net.neoforged.neoforge.common.world.BiomeModifier;
import dev.adrift.survival.Survival;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import dev.adrift.raft.RaftEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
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
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Adrift.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Adrift.MODID);
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, Adrift.MODID);
    public static final DeferredHolder<MapCodec<? extends BiomeModifier>, MapCodec<SaltSea>> SALT_SEA = BIOME_MODIFIERS.register("salt_sea", () -> SaltSea.CODEC);
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Adrift.MODID);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<RemoveModItems>> REMOVE_MOD_ITEMS = LOOT_MODIFIERS.register("remove_mod_items", () -> RemoveModItems.CODEC);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Adrift.MODID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Adrift.MODID);
    /** The ocean world's islands (world/IslandStructure). */
    public static final DeferredHolder<StructureType<?>, StructureType<IslandStructure>> ISLAND = STRUCTURE_TYPES.register("island", () -> () -> IslandStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<dev.adrift.world.LighthouseStructure>> LIGHTHOUSE = STRUCTURE_TYPES.register("lighthouse",
            () -> () -> dev.adrift.world.LighthouseStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ISLAND_PIECE = STRUCTURE_PIECES.register("island",
            () -> (StructurePieceType.ContextlessType) IslandPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> STORY_ISLAND_PIECE = STRUCTURE_PIECES.register("story_island",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.StoryIslandPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> LIGHTHOUSE_PIECE = STRUCTURE_PIECES.register("lighthouse",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.LighthousePiece::new);
    /** The First Light's own lighthouse, cottage and cove (see {@link dev.adrift.world.FirstLightPiece}). */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> FIRST_LIGHT_PIECE = STRUCTURE_PIECES.register("first_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.FirstLightPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SECOND_LIGHT_PIECE = STRUCTURE_PIECES.register("second_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.SecondLightPiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<dev.adrift.world.DrownedTowerStructure>> DROWNED_TOWER = STRUCTURE_TYPES.register("drowned_tower",
            () -> () -> dev.adrift.world.DrownedTowerStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> DROWNED_TOWER_PIECE = STRUCTURE_PIECES.register("drowned_tower",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.DrownedTowerPiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<dev.adrift.world.RiseStructure>> RISE = STRUCTURE_TYPES.register("rise",
            () -> () -> dev.adrift.world.RiseStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> RISE_PIECE = STRUCTURE_PIECES.register("rise",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.RisePiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<dev.adrift.world.DerelictStructure>> DERELICT = STRUCTURE_TYPES.register("derelict",
            () -> () -> dev.adrift.world.DerelictStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> DERELICT_PIECE = STRUCTURE_PIECES.register("derelict",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.DerelictPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> WRECK_PIECE = STRUCTURE_PIECES.register("wreck",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.WreckPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> THIRD_LIGHT_PIECE = STRUCTURE_PIECES.register("third_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.ThirdLightPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> FOURTH_LIGHT_PIECE = STRUCTURE_PIECES.register("fourth_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.FourthLightPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> FIFTH_LIGHT_PIECE = STRUCTURE_PIECES.register("fifth_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.FifthLightPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SIXTH_LIGHT_PIECE = STRUCTURE_PIECES.register("sixth_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.SixthLightPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SEVENTH_LIGHT_PIECE = STRUCTURE_PIECES.register("seventh_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.SeventhLightPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> EIGHTH_LIGHT_PIECE = STRUCTURE_PIECES.register("eighth_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.EighthLightPiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> NINTH_LIGHT_PIECE = STRUCTURE_PIECES.register("ninth_light",
            () -> (StructurePieceType.ContextlessType) dev.adrift.world.NinthLightPiece::new);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Adrift.MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Adrift.MODID);

    /** The raft's floor: placed straight onto the water, like a lily pad. */
    public static final DeferredBlock<dev.adrift.raft.RaftPlankBlock> RAFT_PLANK = BLOCKS.registerBlock("raft_plank", dev.adrift.raft.RaftPlankBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(1.5F, 3.0F).sound(SoundType.WOOD).ignitedByLava());
    /** The raft's 3x3 heart, which every raft starts as: nothing can break it, the predator included. */
    public static final DeferredBlock<Block> RAFT_CORE = BLOCKS.registerSimpleBlock("raft_core", () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).noLootTable());
    /** A raft plank bolted over with iron (see {@link dev.adrift.raft.RaftPlankBlock}): the eel can't bite through it. Breaks back into its plank and the iron. */
    public static final DeferredBlock<Block> REINFORCED_RAFT_PLANK = BLOCKS.registerSimpleBlock("reinforced_raft_plank", () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.5F, 6.0F).sound(SoundType.WOOD));
    /** Catches the flotsam drifting along the raft's edge (see {@link FlotsamNetBlock}). */
    public static final DeferredBlock<FlotsamNetBlock> FLOTSAM_NET = BLOCKS.registerBlock("flotsam_net", FlotsamNetBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN).strength(0.8F).sound(SoundType.WOOL).noOcclusion().ignitedByLava());
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<FlotsamNetBlockEntity>> FLOTSAM_NET_ENTITY =
            BLOCK_ENTITY_TYPES.register("flotsam_net", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(FlotsamNetBlockEntity::new, FLOTSAM_NET.get()));
    /** What lets the helm steer, and sets how fast (see {@link dev.adrift.raft.SailBlock}). */
    public static final DeferredBlock<dev.adrift.raft.SailBlock> SAIL = BLOCKS.registerBlock("sail", dev.adrift.raft.SailBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(1.0F).sound(SoundType.WOOL).noOcclusion().ignitedByLava());
    // The story's lighthouses (story/, world/Lighthouses): the lamp, the puzzles' pieces, the keeper's vault.
    public static final DeferredBlock<dev.adrift.story.LighthouseLampBlock> LIGHTHOUSE_LAMP = BLOCKS.registerBlock("lighthouse_lamp",
            dev.adrift.story.LighthouseLampBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS).lightLevel(state -> state.getValue(dev.adrift.story.LighthouseLampBlock.LIT) ? 15 : 0));
    public static final DeferredBlock<dev.adrift.story.BrazierBlock> BRAZIER = BLOCKS.registerBlock("brazier", dev.adrift.story.BrazierBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noOcclusion()
                    .lightLevel(state -> state.getValue(dev.adrift.story.BrazierBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<dev.adrift.story.SignalBellBlock> SIGNAL_BELL = BLOCKS.registerBlock("signal_bell", dev.adrift.story.SignalBellBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<dev.adrift.story.KeeperLeverBlock> KEEPER_LEVER = BLOCKS.registerBlock("keeper_lever", dev.adrift.story.KeeperLeverBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noOcclusion());
    /**
     * The puzzles of the Fourth to the Ninth (John's call: each island its own puzzle; see {@link dev.adrift.world.Lighthouses.Kind}):
     * the Fourth's signal lamp, the Fifth's vault key, the Sixth's combination lock, the Seventh's sighting vanes and the
     * Ninth's stepping stones (the Eighth's tithe hangs in Minecraft's item frames). None can be broken.
     */
    public static final DeferredBlock<dev.adrift.story.SignalLampBlock> SIGNAL_LAMP = BLOCKS.registerBlock("signal_lamp", dev.adrift.story.SignalLampBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).noOcclusion()
                    .lightLevel(state -> state.getValue(dev.adrift.story.SignalLampBlock.LIT) ? 15 : 0));
    public static final DeferredItem<Item> VAULT_KEY = ITEMS.registerSimpleItem("vault_key", () -> new Item.Properties().stacksTo(1));
    /** A lighthouse's tower door, locked until its key is turned in it (see {@link dev.adrift.story.KeeperDoorBlock}). */
    public static final DeferredBlock<dev.adrift.story.KeeperDoorBlock> KEEPER_DOOR = BLOCKS.registerBlock("keeper_door", dev.adrift.story.KeeperDoorBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noOcclusion().noLootTable());
    /** A station's generator (the Second's, in the engine house on her quay), which powers her lamp once running again. */
    public static final DeferredBlock<dev.adrift.story.StationGeneratorBlock> STATION_GENERATOR = BLOCKS.registerBlock("station_generator",
            dev.adrift.story.StationGeneratorBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL).noLootTable().lightLevel(state -> state.getValue(dev.adrift.story.StationGeneratorBlock.RUNNING) ? 7 : 0));
    /** The key to a lighthouse's tower door (the First's lies in its flooded boathouse). */
    public static final DeferredItem<Item> TOWER_KEY = ITEMS.registerSimpleItem("tower_key", () -> new Item.Properties().stacksTo(1));
    /** The Fourth's wind charger, on its mast on her ridge, and its blades: lying where the gale threw them, and taken up. */
    public static final DeferredBlock<dev.adrift.story.WindChargerBlock> WIND_CHARGER = BLOCKS.registerBlock("wind_charger",
            dev.adrift.story.WindChargerBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable());
    public static final DeferredBlock<dev.adrift.story.FallenBladeBlock> FALLEN_BLADE = BLOCKS.registerBlock("fallen_blade",
            dev.adrift.story.FallenBladeBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1.0F, 3600000.0F)
                    .sound(SoundType.WOOD).noOcclusion().noLootTable());
    public static final DeferredItem<Item> CHARGER_BLADE = ITEMS.registerSimpleItem("charger_blade", () -> new Item.Properties().stacksTo(3));
    /** The Fifth's rubble, heaped over her tower door, which only a quarry charge's blast clears; and the charges. */
    public static final DeferredBlock<Block> RUBBLE = BLOCKS.registerSimpleBlock("rubble",
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noLootTable());
    public static final DeferredBlock<dev.adrift.story.QuarryChargeBlock> QUARRY_CHARGE = BLOCKS.registerBlock("quarry_charge",
            dev.adrift.story.QuarryChargeBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).instabreak().sound(SoundType.GRASS).noOcclusion());
    public static final DeferredItem<BlockItem> QUARRY_CHARGE_ITEM = ITEMS.registerSimpleBlockItem(QUARRY_CHARGE);
    /** A cask of lamp oil (the Third's, from the Tern's cargo on the reef), which fills an oil lamp's reservoir. */
    public static final DeferredItem<Item> LAMP_OIL = ITEMS.registerSimpleItem("lamp_oil", () -> new Item.Properties().stacksTo(4));
    public static final DeferredBlock<dev.adrift.story.CombinationLockBlock> COMBINATION_LOCK = BLOCKS.registerBlock("combination_lock",
            dev.adrift.story.CombinationLockBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<dev.adrift.story.SightingVaneBlock> SIGHTING_VANE = BLOCKS.registerBlock("sighting_vane", dev.adrift.story.SightingVaneBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1.0F, 3600000.0F).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<dev.adrift.story.SteppingStoneBlock> STEPPING_STONE = BLOCKS.registerBlock("stepping_stone", dev.adrift.story.SteppingStoneBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noOcclusion());
    public static final DeferredBlock<dev.adrift.story.KeeperVaultBlock> KEEPER_VAULT = BLOCKS.registerBlock("keeper_vault", dev.adrift.story.KeeperVaultBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1.0F, 3600000.0F).sound(SoundType.COPPER));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.story.KeeperVaultBlockEntity>> KEEPER_VAULT_ENTITY =
            BLOCK_ENTITY_TYPES.register("keeper_vault", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.story.KeeperVaultBlockEntity::new, KEEPER_VAULT.get()));
    /** Somewhere to sleep at sea (see {@link dev.adrift.survival.HammockBlock}). */
    public static final DeferredBlock<dev.adrift.survival.HammockBlock> HAMMOCK = BLOCKS.registerBlock("hammock", dev.adrift.survival.HammockBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.8F).sound(SoundType.WOOL).noOcclusion().ignitedByLava());
    /** Boils salt water fresh over a fire (see {@link dev.adrift.survival.StillBlock}). */
    public static final DeferredBlock<dev.adrift.survival.StillBlock> STILL = BLOCKS.registerBlock("still", dev.adrift.survival.StillBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0F, 6.0F).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(state -> state.getValue(dev.adrift.survival.StillBlock.LIT) ? 10 : 0));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.survival.StillBlockEntity>> STILL_ENTITY =
            BLOCK_ENTITY_TYPES.register("still", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.survival.StillBlockEntity::new, STILL.get()));
    /** Where a player takes the wheel and steers the raft. */
    public static final DeferredBlock<HelmBlock> HELM = BLOCKS.registerBlock("helm", HelmBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());

    /** Dropped, it holds the raft where it is (see {@link AnchorBlock}). */
    public static final DeferredBlock<AnchorBlock> ANCHOR = BLOCKS.registerBlock("anchor", AnchorBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.HEAVY_CORE).noOcclusion().requiresCorrectToolForDrops());

    // Fresh water: what quenches thirst. The ocean is Minecraft's own water, renamed Salt Water (see DESIGN.md).
    public static final DeferredHolder<FluidType, FluidType> FRESH_WATER_TYPE = FLUID_TYPES.register("fresh_water", () -> new FluidType(
            FluidType.Properties.create()
                    .descriptionId("block.adrift.fresh_water")
                    .fallDistanceModifier(0F)
                    .canExtinguish(true)
                    .canConvertToSource(true)
                    .supportsBoating(true)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH)
                    .canHydrate(true)
                    .isWaterLike(true)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> FRESH_WATER = FLUIDS.register("fresh_water",
            () -> new BaseFlowingFluid.Source(freshWater()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_FRESH_WATER = FLUIDS.register("flowing_fresh_water",
            () -> new BaseFlowingFluid.Flowing(freshWater()));
    public static final DeferredBlock<LiquidBlock> FRESH_WATER_BLOCK = BLOCKS.registerBlock("fresh_water",
            properties -> new LiquidBlock(FRESH_WATER.get(), properties), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WATER));

    /**
     * An ordinary block item: it goes onto the water only by being lashed to the raft (raft/RaftInteraction.lash). Were
     * it placed on water as a lily pad is, a click that missed the raft would leave a plank in the open sea, a solid
     * block the raft could never sail through.
     */
    public static final DeferredItem<BlockItem> RAFT_PLANK_ITEM = ITEMS.registerSimpleBlockItem(RAFT_PLANK);
    public static final DeferredItem<BlockItem> HELM_ITEM = ITEMS.registerSimpleBlockItem(HELM);
    public static final DeferredItem<BlockItem> RAFT_CORE_ITEM = ITEMS.registerSimpleBlockItem(RAFT_CORE);
    public static final DeferredItem<BlockItem> ANCHOR_ITEM = ITEMS.registerSimpleBlockItem(ANCHOR);
    public static final DeferredItem<BucketItem> FRESH_WATER_BUCKET = ITEMS.registerItem("fresh_water_bucket",
            properties -> new BucketItem(FRESH_WATER.get(), properties.craftRemainder(Items.BUCKET).stacksTo(1)));
    /** Seawater in a bottle: drinking it makes thirst worse. Boil it (a furnace, smoker or campfire) for fresh water. */
    public static final DeferredItem<Item> SALT_WATER_BOTTLE = ITEMS.registerItem("salt_water_bottle", properties -> new Item(properties
            .stacksTo(16).component(DataComponents.CONSUMABLE, Consumables.defaultDrink().build()).usingConvertsTo(Items.GLASS_BOTTLE)
            .craftRemainder(Items.GLASS_BOTTLE)));
    /** A driftwood cup: dipped in the sea, drunk from, poured into a still or cauldron, or tipped out (see {@link dev.adrift.survival.CupItem}). */
    public static final DeferredItem<dev.adrift.survival.CupItem> CUP = ITEMS.registerItem("cup",
            properties -> new dev.adrift.survival.CupItem(dev.adrift.survival.CupItem.Water.NONE, properties.stacksTo(16)));
    public static final DeferredItem<dev.adrift.survival.CupItem> SEAWATER_CUP = ITEMS.registerItem("seawater_cup",
            properties -> new dev.adrift.survival.CupItem(dev.adrift.survival.CupItem.Water.SALT, properties.stacksTo(1)
                    .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().build()).usingConvertsTo(CUP.get()).craftRemainder(CUP.get())));
    public static final DeferredItem<dev.adrift.survival.CupItem> FRESH_WATER_CUP = ITEMS.registerItem("fresh_water_cup",
            properties -> new dev.adrift.survival.CupItem(dev.adrift.survival.CupItem.Water.FRESH, properties.stacksTo(1)
                    .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().build()).usingConvertsTo(CUP.get())));
    /** The eel's meat (John's call: killed, it drops a good deal of it), cooked on a campfire as fish is. */
    public static final DeferredItem<Item> RAW_EEL = ITEMS.registerSimpleItem("raw_eel",
            () -> new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build()));
    public static final DeferredItem<Item> COOKED_EEL = ITEMS.registerSimpleItem("cooked_eel",
            () -> new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).build()));
    public static final DeferredItem<KelpBandageItem> KELP_BANDAGE = ITEMS.registerItem("kelp_bandage", KelpBandageItem::new,
            () -> new Item.Properties().stacksTo(16));

    // Flotsam (flotsam/): what drifts past the raft, and the hook to catch it with.
    public static final DeferredItem<Item> DRIFTWOOD = ITEMS.registerSimpleItem("driftwood");
    public static final DeferredItem<Item> PLASTIC = ITEMS.registerSimpleItem("plastic");
    public static final DeferredItem<ScrapItem> SCRAP = ITEMS.registerItem("scrap", ScrapItem::new);
    public static final DeferredItem<BlockItem> REINFORCED_RAFT_PLANK_ITEM = ITEMS.registerSimpleBlockItem(REINFORCED_RAFT_PLANK);
    public static final DeferredItem<BlockItem> FLOTSAM_NET_ITEM = ITEMS.registerSimpleBlockItem(FLOTSAM_NET);
    public static final DeferredItem<BlockItem> STILL_ITEM = ITEMS.registerSimpleBlockItem(STILL);
    /** A copper water tank (seven scrap): over a campfire in the crafting grid, it makes the still. */
    public static final DeferredItem<Item> WATER_TANK = ITEMS.registerSimpleItem("water_tank", () -> new Item.Properties().stacksTo(16));
    public static final DeferredItem<BlockItem> HAMMOCK_ITEM = ITEMS.registerSimpleBlockItem(HAMMOCK);
    public static final DeferredItem<BlockItem> SAIL_ITEM = ITEMS.registerSimpleBlockItem(SAIL);
    /** The square sail of 0.13 to 0.16 (see {@link dev.adrift.raft.SquareSailBlock}): a sail always set; its plan's no longer found. */
    public static final DeferredBlock<dev.adrift.raft.SquareSailBlock> SQUARE_SAIL = BLOCKS.registerBlock("square_sail", dev.adrift.raft.SquareSailBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8F).sound(SoundType.WOOL).noOcclusion().ignitedByLava());
    public static final DeferredItem<BlockItem> SQUARE_SAIL_ITEM = ITEMS.registerSimpleBlockItem(SQUARE_SAIL);
    /** Catches rainwater, fresh (see {@link dev.adrift.survival.RainCatcherBlock}), learned from its plan. */
    public static final DeferredBlock<dev.adrift.survival.RainCatcherBlock> RAIN_CATCHER = BLOCKS.registerBlock("rain_catcher",
            dev.adrift.survival.RainCatcherBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> RAIN_CATCHER_ITEM = ITEMS.registerSimpleBlockItem(RAIN_CATCHER);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.survival.RainCatcherBlockEntity>> RAIN_CATCHER_ENTITY =
            BLOCK_ENTITY_TYPES.register("rain_catcher", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.survival.RainCatcherBlockEntity::new, RAIN_CATCHER.get()));
    /** Salvaged plans: what the voyage turns up teaches what nothing else does (see {@link dev.adrift.story.PlanItem}). */
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_RAIN_CATCHER = ITEMS.registerItem("plan_rain_catcher",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.rain_catcher", "adrift:rain_catcher"));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_SQUARE_SAIL = ITEMS.registerItem("plan_square_sail",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.square_sail", "adrift:square_sail"));
    /** What relights a lighthouse's lamp: each island's puzzle unlocks the next one's (see {@link dev.adrift.story.Lights}). */
    public static final DeferredItem<Item> LAMP_LENS = ITEMS.registerSimpleItem("lamp_lens", () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> LIGHTHOUSE_LAMP_ITEM = ITEMS.registerSimpleBlockItem(LIGHTHOUSE_LAMP);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.story.WindChargerBlockEntity>> WIND_CHARGER_ENTITY =
            BLOCK_ENTITY_TYPES.register("wind_charger", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.story.WindChargerBlockEntity::new, WIND_CHARGER.get()));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.story.LighthouseLampBlockEntity>> LIGHTHOUSE_LAMP_ENTITY =
            BLOCK_ENTITY_TYPES.register("lighthouse_lamp", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.story.LighthouseLampBlockEntity::new, LIGHTHOUSE_LAMP.get()));
    /** A letter in a bottle, now and then afloat: opened, it gives the letter, which says where the next dark light is (see {@link dev.adrift.story.MessageBottleItem}). */
    public static final DeferredItem<dev.adrift.story.MessageBottleItem> MESSAGE_BOTTLE = ITEMS.registerItem("message_bottle",
            dev.adrift.story.MessageBottleItem::new, () -> new Item.Properties().stacksTo(16));
    /** Three dried kelp, twisted: for sailcloth. */
    public static final DeferredItem<Item> KELP_ROPE = ITEMS.registerSimpleItem("kelp_rope");
    /** Plastic sewn with kelp rope: for a sail. */
    public static final DeferredItem<Item> SAILCLOTH = ITEMS.registerSimpleItem("sailcloth");
    /** Raft blocks that take a drink (a bottle) when clicked with one, as a cauldron does, rather than it being drunk. */
    public static final net.minecraft.tags.TagKey<Block> TAKES_BOTTLES = net.minecraft.tags.TagKey.create(Registries.BLOCK, Adrift.id("takes_bottles"));
    /** The raft's frame (its planks), which only a hammer takes apart (John's call). */
    public static final net.minecraft.tags.TagKey<Block> RAFT_FRAME = net.minecraft.tags.TagKey.create(Registries.BLOCK, Adrift.id("raft_frame"));
    /** What the hammer is quick on: the raft's frame, and what an axe is for. */
    public static final net.minecraft.tags.TagKey<Block> MINEABLE_WITH_HAMMER = net.minecraft.tags.TagKey.create(Registries.BLOCK, Adrift.id("mineable/hammer"));
    public static final net.minecraft.world.item.ToolMaterial HAMMER_MATERIAL = new net.minecraft.world.item.ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_WOODEN_TOOL, 160, 6.0F, 1.0F, 10,
            net.minecraft.tags.TagKey.create(Registries.ITEM, Adrift.id("repairs_hammer")));
    /** Takes the raft apart, plank by plank (and works as a stone axe does elsewhere). */
    public static final DeferredItem<dev.adrift.raft.HammerItem> HAMMER = ITEMS.registerItem("hammer", dev.adrift.raft.HammerItem::new,
            () -> new Item.Properties().tool(HAMMER_MATERIAL, MINEABLE_WITH_HAMMER, 3.0F, -3.0F, 0));
    public static final DeferredItem<HookItem> HOOK_ITEM = ITEMS.registerItem("hook", HookItem::new, () -> new Item.Properties().durability(128));
    /** The infuser, learned from its plan in the Fifth Light's vault (see {@link dev.adrift.survival.InfuserBlock}). */
    public static final DeferredBlock<dev.adrift.survival.InfuserBlock> INFUSER = BLOCKS.registerBlock("infuser", dev.adrift.survival.InfuserBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(state -> state.getValue(dev.adrift.survival.InfuserBlock.LIT) ? 9 : 0));
    public static final DeferredItem<BlockItem> INFUSER_ITEM = ITEMS.registerSimpleBlockItem(INFUSER);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.survival.InfuserBlockEntity>> INFUSER_ENTITY =
            BLOCK_ENTITY_TYPES.register("infuser", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.survival.InfuserBlockEntity::new, INFUSER.get()));
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Adrift.MODID);
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<dev.adrift.survival.InfuserMenu>> INFUSER_MENU =
            MENUS.register("infuser", () -> new net.minecraft.world.inventory.MenuType<>(dev.adrift.survival.InfuserMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_INFUSER = ITEMS.registerItem("plan_infuser",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.infuser", "adrift:infuser"));
    // ---------------------------------------------------------------- the ending (John's calls)
    /** Dr. Varga's pass, in the drowned observatory's hall: it opens the lower lab's bulkhead. */
    public static final DeferredItem<Item> OBSERVATORY_PASS = ITEMS.registerSimpleItem("observatory_pass",
            () -> new Item.Properties().stacksTo(1).component(net.minecraft.core.component.DataComponents.LORE, lore("item.adrift.observatory_pass.desc")));
    /** The lower lab's readings: they tune the Fault Resonator to the fault under the Rise. */
    public static final DeferredItem<Item> OBSERVATORY_DATA = ITEMS.registerSimpleItem("observatory_data", () -> new Item.Properties().stacksTo(1)
            .rarity(net.minecraft.world.item.Rarity.RARE).component(net.minecraft.core.component.DataComponents.LORE, lore("item.adrift.observatory_data.desc")));
    /** The Fault Resonator's nine parts, one in each keeper's vault. */
    public static final java.util.List<DeferredItem<Item>> RESONATOR_PARTS = java.util.stream.IntStream.rangeClosed(1, 9).mapToObj(n -> ITEMS.registerSimpleItem("resonator_part_" + n,
            () -> new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON).component(net.minecraft.core.component.DataComponents.LORE,
                    lore("item.adrift.resonator_part.desc", n)))).toList();
    /** The lower lab's bulkhead, in the drowned observatory's hall. */
    public static final DeferredBlock<dev.adrift.story.LabBulkheadBlock> LAB_BULKHEAD = BLOCKS.registerBlock("lab_bulkhead", dev.adrift.story.LabBulkheadBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.NETHERITE_BLOCK).noLootTable());
    /** The Fault Resonator: the nine parts made one, over a campfire; tuned, charged and fired on the Rise, it lifts the sea. */
    public static final DeferredBlock<dev.adrift.story.FaultResonatorBlock> FAULT_RESONATOR = BLOCKS.registerBlock("fault_resonator",
            dev.adrift.story.FaultResonatorBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 1200.0F)
                    .sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(state -> state.getValue(dev.adrift.story.FaultResonatorBlock.CHARGED) ? 13
                            : state.getValue(dev.adrift.story.FaultResonatorBlock.LIT) ? 9 : 0));
    public static final DeferredItem<BlockItem> FAULT_RESONATOR_ITEM = ITEMS.registerSimpleBlockItem(FAULT_RESONATOR,
            () -> new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.story.FaultResonatorBlockEntity>> FAULT_RESONATOR_ENTITY =
            BLOCK_ENTITY_TYPES.register("fault_resonator", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.story.FaultResonatorBlockEntity::new, FAULT_RESONATOR.get()));

    private static net.minecraft.world.item.component.ItemLore lore(String key, Object... args) {
        return new net.minecraft.world.item.component.ItemLore(java.util.List.of(Component.translatable(key, args)
                .withStyle(style -> style.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY))));
    }

    /** Carbon steel, the infuser's first step (coal into iron nuggets): the second step's material (John's calls). */
    public static final DeferredItem<Item> CARBON_STEEL_NUGGET = ITEMS.registerSimpleItem("carbon_steel_nugget");
    /** A carbon steel ingot (the id from when it was carbon alloy): nine nuggets; tools of it never wear out. */
    public static final DeferredItem<Item> CARBON_ALLOY_INGOT = ITEMS.registerSimpleItem("carbon_alloy_ingot");
    public static final DeferredItem<dev.adrift.raft.HammerItem> CARBON_HAMMER = ITEMS.registerItem("carbon_hammer", dev.adrift.raft.HammerItem::new,
            () -> new Item.Properties().tool(HAMMER_MATERIAL, MINEABLE_WITH_HAMMER, 3.0F, -3.0F, 0).component(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE));
    public static final DeferredItem<HookItem> CARBON_HOOK = ITEMS.registerItem("carbon_hook", properties -> new HookItem(properties, 40, 0.8, 2.0, 1.2),
            () -> new Item.Properties().stacksTo(1).component(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE));
    /** The iron hook, learned from its plan (found in wrecks): a longer line, reeled in twice as fast, catching wider. */
    public static final DeferredItem<HookItem> IRON_HOOK = ITEMS.registerItem("iron_hook", properties -> new HookItem(properties, 40, 0.8, 2.0, 1.2),
            () -> new Item.Properties().durability(512));
    /** The fish trap, learned from its plan in the Fourth Light's vault (see {@link dev.adrift.survival.FishTrapBlock}). */
    public static final DeferredBlock<dev.adrift.survival.FishTrapBlock> FISH_TRAP = BLOCKS.registerBlock("fish_trap", dev.adrift.survival.FishTrapBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.8F).sound(SoundType.BAMBOO_WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> FISH_TRAP_ITEM = ITEMS.registerSimpleBlockItem(FISH_TRAP);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.survival.FishTrapBlockEntity>> FISH_TRAP_ENTITY =
            BLOCK_ENTITY_TYPES.register("fish_trap", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.survival.FishTrapBlockEntity::new, FISH_TRAP.get()));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_FISH_TRAP = ITEMS.registerItem("plan_fish_trap",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.fish_trap", "adrift:fish_trap"));
    /** The paddle wheel, learned from its plan in the Fifth Light's vault (see {@link dev.adrift.raft.PaddleWheelBlock}). */
    public static final DeferredBlock<dev.adrift.raft.PaddleWheelBlock> PADDLE_WHEEL = BLOCKS.registerBlock("paddle_wheel", dev.adrift.raft.PaddleWheelBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion()
                    .lightLevel(state -> state.getValue(dev.adrift.raft.PaddleWheelBlock.LIT) ? 7 : 0));
    public static final DeferredItem<BlockItem> PADDLE_WHEEL_ITEM = ITEMS.registerSimpleBlockItem(PADDLE_WHEEL);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.raft.PaddleWheelBlockEntity>> PADDLE_WHEEL_ENTITY =
            BLOCK_ENTITY_TYPES.register("paddle_wheel", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.raft.PaddleWheelBlockEntity::new, PADDLE_WHEEL.get()));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_PADDLE_WHEEL = ITEMS.registerItem("plan_paddle_wheel",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.paddle_wheel", "adrift:paddle_wheel"));
    /** The planter, learned from its plan in the Sixth Light's vault (see {@link dev.adrift.survival.PlanterBlock}). */
    public static final DeferredBlock<dev.adrift.survival.PlanterBlock> PLANTER = BLOCKS.registerBlock("planter", dev.adrift.survival.PlanterBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> PLANTER_ITEM = ITEMS.registerSimpleBlockItem(PLANTER);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.survival.PlanterBlockEntity>> PLANTER_ENTITY =
            BLOCK_ENTITY_TYPES.register("planter", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.survival.PlanterBlockEntity::new, PLANTER.get()));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_PLANTER = ITEMS.registerItem("plan_planter",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.planter", "adrift:planter"));
    /** The warding lantern, learned from its plan in the Seventh Light's vault (see {@link dev.adrift.story.WardLanternBlock}). */
    public static final DeferredBlock<dev.adrift.story.WardLanternBlock> WARD_LANTERN = BLOCKS.registerBlock("ward_lantern", dev.adrift.story.WardLanternBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.LANTERN).noOcclusion()
                    .lightLevel(state -> state.getValue(dev.adrift.story.WardLanternBlock.LIT) ? 15 : 0));
    public static final DeferredItem<BlockItem> WARD_LANTERN_ITEM = ITEMS.registerSimpleBlockItem(WARD_LANTERN);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.story.WardLanternBlockEntity>> WARD_LANTERN_ENTITY =
            BLOCK_ENTITY_TYPES.register("ward_lantern", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.story.WardLanternBlockEntity::new, WARD_LANTERN.get()));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_WARD_LANTERN = ITEMS.registerItem("plan_ward_lantern",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.ward_lantern", "adrift:ward_lantern"));
    /** The diving mask, learned from its plan in the Third Light's vault: worn, a breath lasts three times as long. */
    public static final DeferredItem<Item> DIVING_MASK = ITEMS.registerSimpleItem("diving_mask", () -> new Item.Properties().stacksTo(1).durability(300)
            .component(DataComponents.EQUIPPABLE, net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.HEAD)
                    .setEquipSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON)
                    .setAsset(net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, Adrift.id("diving_mask")))
                    .setCameraOverlay(Adrift.id("misc/diving_mask")).build()));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_DIVING_MASK = ITEMS.registerItem("plan_diving_mask",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "item.adrift.diving_mask", "adrift:diving_mask"));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_IRON_HOOK = ITEMS.registerItem("plan_iron_hook",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "item.adrift.iron_hook", "adrift:iron_hook"));
    /** The chart table: where the next dark light is from the raft (see {@link dev.adrift.story.ChartTableBlock}). */
    public static final DeferredBlock<dev.adrift.story.ChartTableBlock> CHART_TABLE = BLOCKS.registerBlock("chart_table",
            dev.adrift.story.ChartTableBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD));
    public static final DeferredItem<BlockItem> CHART_TABLE_ITEM = ITEMS.registerSimpleBlockItem(CHART_TABLE);
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_CHART_TABLE = ITEMS.registerItem("plan_chart_table",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "block.adrift.chart_table", "adrift:chart_table"));
    /**
     * The radio (John's call: the way to each island found by tuning in a code on a set the player makes, with a battery
     * and aerials): the direction finder, its aerial masts and its brine cells, all from one plan in the First Light's
     * vault (see {@link dev.adrift.story.DirectionFinderBlock}).
     */
    public static final DeferredBlock<dev.adrift.story.DirectionFinderBlock> DIRECTION_FINDER = BLOCKS.registerBlock("direction_finder",
            dev.adrift.story.DirectionFinderBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0F)
                    .sound(SoundType.COPPER).noOcclusion().lightLevel(state -> state.getValue(dev.adrift.story.DirectionFinderBlock.ON) ? 4 : 0));
    public static final DeferredItem<BlockItem> DIRECTION_FINDER_ITEM = ITEMS.registerSimpleBlockItem(DIRECTION_FINDER);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.story.DirectionFinderBlockEntity>> DIRECTION_FINDER_ENTITY =
            BLOCK_ENTITY_TYPES.register("direction_finder", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.story.DirectionFinderBlockEntity::new, DIRECTION_FINDER.get()));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<dev.adrift.story.DirectionFinderMenu>> DIRECTION_FINDER_MENU =
            MENUS.register("direction_finder", () -> new net.minecraft.world.inventory.MenuType<>(dev.adrift.story.DirectionFinderMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    /** The Sixth's combination lock's dials and screen (see {@link dev.adrift.story.CombinationLockBlock}). */
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<dev.adrift.story.CombinationLockBlockEntity>> COMBINATION_LOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("combination_lock", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(dev.adrift.story.CombinationLockBlockEntity::new, COMBINATION_LOCK.get()));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<dev.adrift.story.CombinationLockMenu>> COMBINATION_LOCK_MENU =
            MENUS.register("combination_lock", () -> new net.minecraft.world.inventory.MenuType<>(dev.adrift.story.CombinationLockMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final DeferredBlock<dev.adrift.story.AerialMastBlock> AERIAL_MAST = BLOCKS.registerBlock("aerial_mast",
            dev.adrift.story.AerialMastBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0F)
                    .sound(SoundType.COPPER).noOcclusion());
    public static final DeferredItem<BlockItem> AERIAL_MAST_ITEM = ITEMS.registerSimpleBlockItem(AERIAL_MAST);
    public static final DeferredItem<dev.adrift.story.BrineCellItem> BRINE_CELL = ITEMS.registerItem("brine_cell",
            properties -> new dev.adrift.story.BrineCellItem(properties.durability(dev.adrift.story.BrineCellItem.CHARGE)));
    /** A station's beacon, in each keeper's hut, sending on its frequency (see {@link dev.adrift.story.StationBeaconBlock}). */
    public static final DeferredBlock<dev.adrift.story.StationBeaconBlock> STATION_BEACON = BLOCKS.registerBlock("station_beacon",
            dev.adrift.story.StationBeaconBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL).noOcclusion().lightLevel(state -> 5));
    public static final DeferredItem<dev.adrift.story.PlanItem> PLAN_DIRECTION_FINDER = ITEMS.registerItem("plan_direction_finder",
            properties -> new dev.adrift.story.PlanItem(properties.stacksTo(1), "gui.adrift.radio_set", "adrift:direction_finder",
                    "adrift:aerial_mast", "adrift:brine_cell", "adrift:brine_cell_refill"));

    /** A player's thirst, 0 to {@link Survival#MAX_THIRST}, sent to their client for the thirst bar. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> THIRST = ATTACHMENTS.register("thirst", () -> AttachmentType
            .builder(() -> (float) Survival.MAX_THIRST).serialize(Codec.FLOAT.fieldOf("thirst")).sync(ByteBufCodecs.FLOAT).build());
    /** How far toward losing its next point a player's thirst is, 0 to 1. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> THIRST_DRAIN = ATTACHMENTS.register("thirst_drain", () -> AttachmentType
            .builder(() -> 0.0F).serialize(Codec.FLOAT.fieldOf("drain")).build());
    /** Whether a player has been given the story book (once, on their first join; kept through death). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> GOT_STORY_BOOK = ATTACHMENTS.register("got_story_book", () -> AttachmentType
            .builder(() -> false).serialize(Codec.BOOL.fieldOf("given")).copyOnDeath().build());
    /** Which version of Adrift's list of Minecraft recipes a player has had trimmed to (see {@link dev.adrift.craft.Learned}). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> RECIPES_TRIMMED = ATTACHMENTS.register("recipes_trimmed", () -> AttachmentType
            .builder(() -> 0).serialize(Codec.INT.fieldOf("version")).copyOnDeath().build());
    /** The journal's milestones reached, in order, and how many of them are written in the book (see {@link dev.adrift.story.Journal}). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.List<String>>> JOURNAL_EARNED = ATTACHMENTS.register("journal_earned",
            () -> AttachmentType.<java.util.List<String>>builder(() -> java.util.List.of()).serialize(Codec.STRING.listOf().fieldOf("earned")).copyOnDeath().build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> JOURNAL_WRITTEN = ATTACHMENTS.register("journal_written",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("written")).copyOnDeath().build());
    /** Eaten by the predator (see {@link dev.adrift.predator.Scarback}). Bypasses armour: no armour makes a long swim safe. */
    public static final ResourceKey<DamageType> EATEN = ResourceKey.create(Registries.DAMAGE_TYPE, Adrift.id("eaten"));
    /** Dying of thirst. */
    public static final ResourceKey<DamageType> DEHYDRATION = ResourceKey.create(Registries.DAMAGE_TYPE, Adrift.id("dehydration"));

    /** A raft's ship: the raft as it sails the ocean, drawn from its blocks in the hold. See {@link RaftEntity}. */
    public static final DeferredHolder<EntityType<?>, EntityType<RaftEntity>> RAFT = ENTITIES.registerEntityType("raft",
            RaftEntity::new, MobCategory.MISC, builder -> builder.sized(1.0F, 1.0F).noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(16).updateInterval(1));

    /** A piece of flotsam (see {@link FlotsamEntity}). */
    public static final DeferredHolder<EntityType<?>, EntityType<FlotsamEntity>> FLOTSAM = ENTITIES.registerEntityType("flotsam",
            FlotsamEntity::new, MobCategory.MISC, builder -> builder.sized(0.7F, 0.4F).noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(4));
    /** The thrown hook (see {@link HookEntity}). */
    public static final DeferredHolder<EntityType<?>, EntityType<HookEntity>> HOOK = ENTITIES.registerEntityType("hook",
            HookEntity::new, MobCategory.MISC, builder -> builder.sized(0.25F, 0.25F).noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(1));

    /** The predator (see {@link dev.adrift.predator.Scarback}). Never spawned by the world: {@link dev.adrift.predator.Predator} sends it. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.adrift.predator.Scarback>> SCARBACK = ENTITIES.registerEntityType("scarback",
            dev.adrift.predator.Scarback::new, MobCategory.MONSTER, builder -> builder.sized(1.4F, 0.9F).clientTrackingRange(10));
    /** A small fish of the storms, in schools (see {@link dev.adrift.predator.Gnawfin}). Never spawned by the world: {@link dev.adrift.predator.Predator} sends a school. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.adrift.predator.Gnawfin>> GNAWFIN = ENTITIES.registerEntityType("gnawfin",
            dev.adrift.predator.Gnawfin::new, MobCategory.MONSTER, builder -> builder.sized(0.6F, 0.4F).clientTrackingRange(8));
    /** The epilogue's camera, which the players watch from (see {@link dev.adrift.story.Epilogue}). */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.adrift.story.SceneCamera>> SCENE_CAMERA = ENTITIES.registerEntityType("scene_camera",
            dev.adrift.story.SceneCamera::new, MobCategory.MISC, builder -> builder.sized(0.1F, 0.1F).eyeHeight(dev.adrift.story.SceneCamera.EYE)
                    .clientTrackingRange(32).updateInterval(1).noSave().noSummon());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.adrift"))
            .icon(() -> HELM_ITEM.get().getDefaultInstance())
            .displayItems((params, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModRegistry() {}

    private static BaseFlowingFluid.Properties freshWater() {
        return new BaseFlowingFluid.Properties(FRESH_WATER_TYPE, FRESH_WATER, FLOWING_FRESH_WATER).block(FRESH_WATER_BLOCK).bucket(FRESH_WATER_BUCKET);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        BLOCK_ENTITY_TYPES.register(modBus);
        modBus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) -> {
            event.put(SCARBACK.get(), dev.adrift.predator.Scarback.createAttributes().build());
            event.put(GNAWFIN.get(), dev.adrift.predator.Gnawfin.createAttributes().build());
        });
        TABS.register(modBus);
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        ATTACHMENTS.register(modBus);
        BIOME_MODIFIERS.register(modBus);
        LOOT_MODIFIERS.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        MENUS.register(modBus);
        STRUCTURE_PIECES.register(modBus);
    }
}
