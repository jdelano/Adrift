package dev.adrift.test;

import dev.adrift.Adrift;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * For the in-game test (see RaftTestDriver): with ADRIFT_MAKE_WORLD set, a dedicated server stops as soon as it has
 * made its world, so the world can be copied into the client's saves. Does nothing otherwise.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class TestWorld {
    private TestWorld() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (System.getenv("ADRIFT_MAKE_WORLD") == null) return;
        Adrift.LOGGER.info("[adrift-test] world made, stopping");
        event.getServer().halt(false);
    }
}
