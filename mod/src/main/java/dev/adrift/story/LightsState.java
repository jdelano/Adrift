package dev.adrift.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.adrift.Adrift;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Which of the nine lights burn again, and whose puzzles are solved (saved with the world). See {@link Lights}. */
public final class LightsState extends SavedData {
    private static final Codec<LightsState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("lit").forGetter(state -> state.lit),
            Codec.INT.fieldOf("solved").forGetter(state -> state.solved)
    ).apply(instance, LightsState::new));
    private static final SavedDataType<LightsState> TYPE = new SavedDataType<>(Adrift.id("lights"), LightsState::new, CODEC);

    private int lit;
    private int solved;

    private LightsState() {
        this(0, 0);
    }

    private LightsState(int lit, int solved) {
        this.lit = lit;
        this.solved = solved;
    }

    public static LightsState get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean lit(int n) {
        return (lit >> n & 1) == 1;
    }

    public boolean solved(int n) {
        return (solved >> n & 1) == 1;
    }

    public int litCount() {
        return Integer.bitCount(lit);
    }

    void light(int n) {
        lit |= 1 << n;
        setDirty();
    }

    void solve(int n) {
        solved |= 1 << n;
        setDirty();
    }
}
