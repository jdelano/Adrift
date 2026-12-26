package dev.adrift.survival;

import dev.adrift.Adrift;
import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.RaftEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Sleeping in a {@link HammockBlock}, on a raft or ashore. A hammock on the raft is really in the hold, and a sleeper is
 * pinned to where they lie, so: the click is taken up after it (once the player's back in the world, not the hold), the
 * same checks as a bed's are made (night, no monsters near: the predator circling counts), and then the player lies down
 * where the hammock is in the world. While they sleep, Minecraft's "is the bed still there?" is answered yes
 * ({@link CanContinueSleepingEvent}), and where they lie follows the drifting raft. On waking they're put back on the
 * hammock. Sleep does what it does in a bed: the night passes once everyone sleeps, and it heals fully (see Survival).
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Hammock {
    /** Where each hammock sleeper's hammock is: on a raft (its frame), or a block in the world. */
    private record Rest(@Nullable RaftEntity ship, BlockPos local, BlockPos inWorld) {}

    private record Ask(ServerPlayer player, boolean inHold, BlockPos pos) {}

    private static final List<Ask> ASKED = new ArrayList<>();
    private static final Map<UUID, Rest> RESTING = new HashMap<>();

    private Hammock() {}

    /** A player clicked a hammock; taken up at the end of the tick. */
    static void ask(ServerPlayer player, Level level, BlockPos pos) {
        ASKED.add(new Ask(player, level.dimension() == Hold.HOLD, pos.immutable()));
    }

    /** Whether a player is asleep in a hammock. */
    public static boolean resting(ServerPlayer player) {
        return RESTING.containsKey(player.getUUID()) && player.isSleeping();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (Ask ask : new ArrayList<>(ASKED)) lieDown(ask);
        ASKED.clear();
        for (var entry : new ArrayList<>(RESTING.entrySet())) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            Rest rest = entry.getValue();
            if (player == null) {
                RESTING.remove(entry.getKey());
                continue;
            }
            if (!player.isSleeping()) {
                // Awake: back onto the hammock (on the raft, where it's drifted to).
                RESTING.remove(entry.getKey());
                Vec3 at = rest.ship() == null ? Vec3.atBottomCenterOf(rest.inWorld()).add(0, 0.6, 0)
                        : rest.ship().localToWorld(new Vec3(rest.local().getX(), rest.local().getY() + 0.6, rest.local().getZ()));
                player.teleportTo(player.level(), at.x, at.y, at.z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);
                continue;
            }
            if (rest.ship() != null) {
                if (rest.ship().isRemoved()) {
                    player.stopSleepInBed(true, true);
                    continue;
                }
                // Where they lie follows the raft.
                BlockPos bed = BlockPos.containing(rest.ship().localToWorld(new Vec3(rest.local().getX(), rest.local().getY() + 0.3, rest.local().getZ())));
                if (!player.getSleepingPos().map(bed::equals).orElse(false)) {
                    player.setSleepingPos(bed);
                    player.setPos(bed.getX() + 0.5, bed.getY() + 0.6875, bed.getZ() + 0.5);
                }
            }
        }
    }

    private static void lieDown(Ask ask) {
        ServerPlayer player = ask.player();
        if (player.isRemoved() || player.isSleeping() || !player.isAlive()) return;
        ServerLevel level = player.level();
        RaftEntity ship = null;
        BlockPos local = ask.pos(), inWorld = ask.pos();
        if (ask.inHold()) {
            ship = RaftWorld.get(level.getServer()).shipFor(ask.pos());
            if (ship == null || ship.level() != level) return;
            local = ask.pos().subtract(ship.origin());
            inWorld = BlockPos.containing(ship.localToWorld(new Vec3(local.getX(), local.getY() + 0.3, local.getZ())));
        }
        BedRule rule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, Vec3.atCenterOf(inWorld));
        if (!rule.canSleep(level)) {
            Component message = rule.asProblem().message();
            if (message != null) player.sendOverlayMessage(message);
            return;
        }
        if (!player.isCreative()) {
            Vec3 middle = Vec3.atBottomCenterOf(inWorld);
            boolean danger = !level.getEntitiesOfClass(Monster.class, new AABB(middle, middle).inflate(8, 5, 8),
                    monster -> monster.isPreventingPlayerRest(level, player)).isEmpty();
            if (danger) {
                player.sendOverlayMessage(Component.translatable("block.minecraft.bed.not_safe"));
                return;
            }
        }
        RESTING.put(player.getUUID(), new Rest(ship, local, inWorld));
        player.startSleeping(inWorld);
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        player.awardStat(Stats.SLEEP_IN_BED);
        level.updateSleepingPlayerList();
    }

    /**
     * There's no bed where a hammock sleeper lies (a raft's hammock is in the hold): let them sleep on, while it's still a
     * time for sleeping (Minecraft asks the same way about the morning, with the same answer, so that's checked here).
     */
    @SubscribeEvent
    public static void onContinueSleeping(CanContinueSleepingEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && RESTING.containsKey(player.getUUID()) && event.getProblem() != null
                && player.level().environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, player.position()).canSleep(player.level())) {
            event.setContinueSleeping(true);
        }
    }
}
