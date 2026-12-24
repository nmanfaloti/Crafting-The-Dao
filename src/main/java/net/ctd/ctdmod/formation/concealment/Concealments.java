package net.ctd.ctdmod.formation.concealment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The running concealments, and what they hide from each player. Only used on the thread of the server. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Concealments {
    private static final Map<ResourceKey<Level>, Concealments> RUNNING = new HashMap<>();

    private final List<Concealment> all = new ArrayList<>();
    private final SeenChunks chunks;

    private Concealments(ServerLevel level) {
        chunks = new SeenChunks(level);
    }

    static void add(ServerLevel level, Concealment concealment) {
        RUNNING.computeIfAbsent(level.dimension(), dimension -> new Concealments(level)).all.add(concealment);
    }

    static void remove(ServerLevel level, Concealment concealment) {
        Concealments here = RUNNING.get(level.dimension());
        if (here != null) {
            here.all.remove(concealment);
            here.chunks.clear();
            if (here.all.isEmpty()) {
                RUNNING.remove(level.dimension());
            }
        }
    }

    /** To call when a concealment hides something else than before. */
    static void refresh(ServerLevel level) {
        RUNNING.get(level.dimension()).chunks.clear();
    }

    /** Whether nothing is hidden anywhere, to answer fast. */
    public static boolean isEmpty() {
        return RUNNING.isEmpty();
    }

    /** The concealments of a dimension. */
    static List<Concealment> in(Level level) {
        Concealments here = RUNNING.get(level.dimension());
        return here == null ? List.of() : here.all;
    }

    /** Those that hide their zone from a player. */
    static List<Concealment> hidingFrom(ServerPlayer player) {
        // Asked for each message: most of the time there is nothing to hide
        List<Concealment> hiding = List.of();
        for (Concealment concealment : in(player.level())) {
            if (concealment.hidesFrom(player)) {
                hiding = hiding.isEmpty() ? new ArrayList<>() : hiding;
                hiding.add(concealment);
            }
        }
        return hiding;
    }

    public static boolean hides(ServerPlayer player, BlockPos pos) {
        return !isEmpty() && hidingFrom(player).stream().anyMatch(one -> one.zone().contains(pos));
    }

    /** Whether some of a place is hidden from a player, who may be in another dimension. */
    public static boolean hides(ServerPlayer player, Level level, AABB place) {
        return in(level).stream().anyMatch(one -> one.zone().box().intersects(place) && one.hidesFrom(player));
    }

    public static boolean hides(ServerPlayer player, Entity entity) {
        return !isEmpty() && player != entity
                && hidingFrom(player).stream().anyMatch(one -> one.zone().contains(entity.position()));
    }

    /** A chunk as a player sees it. */
    public static LevelChunk seenBy(ServerPlayer player, LevelChunk chunk) {
        List<Concealment> hiding = isEmpty() ? List.of() : hidingFrom(player);
        return hiding.isEmpty() ? chunk : RUNNING.get(player.level().dimension()).chunks.get(chunk, hiding);
    }

    public static void onBlockChanged(ServerLevel level, BlockPos pos) {
        Concealments here = RUNNING.get(level.dimension());
        if (here != null) {
            here.chunks.forget(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
            here.all.forEach(concealment -> concealment.onBlockChanged(pos));
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RUNNING.clear();
    }
}
