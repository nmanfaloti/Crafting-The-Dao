package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.mojang.serialization.DataResult;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** What is built in the worlds of the heads of the sects, by the name the data gives, and which one each fight has. */
public final class Places {
    /** Something to fight on. */
    public interface Place {
        /** @param middle where the feet of whoever stands in its middle are */
        void build(ServerLevel level, BlockPos middle);

        /** Takes away what others left there, before a new fight. */
        void tidy(ServerLevel level, BlockPos middle);
    }

    /** @param degrees from the north to the east @param far from the middle, and {@code high} over its ground, in blocks @param size of what stands there */
    public record Stand(int degrees, int far, int high, float size) {
    }

    private static final Map<String, Place> ALL = Map.of(PlumPeak.KEY, new PlumPeak(), BambooGrove.KEY, new BambooGrove(), GoldenTemple.KEY, new GoldenTemple(), InkLake.KEY, new InkLake(), SunsetField.KEY, new SunsetField(), PoisonGarden.KEY, new PoisonGarden(), StarTerrace.KEY, new StarTerrace(), AzurePalace.KEY, new AzurePalace(), MoonTide.KEY, new MoonTide(), BlackThrone.KEY, new BlackThrone());
    /** Where the great swords stand around the court of the Namgung: the server builds a rock under each, and the clients draw it. */
    public static final List<Stand> AZURE_SWORDS = List.of(new Stand(48, 62, -9, 6.5f), new Stand(70, 52, -4, 4.5f), new Stand(96, 68, -12, 8), new Stand(124, 54, -6, 5),
            new Stand(152, 64, -10, 7), new Stand(186, 56, -5, 5.5f), new Stand(214, 68, -13, 8), new Stand(242, 53, -5, 4.5f), new Stand(268, 64, -9, 7), new Stand(306, 58, -7, 6));
    /** From one to the next, in blocks: nobody sees the others. */
    private static final int APART = 1024;
    private static final int HIGH = 100;
    /** How far from the middle someone still belongs to a place, in blocks. */
    private static final double BELONGS = 128;
    private static final int MOST = 1024;

    private Places() {
    }

    static DataResult<String> check(String name) {
        return ALL.containsKey(name) ? DataResult.success(name) : DataResult.error(() -> "Unknown place: " + name);
    }

    static Vec3 middle(int number) {
        return new Vec3(number * APART + 0.5, HIGH, 0.5);
    }

    private static ChunkPos chunk(int number) {
        return new ChunkPos(BlockPos.containing(middle(number)));
    }

    /** One for a new fight, that stays loaded until {@link #free}: built already, unless nobody ever fought there. */
    static int take(ServerLevel level, String name) {
        int number = IntStream.range(0, MOST).filter(one -> isFree(level, one)).findFirst().orElseThrow();
        ChunkPos chunk = chunk(number);
        level.setChunkForced(chunk.x, chunk.z, true);
        BlockPos middle = BlockPos.containing(middle(number));
        if (level.getBlockState(middle.below()).isAir()) {
            ALL.get(name).build(level, middle);
        } else {
            ALL.get(name).tidy(level, middle);
        }
        return number;
    }

    private static boolean isFree(ServerLevel level, int number) {
        return !level.getForcedChunks().contains(chunk(number).toLong()) && level.players().stream().noneMatch(player -> player.position().closerThan(middle(number), BELONGS));
    }

    static void free(ServerLevel level, int number) {
        ChunkPos chunk = chunk(number);
        level.setChunkForced(chunk.x, chunk.z, false);
    }

    /** The middle of the place that someone is in. */
    public static Vec3 near(Vec3 at) {
        return middle((int) Math.round((at.x - 0.5) / APART));
    }
}
