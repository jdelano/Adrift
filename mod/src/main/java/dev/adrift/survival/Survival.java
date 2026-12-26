package dev.adrift.survival;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.adrift.registry.ModRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCauldronInteractionEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Staying alive at sea: thirst, hunger and healing (DESIGN.md, "Surviving").
 *
 * <ul>
 *     <li><b>Thirst</b> runs from 20 down to 0, a point every {@link #THIRST_TICKS} ticks (faster sprinting or swimming).
 *     At 0 it hurts, as starving does. The ocean is salt water (Minecraft's water, renamed): a bottle filled from it
 *     holds salt water, which makes thirst worse. Fresh water (the {@code adrift:fresh_water} fluid, rain in a cauldron,
 *     or salt water boiled in a furnace, smoker or campfire) fills Minecraft's water bottle, which quenches it.</li>
 *     <li><b>Hunger</b> runs down faster than in Minecraft, though not as fast as in other raft games: a steady
 *     {@link #HUNGER_EXHAUSTION} a tick on top of Minecraft's own.</li>
 *     <li><b>Healing</b> doesn't come from a full stomach (the world's natural health regeneration is off, see
 *     RaftWorld): health comes back on its own, a point every {@link #REGEN_TICKS} ticks, while hunger and thirst are
 *     both above a third; a {@link KelpBandageItem} heals three hearts; and a night's sleep heals fully.</li>
 * </ul>
 */
public final class Survival {
    public static final int MAX_THIRST = 20;
    /** Ticks per point of thirst lost (45 seconds: a full bar lasts 15 minutes, three quarters of a day). */
    public static final int THIRST_TICKS = 900;
    /** What a bottle of fresh water quenches, and what one of salt water costs. */
    public static final float FRESH_DRINK = 6;
    public static final float SALT_DRINK = -3;
    /** Hunger's extra exhaustion each tick (Minecraft's 4 exhaustion is a point of hunger: about a point a minute). */
    public static final float HUNGER_EXHAUSTION = 0.0035F;
    /** Ticks between each point of health regained, while fed and watered (half a heart every 30 seconds). */
    public static final int REGEN_TICKS = 600;
    /** Hunger and thirst must both be above this for health to come back. */
    public static final int WELL_FED = 6;
    /** Ticks between each point of damage from thirst at 0, as from starving. */
    private static final int PARCHED_TICKS = 80;

    private Survival() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(Survival::onCauldronInteractions);
        gameBus.addListener(Survival::onPlayerTick);
        gameBus.addListener(Survival::onUseFinish);
        gameBus.addListener(Survival::onRightClickItem);
        gameBus.addListener(Survival::onSleepFinished);
        gameBus.addListener(Survival::onRegisterCommands);
    }

    public static float thirst(Player player) {
        return player.getData(ModRegistry.THIRST);
    }

    public static void setThirst(Player player, float thirst) {
        float clamped = Math.max(0, Math.min(MAX_THIRST, thirst));
        if (clamped != thirst(player)) player.setData(ModRegistry.THIRST, clamped);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isCreative() || player.isSpectator()) return;
        ServerLevel level = player.level();
        float thirst = thirst(player);
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            // As Minecraft refills hunger in peaceful, so thirst.
            if (player.tickCount % 20 == 0 && thirst < MAX_THIRST) setThirst(player, thirst + 1);
        } else {
            float drain = player.getData(ModRegistry.THIRST_DRAIN) + (player.isSprinting() || player.isSwimming() ? 1.5F : 1.0F) / THIRST_TICKS;
            if (drain >= 1) {
                drain -= 1;
                setThirst(player, thirst - 1);
            }
            player.setData(ModRegistry.THIRST_DRAIN, drain);
            player.getFoodData().addExhaustion(HUNGER_EXHAUSTION);
            if (thirst <= 0 && player.tickCount % PARCHED_TICKS == 0) {
                // Down to half health on easy, half a heart on normal, death on hard: as starving.
                float health = player.getHealth();
                Difficulty difficulty = level.getDifficulty();
                if (health > 10 || difficulty == Difficulty.HARD || health > 1 && difficulty == Difficulty.NORMAL) {
                    player.hurtServer(level, player.damageSources().source(ModRegistry.DEHYDRATION), 1);
                }
            }
        }
        if (player.tickCount % REGEN_TICKS == 0 && player.isHurt() && player.getFoodData().getFoodLevel() > WELL_FED && thirst(player) > WELL_FED) {
            player.heal(1);
        }
    }

    /** Drinking: fresh water (Minecraft's water bottle) quenches thirst, salt water makes it worse. */
    private static void onUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack drunk = event.getItem();
        if (drunk.is(ModRegistry.SALT_WATER_BOTTLE.get()) || drunk.is(ModRegistry.SEAWATER_CUP.get())) {
            setThirst(player, thirst(player) + SALT_DRINK);
        } else if (drunk.is(Items.POTION) && drunk.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)
                || drunk.is(ModRegistry.FRESH_WATER_CUP.get())) {
            setThirst(player, thirst(player) + FRESH_DRINK);
        }
    }

    /** A glass bottle dipped in the sea fills with salt water, not Minecraft's water bottle (which is fresh water). */
    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.GLASS_BOTTLE)) return;
        Player player = event.getEntity();
        Level level = event.getLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        if (!level.getFluidState(pos).is(Fluids.WATER)) return;
        if (!level.isClientSide()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, new ItemStack(ModRegistry.SALT_WATER_BOTTLE.get())));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /**
     * A cauldron holds fresh water (it bottles Minecraft's water bottle, which is fresh), so salt water won't go in one:
     * rain fills it, or a bucket or bottle of fresh water, and a bucket dipped in it comes out fresh.
     */
    private static void onCauldronInteractions(RegisterCauldronInteractionEvent.Interaction event) {
        event.registerToAll(Items.WATER_BUCKET, (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.adrift.salt_cauldron"));
            return InteractionResult.FAIL;
        });
        event.registerToAll(ModRegistry.FRESH_WATER_BUCKET.get(), CauldronInteractions::fillWaterInteraction);
        // Cups: fresh water pours in and is dipped out, a cupful a level, as a bottle's; seawater won't go in.
        event.registerToAll(ModRegistry.SEAWATER_CUP.get(), (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.adrift.salt_cauldron"));
            return InteractionResult.FAIL;
        });
        event.register(Identifier.withDefaultNamespace("empty"), ModRegistry.FRESH_WATER_CUP.get(), (state, level, pos, player, hand, stack) ->
                pourCup(level, pos, player, hand, stack, net.minecraft.world.level.block.Blocks.WATER_CAULDRON.defaultBlockState()));
        event.register(Identifier.withDefaultNamespace("water"), ModRegistry.FRESH_WATER_CUP.get(), (state, level, pos, player, hand, stack) ->
                state.getValue(LayeredCauldronBlock.LEVEL) >= 3 ? InteractionResult.TRY_WITH_EMPTY_HAND
                        : pourCup(level, pos, player, hand, stack, state.cycle(LayeredCauldronBlock.LEVEL)));
        event.register(Identifier.withDefaultNamespace("water"), ModRegistry.CUP.get(), (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, CupItem.filled(CupItem.Water.FRESH)));
                LayeredCauldronBlock.lowerFillLevel(state, level, pos);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
            }
            return InteractionResult.SUCCESS;
        });
        event.register(Identifier.withDefaultNamespace("water"), Items.BUCKET, (state, level, pos, player, hand, stack) -> CauldronInteractions.fillBucket(
                state, level, pos, player, hand, stack, new ItemStack(ModRegistry.FRESH_WATER_BUCKET.get()),
                s -> s.getValue(LayeredCauldronBlock.LEVEL) == 3, SoundEvents.BUCKET_FILL));
    }

    /** A cup of fresh water poured into a cauldron: it rises to {@code to}, and the cup is empty. */
    private static InteractionResult pourCup(Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, ItemStack stack,
                                             net.minecraft.world.level.block.state.BlockState to) {
        if (!level.isClientSide()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, CupItem.filled(CupItem.Water.NONE)));
            level.setBlockAndUpdate(pos, to);
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
            level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Sleeping through the night heals fully. */
    private static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSleeping()) player.heal(player.getMaxHealth());
        }
    }

    /** /adrift thirst [value]: shows (or, for operators, sets) your health, hunger and thirst. */
    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("adrift").then(Commands.literal("thirst")
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    context.getSource().sendSuccess(() -> Component.literal(String.format("health %.1f, hunger %d (saturation %.1f), thirst %.0f",
                            player.getHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel(), thirst(player))), false);
                    return 1;
                })
                .then(Commands.argument("value", IntegerArgumentType.integer(0, MAX_THIRST)).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            setThirst(player, IntegerArgumentType.getInteger(context, "value"));
                            context.getSource().sendSuccess(() -> Component.literal("thirst " + thirst(player)), false);
                            return 1;
                        }))));
    }
}
