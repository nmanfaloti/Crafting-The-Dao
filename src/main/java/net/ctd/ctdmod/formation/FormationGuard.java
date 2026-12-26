package net.ctd.ctdmod.formation;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Knows the blocks of a dimension that the running formations protect: their centre, their corners, the runes added to
 * them, and the block under each. Both sides know them, so that a client breaks them as slowly as the server.
 * Formations add and remove themselves, also while they wait for energy.
 */
public final class FormationGuard {
    /** The blocks a formation can be made of. */
    private static final TagKey<Block> PARTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_parts"));
    private static final Map<FormationLevel, Integer> BREAK_SECONDS = Map.of(
            FormationLevel.NOVICE, 5,
            FormationLevel.INTERMEDIATE, 10,
            FormationLevel.ADVANCED, 20,
            FormationLevel.GRANDMASTER, 40);

    private final Map<ActiveFormation, FormationShape> shapes = new HashMap<>();
    /** The formations that can have a part at a position. */
    private final Map<BlockPos, Set<ActiveFormation>> byPlace = new HashMap<>();

    /** How long a player who does not own a formation of this power takes to break one of its blocks. */
    public static int breakSeconds(FormationLevel power) {
        return BREAK_SECONDS.get(power);
    }

    private static FormationGuard of(Level level) {
        return level.getData(CTDAttachments.FORMATION_GUARD);
    }

    /** Protects the blocks of a running formation. Does nothing if it is already so. */
    static void add(ActiveFormation formation) {
        FormationGuard guard = of(formation.level());
        FormationShape shape = formation.shape();
        if (!shape.equals(guard.shapes.get(formation))) {
            remove(formation);
            guard.shapes.put(formation, shape);
            placesOf(shape).forEach(
                    place -> guard.byPlace.computeIfAbsent(place, key -> new LinkedHashSet<>()).add(formation));
        }
    }

    static void remove(ActiveFormation formation) {
        FormationGuard guard = of(formation.level());
        FormationShape shape = guard.shapes.remove(formation);
        if (shape != null) {
            placesOf(shape).forEach(place -> guard.byPlace.computeIfPresent(place, (key, formations) -> {
                formations.remove(formation);
                return formations.isEmpty() ? null : formations;
            }));
        }
    }

    private static Stream<BlockPos> placesOf(FormationShape shape) {
        return Stream.of(List.of(shape.core()), shape.corners(), shape.runeSlots()).flatMap(List::stream);
    }

    /** The running formations of a dimension, on both sides. */
    public static Set<ActiveFormation> in(Level level) {
        return Collections.unmodifiableSet(of(level).shapes.keySet());
    }

    /** The running formations that have a place for one of their blocks at a position. */
    static Set<ActiveFormation> withPartAt(Level level, BlockPos pos) {
        return of(level).byPlace.getOrDefault(pos, Set.of());
    }

    private static boolean isPart(BlockState state) {
        return state.is(PARTS);
    }

    /** The formations protecting a block, because it is a part of them or carries one. */
    public static Set<ActiveFormation> protecting(BlockGetter world, BlockPos pos) {
        // While the world is generated, nothing is protected
        if (!(world instanceof Level level)) {
            return Set.of();
        }
        Map<BlockPos, Set<ActiveFormation>> places = of(level).byPlace;
        if (places.isEmpty()) {
            return Set.of();
        }
        Set<ActiveFormation> own = places.get(pos);
        if (own != null && isPart(level.getBlockState(pos))) {
            return own;
        }
        Set<ActiveFormation> carried = places.get(pos.above());
        return carried != null && isPart(level.getBlockState(pos.above())) ? carried : Set.of();
    }

    public static boolean isProtected(BlockGetter level, BlockPos pos) {
        return !protecting(level, pos).isEmpty();
    }

    /**
     * How much of a block a player breaks in a tick. No tool helps against a formation, but each of its owners breaks
     * it as usual.
     *
     * @param normal without the formations
     */
    public static float slowDown(BlockGetter level, BlockPos pos, Player player, float normal) {
        Set<ActiveFormation> formations = protecting(level, pos);
        if (normal <= 0 || formations.isEmpty()
                || formations.stream().anyMatch(formation -> formation.canBeUsedBy(player))) {
            return normal;
        }
        int seconds = formations.stream().mapToInt(formation -> breakSeconds(formation.powerLevel())).max()
                .orElseThrow();
        float slow = 1f / (seconds * SharedConstants.TICKS_PER_SECOND);
        return isPart(level.getBlockState(pos)) ? slow : Math.min(normal, slow);
    }
}
