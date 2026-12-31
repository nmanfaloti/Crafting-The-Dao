package net.ctd.ctdmod.village.murim.talk.site;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;


import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * Looks for the {@link Site}s around a village, a little at a time: the game would do it all at once, and stop meanwhile. Only the land is
 * looked at here; the world itself tells whether something begins there, beside its other work.
 */
public final class SiteSearch {
    /** How long it works each time. */
    private static final long BUDGET = TimeUnit.MILLISECONDS.toNanos(2);
    /** Of each kind of structure, how many are enough. */
    private static final int EACH = 3;
    /** After so many disappointments, there is nothing more to hope for. */
    private static final int LONGEST = 250;
    /** Asked for at the same time. */
    private static final int TOGETHER = 6;
    private static final int SEA = 64;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("ctdmod_site", Comparator.comparingLong(ChunkPos::toLong));
    private static final int CLOSE = ChunkLevel.byStatus(FullChunkStatus.FULL) - ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS);

    private record Candidate(ChunkPos at, List<Holder<Structure>> structures) {
    }

    private record Asked(Candidate what, CompletableFuture<ChunkResult<ChunkAccess>> answer) {
    }

    private final Deque<Candidate> left = new ArrayDeque<>();
    private final Map<Structure, Integer> counts = new HashMap<>();
    private final List<Site> found = new ArrayList<>();
    private int asked;
    private final List<Asked> now = new ArrayList<>();

    /** @param village its first chunk: it does not tell of itself */
    public SiteSearch(ServerLevel level, long village, BlockPos from, int reach) {
        var state = level.getChunkSource().getGeneratorState();
        List<Candidate> all = new ArrayList<>();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            List<Holder<Structure>> told = set.value().structures().stream().map(StructureSet.StructureSelectionEntry::structure).filter(structure -> structure.is(Site.TOLD)).toList();
            if (!told.isEmpty() && set.value().placement() instanceof RandomSpreadStructurePlacement spread) {
                int chunks = reach / 16;
                ChunkPos middle = new ChunkPos(from);
                for (int x = middle.x - chunks; x <= middle.x + chunks + spread.spacing(); x += spread.spacing()) {
                    for (int z = middle.z - chunks; z <= middle.z + chunks + spread.spacing(); z += spread.spacing()) {
                        ChunkPos at = spread.getPotentialStructureChunk(state.getLevelSeed(), x, z);
                        if (at.toLong() != village && far(at, from) <= (double) reach * reach) {
                            all.add(new Candidate(at, told));
                        }
                    }
                }
            }
        }
        all.stream().sorted(Comparator.comparingDouble(candidate -> far(candidate.at(), from))).forEach(left::add);
    }

    private static double far(ChunkPos at, BlockPos from) {
        double x = at.getMiddleBlockX() - from.getX();
        double z = at.getMiddleBlockZ() - from.getZ();
        return x * x + z * z;
    }

    /** @return what there is, once everything was looked at */
    public Optional<List<Site>> go(ServerLevel level) {
        now.removeIf(one -> {
            if (one.answer().isDone()) {
                one.answer().join().ifSuccess(chunk -> look(level, chunk));
                level.getChunkSource().removeRegionTicket(TICKET, one.what().at(), CLOSE, one.what().at());
            }
            return one.answer().isDone();
        });
        long start = System.nanoTime();
        while (!left.isEmpty() && asked < LONGEST && now.size() < TOGETHER && System.nanoTime() - start < BUDGET) {
            Candidate next = left.poll();
            Holder<Biome> biome = level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(next.at().getMiddleBlockX()), QuartPos.fromBlock(SEA),
                    QuartPos.fromBlock(next.at().getMiddleBlockZ()), level.getChunkSource().randomState().sampler());
            if (next.structures().stream().anyMatch(structure -> counts.getOrDefault(structure.value(), 0) < EACH && structure.value().biomes().contains(biome))) {
                ask(level, next);
            }
        }
        return now.isEmpty() && (left.isEmpty() || asked >= LONGEST) ? Optional.of(List.copyOf(found)) : Optional.empty();
    }

    /** From another thread, so that this one does not wait for it. */
    private void ask(ServerLevel level, Candidate what) {
        var chunks = level.getChunkSource();
        asked++;
        chunks.addRegionTicket(TICKET, what.at(), CLOSE, what.at());
        now.add(new Asked(what, CompletableFuture.supplyAsync(() -> chunks.getChunkFuture(what.at().x, what.at().z, ChunkStatus.STRUCTURE_STARTS, true), Util.backgroundExecutor()).thenCompose(Function.identity())));
    }

    private void look(ServerLevel level, ChunkAccess chunk) {
        var names = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        chunk.getAllStarts().forEach((structure, start) -> {
            if (start.isValid() && names.wrapAsHolder(structure).is(Site.TOLD) && counts.merge(structure, 1, Integer::sum) <= EACH) {
                found.add(new Site(names.getKey(structure), start.getBoundingBox().getCenter(), chunk.getPos().toLong()));
            }
        });
    }
}
