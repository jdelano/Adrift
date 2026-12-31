package dev.adrift.world;

import dev.adrift.Adrift;
import dev.adrift.hold.Hold;
import dev.adrift.registry.ModRegistry;
import java.util.Set;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * A calm sea (John's call): nothing lives in the water but the eel, and no hostile mob walks the islands, even at
 * night; thirst, hunger and the eel are danger enough. In the ocean world (the overworld) and the hold, every monster,
 * and every creature of the water (fish, squid, dolphins, turtles, axolotls), is refused however the world would make
 * it: spawning naturally, with a structure (a sunken village), from a spawner, as reinforcements or a patrol, or by
 * changing into one (a zombie into a drowned). Ones already in a world from an older Adrift are gone when their chunk
 * loads, unless named. The Scarback and the storms' gnawfins aren't touched (they're sent by {@code predator/Predator}), nor anything made by a
 * command, a spawn egg or a bucket.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Calm {
    private static final Set<MobCategory> REFUSED = Set.of(MobCategory.MONSTER, MobCategory.WATER_CREATURE, MobCategory.WATER_AMBIENT,
            MobCategory.UNDERGROUND_WATER_CREATURE, MobCategory.AXOLOTLS);
    /** How a mob can still come into the world: someone made it on purpose. */
    private static final Set<EntitySpawnReason> ON_PURPOSE = Set.of(EntitySpawnReason.COMMAND, EntitySpawnReason.SPAWN_ITEM_USE,
            EntitySpawnReason.BUCKET, EntitySpawnReason.DISPENSER, EntitySpawnReason.BREEDING);

    private Calm() {}

    /** Whether the world refuses a kind of mob in the ocean world. */
    public static boolean refused(EntityType<?> type) {
        if (type == ModRegistry.SCARBACK.get() || type == ModRegistry.GNAWFIN.get()) return false;
        return REFUSED.contains(type.getCategory()) || type == EntityType.TURTLE;
    }

    private static boolean calm(LevelAccessor level) {
        if (!(level instanceof net.minecraft.world.level.ServerLevelAccessor server)) return false;
        var key = server.getLevel().dimension();
        return key == Level.OVERWORLD || key == Hold.HOLD;
    }

    @SubscribeEvent
    public static void onPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (calm(event.getLevel()) && refused(event.getEntityType()) && !ON_PURPOSE.contains(event.getSpawnType())) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (calm(event.getLevel()) && refused(event.getEntity().getType()) && !ON_PURPOSE.contains(event.getSpawnType())) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof Mob mob && calm(event.getLevel()) && refused(mob.getType())
                && !mob.isPersistenceRequired() && !mob.hasCustomName()) {
            event.setCanceled(true);
        }
    }
}
