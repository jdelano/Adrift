package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.story.StoryProgress;
import dev.adrift.world.Lighthouses;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** What this game knows of the road (see {@code story/StoryProgress.Road}): which lights burn, and where the Rise is. */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class RoadClient {
    private static int lit, riseX, riseZ;
    private static boolean known;

    private RoadClient() {}

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(StoryProgress.Road.TYPE, (road, context) -> {
            lit = road.lit();
            riseX = road.riseX();
            riseZ = road.riseZ();
            known = true;
        });
    }

    /** Whether all nine lights burn (the beams then all point at the Rise). */
    public static boolean allLit() {
        return known && lit == (1 << Lighthouses.COUNT) - 1;
    }

    public static int litCount() {
        return Integer.bitCount(lit);
    }

    public static int riseX() {
        return riseX;
    }

    public static int riseZ() {
        return riseZ;
    }
}
