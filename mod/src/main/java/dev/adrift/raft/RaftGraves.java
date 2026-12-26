package dev.adrift.raft;

import dev.adrift.compat.Tombstone;
import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.mixin.EntityAccessor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * A player's grave goes on the raft, where they respawn (John's call). Corail Tombstone makes the grave as it handles
 * the death drops (at LOW priority), next to {@code player.level()} and {@code player.blockPosition()}; just before
 * that, this puts the dead player in the hold, standing on a free spot on the raft's deck, and just after, puts them
 * back. Only the level and the block position are swapped, as raft clicks swap the level: moving the player there
 * properly would make the ocean's world stop and start tracking them. Tombstone then places the grave on the deck,
 * keeps it there (it puts back any grave something removes), and gives the things back when its owner right-clicks it.
 */
public final class RaftGraves {
    /** Spots on the core, nearest first; its middle, where players respawn, is left clear. */
    private static final List<BlockPos> CORE = List.of(new BlockPos(-1, 1, -1), new BlockPos(1, 1, -1), new BlockPos(-1, 1, 1),
            new BlockPos(1, 1, 1), new BlockPos(-1, 1, 0), new BlockPos(1, 1, 0), new BlockPos(0, 1, -1), new BlockPos(0, 1, 1));
    private static final Map<ServerPlayer, Swap> SWAPPED = new HashMap<>();
    /** Players being swapped, whose messages naming the hold are held back (mixin.ServerPlayerMixin). */
    private static final ThreadLocal<ServerPlayer> QUIET = new ThreadLocal<>();

    private record Swap(ServerLevel level, BlockPos blockPos, BlockPos grave) {}

    private RaftGraves() {}

    public static void register(IEventBus gameBus) {
        if (!Tombstone.loaded()) return;
        gameBus.addListener(EventPriority.NORMAL, false, LivingDropsEvent.class, RaftGraves::before);
        gameBus.addListener(EventPriority.LOWEST, true, LivingDropsEvent.class, RaftGraves::after);
    }

    /** Whether a message to this player is Tombstone naming the hold's coordinates, which mean nothing to them. */
    public static boolean hushed(ServerPlayer player, Component message) {
        return QUIET.get() == player && message.getString().contains(Hold.HOLD.identifier().toString());
    }

    private static void before(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.level();
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) return;
        RaftEntity ship = RaftWorld.get(level.getServer()).firstShip();
        if (ship == null || !ship.ready()) return;
        ServerLevel hold = level.getServer().getLevel(Hold.HOLD);
        if (hold == null) return;
        Optional<BlockPos> spot = spot(ship, hold);
        if (spot.isEmpty()) return;
        SWAPPED.put(player, new Swap(level, player.blockPosition(), spot.get()));
        QUIET.set(player);
        player.setServerLevel(hold);
        ((EntityAccessor) player).adrift$setBlockPosition(spot.get());
    }

    private static void after(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Swap swap = SWAPPED.remove(player);
        if (swap == null) return;
        QUIET.remove();
        player.setServerLevel(swap.level());
        ((EntityAccessor) player).adrift$setBlockPosition(swap.blockPos());
        ServerLevel hold = swap.level().getServer().getLevel(Hold.HOLD);
        if (hold != null && isGrave(hold.getBlockState(swap.grave()))) {
            player.sendSystemMessage(Component.translatable("message.adrift.grave_on_raft"));
        }
    }

    /** A free spot on the raft's deck for a grave: on the core if there's room, else the nearest anywhere on the raft. */
    static Optional<BlockPos> spot(RaftEntity ship, ServerLevel hold) {
        BlockPos origin = ship.origin();
        for (BlockPos local : CORE) {
            if (free(hold, origin.offset(local))) return Optional.of(origin.offset(local));
        }
        return ship.grid().keySet().stream().map(BlockPos::above)
                .filter(local -> !local.equals(new BlockPos(0, 1, 0)))
                .sorted((a, b) -> Double.compare(a.distSqr(BlockPos.ZERO), b.distSqr(BlockPos.ZERO)))
                .map(origin::offset).filter(pos -> free(hold, pos)).findFirst();
    }

    private static boolean free(ServerLevel hold, BlockPos pos) {
        return hold.getBlockState(pos).isAir() && hold.getBlockState(pos.above()).isAir()
                && hold.getBlockState(pos.below()).isFaceSturdy(hold, pos.below(), Direction.UP);
    }

    public static boolean isGrave(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(Tombstone.MODID);
    }
}
