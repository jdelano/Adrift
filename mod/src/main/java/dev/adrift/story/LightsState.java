package dev.adrift.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.adrift.Adrift;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Which of the nine lights burn again, and whose puzzles are solved (saved with the world), see {@link Lights}; and the
 * ending: whether the Fault Resonator has been fired (the sea gone down: {@link Epilogue}), and how many times the epilogue
 * has been shown (each showing is built afresh, further along its own dimension).
 */
public final class LightsState extends SavedData {
    private static final Codec<LightsState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("lit").forGetter(state -> state.lit),
            Codec.INT.fieldOf("solved").forGetter(state -> state.solved),
            Codec.BOOL.optionalFieldOf("ended", false).forGetter(state -> state.ended),
            Codec.INT.optionalFieldOf("scenes", 0).forGetter(state -> state.scenes)
    ).apply(instance, LightsState::new));
    private static final SavedDataType<LightsState> TYPE = new SavedDataType<>(Adrift.id("lights"), LightsState::new, CODEC);

    private int lit;
    private int solved;
    private boolean ended;
    private int scenes;

    private LightsState() {
        this(0, 0, false, 0);
    }

    private LightsState(int lit, int solved, boolean ended, int scenes) {
        this.lit = lit;
        this.solved = solved;
        this.ended = ended;
        this.scenes = scenes;
    }

    /** Whether the resonator has been fired: the story's ending has come. */
    public boolean ended() {
        return ended;
    }

    void end() {
        ended = true;
        setDirty();
    }

    /** The next showing of the epilogue: its number, counting from 0. */
    int nextScene() {
        setDirty();
        return scenes++;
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

    /** For the in-game test: which lights burn, as bits, and those set at once (all nine, the road as it is at the end). */
    public int litMask() {
        return lit;
    }

    public void setLitForTest(int mask) {
        lit = mask;
        setDirty();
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
