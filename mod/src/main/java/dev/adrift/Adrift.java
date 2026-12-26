package dev.adrift;

import com.mojang.logging.LogUtils;
import dev.adrift.hold.RaftWorld;
import dev.adrift.compat.Tombstone;
import dev.adrift.raft.RaftCommands;
import dev.adrift.raft.RaftGraves;
import dev.adrift.raft.RaftEvents;
import dev.adrift.raft.RaftNet;
import dev.adrift.registry.ModRegistry;
import dev.adrift.survival.Survival;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** The companion mod for the Adrift modpack (see DESIGN.md at the repository's root). */
@Mod(Adrift.MODID)
public final class Adrift {
    public static final String MODID = "adrift";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Adrift(IEventBus modBus, ModContainer container) {
        ModRegistry.register(modBus);
        RaftWorld.register(modBus, NeoForge.EVENT_BUS);
        RaftNet.register(modBus);
        RaftEvents.register(NeoForge.EVENT_BUS);
        Survival.register(modBus, NeoForge.EVENT_BUS);
        Tombstone.register(NeoForge.EVENT_BUS);
        RaftGraves.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(RaftCommands::register);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
