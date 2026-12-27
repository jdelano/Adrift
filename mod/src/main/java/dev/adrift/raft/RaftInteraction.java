package dev.adrift.raft;

import dev.adrift.hold.Hold;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * What players do to a raft's blocks, done to the real blocks in the hold: using them (opening a furnace, placing a
 * block against one), lashing new planks on at the waterline, and breaking them. Each checks the player can reach the
 * block where it is on the ocean.
 *
 * <p>The game's own code does the work, pointed at the hold: the player is in the hold for the moment (so a block
 * placed goes there, and a block broken there drops its items there, which then wash up on the raft, see RaftEvents),
 * and turned into the raft's frame, so a block placed faces the way the player faces on the deck.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = dev.adrift.Adrift.MODID)
public final class RaftInteraction {
    /** How far beyond their normal reach players can still get at a raft's block (the ship moves between ticks). */
    private static final double SLACK = 1.5;

    private RaftInteraction() {}

    private static ServerLevel hold(ServerPlayer player) {
        return player.level().getServer().getLevel(Hold.HOLD);
    }

    private static boolean reaches(ServerPlayer player, RaftEntity ship, BlockPos local) {
        if (ship.level() != player.level()) return false;
        Vec3 at = ship.localToWorld(new Vec3(local.getX(), local.getY() + 0.5, local.getZ()));
        double range = player.blockInteractionRange() + SLACK;
        return at.distanceToSqr(player.getEyePosition()) < range * range;
    }

    /**
     * Runs {@code action} with the player in the hold for the moment (the game builds what an item does from the
     * player's own level) and turned into the raft's frame, then puts them back.
     */
    private static <T> T inHold(ServerPlayer player, RaftEntity ship, java.util.function.Supplier<T> action) {
        ServerLevel was = player.level();
        float yaw = player.getYRot();
        player.setServerLevel(hold(player));
        player.setYRot(yaw - ship.getYRot());
        try {
            return action.get();
        } finally {
            player.setYRot(yaw);
            player.setServerLevel(was);
        }
    }

    /** Right-clicking a face of one of the raft's blocks. If the block (and the item on it) does nothing, the item is used as usual. */
    public static void use(ServerPlayer player, RaftEntity ship, BlockPos local, Direction face, Vec3 hit, InteractionHand hand) {
        if (!reaches(player, ship, local) || ship.blockAt(local).isAir()) return;
        ServerLevel hold = hold(player);
        BlockPos origin = ship.origin();
        BlockHitResult target = new BlockHitResult(new Vec3(origin.getX() + hit.x, origin.getY() + hit.y, origin.getZ() + hit.z), face, origin.offset(local), false);
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof BlockItem && placesOnSomeone(ship, local, face, hold)) return;
        InteractionResult result = inHold(player, ship, () -> player.gameMode.useItemOn(player, hold, stack, hand, target));
        dev.adrift.Adrift.LOGGER.debug("{} used {} on raft block {} ({}): {}", player.getPlainTextName(), stack, local, ship.blockAt(local), result);
        if (result instanceof InteractionResult.Success success && success.swingSource() == InteractionResult.SwingSource.SERVER) {
            player.swing(hand, true);
        } else if (!result.consumesAction() && !(stack.getItem() instanceof BlockItem) && !(stack.getItem() instanceof BucketItem)) {
            // As Minecraft does when a click on a block does nothing: the item's own use (food, a bow, a thrown pearl),
            // at sea. Not a block's or a bucket's: either would act on the sea under the raft (a plank or a lily pad
            // left there, lava turning it to stone), which would stop the raft for good.
            player.gameMode.useItem(player, player.level(), stack, hand);
        }
    }

    /** Whether a raft's floor block has something standing on it (so it can't be taken out from under it). */
    public static boolean loaded(RaftEntity ship, BlockPos local) {
        return local.getY() == 0 && ship.blockAt(local).is(dev.adrift.registry.ModRegistry.RAFT_FRAME) && !ship.blockAt(local.above()).isAir();
    }

    /**
     * Building on a raft (John's call: no building out over the sea, where the eel can't get at it): a block above the
     * floor needs the raft's floor under it, and on the water itself only what's lashed on goes (planks, nets, traps).
     */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onPlace(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel hold) || hold.dimension() != dev.adrift.hold.Hold.HOLD) return;
        RaftEntity ship = dev.adrift.hold.RaftWorld.get(hold.getServer()).shipFor(event.getPos());
        if (ship == null) return;
        BlockPos local = event.getPos().subtract(ship.origin());
        BlockState placed = event.getPlacedBlock();
        boolean ok = local.getY() == 0 ? placed.is(dev.adrift.registry.ModRegistry.RAFT_FRAME) || placed.is(dev.adrift.registry.ModRegistry.FLOTSAM_NET.get())
                || placed.is(dev.adrift.registry.ModRegistry.FISH_TRAP.get())
                : local.getY() < 0 || ship.blockAt(new BlockPos(local.getX(), 0, local.getZ())).is(dev.adrift.registry.ModRegistry.RAFT_FRAME)
                || ship.blockAt(new BlockPos(local.getX(), 0, local.getZ())).is(dev.adrift.registry.ModRegistry.RAFT_CORE.get());
        if (!ok) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.needs_deck"));
            }
        }
    }

    /** What can be lashed onto the water beside a raft: a raft plank, or a flotsam net (to catch what drifts along the edge). */
    public static boolean lashable(ItemStack stack) {
        return stack.is(ModRegistry.RAFT_PLANK_ITEM.get()) || stack.is(ModRegistry.REINFORCED_RAFT_PLANK_ITEM.get()) || stack.is(ModRegistry.FLOTSAM_NET_ITEM.get())
                || stack.is(ModRegistry.FISH_TRAP_ITEM.get());
    }

    /**
     * Lashing a raft plank (or a flotsam net) onto the water beside the raft: it joins the raft at its waterline, next to a
     * block already there.
     */
    public static void lash(ServerPlayer player, RaftEntity ship, BlockPos local, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!lashable(stack) || !(stack.getItem() instanceof BlockItem item) || local.getY() != 0 || !ship.blockAt(local).isAir()) return;
        if (!reaches(player, ship, local)) return;
        boolean beside = false;
        for (Direction side : Direction.Plane.HORIZONTAL) beside |= !ship.blockAt(local.relative(side)).isAir();
        if (!beside) return;
        ServerLevel hold = hold(player);
        BlockPos at = ship.origin().offset(local);
        if (!Hold.inRegion(ship.origin(), at) || !hold.getBlockState(at).canBeReplaced()) return;
        BlockState plank = item.getBlock().defaultBlockState();
        hold.setBlock(at, plank, Block.UPDATE_ALL);
        hold.playSound(null, at, plank.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        if (!player.hasInfiniteMaterials()) stack.shrink(1);
        player.swing(hand, true);
    }

    /** Breaking one of the raft's blocks (the client times it, as for any block). The core can't be broken. */
    /**
     * Whether a block placed by clicking this face of a raft block would go where someone stands on the raft. Minecraft
     * won't place a block into anyone, but a raft's blocks are placed in the hold, where nobody is, so it's checked here
     * against the players on the ship (a block placed into a player would drop them through the deck into the sea).
     */
    private static boolean placesOnSomeone(RaftEntity ship, BlockPos local, Direction face, ServerLevel hold) {
        BlockPos at = hold.getBlockState(ship.origin().offset(local)).canBeReplaced() ? local : local.relative(face);
        AABB block = new AABB(at.getX() - 0.5, at.getY(), at.getZ() - 0.5, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        for (Player someone : ship.level().getEntitiesOfClass(Player.class, ship.cullingBox().inflate(2), p -> !p.isSpectator())) {
            Vec3 feet = ship.worldToLocal(someone.position());
            double half = someone.getBbWidth() / 2;
            if (block.intersects(new AABB(feet.x - half, feet.y, feet.z - half, feet.x + half, feet.y + someone.getBbHeight(), feet.z + half))) return true;
        }
        return false;
    }

    public static void breakBlock(ServerPlayer player, RaftEntity ship, BlockPos local) {
        if (!reaches(player, ship, local)) return;
        ServerLevel hold = hold(player);
        BlockPos at = ship.origin().offset(local);
        BlockState state = hold.getBlockState(at);
        if (state.isAir() || state.getDestroySpeed(hold, at) < 0) return;
        // The raft's frame comes apart only with a hammer (John's call).
        if (state.is(dev.adrift.registry.ModRegistry.RAFT_FRAME) && !player.getMainHandItem().is(dev.adrift.registry.ModRegistry.HAMMER.get())
                && !player.isCreative()) return;
        // A plank of the floor with something on it stays until that's taken off (nothing's left standing over the sea).
        if (loaded(ship, local)) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.plank_loaded"));
            return;
        }
        inHold(player, ship, () -> player.gameMode.destroyBlock(at));
        if (!hold.getBlockState(at).isAir()) hold.playSound(null, at, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.5F, 1.0F);
    }
}
