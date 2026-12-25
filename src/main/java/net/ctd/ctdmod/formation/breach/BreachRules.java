package net.ctd.ctdmod.formation.breach;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;

/**
 * The numbers of breaching, in {@code data/ctdmod/ctdmod/formation_breach/default.json}. The prices are shares of the
 * most Qi a player can hold.
 *
 * @param levels          for each power of a formation
 * @param elements        the runes to remember in the middle of the seal
 * @param mistakes        the last one is a failure
 * @param mastery         how much wider the openings are, for each level the player has over the formation
 * @param protection      what a formation protecting others gets
 * @param probeQi         price of looking for the eye
 * @param failureQi       Qi lost by a failure
 * @param repairQi        price for the owner to end it at once
 * @param breachedSeconds how long the formation then stops
 * @param reach           the player stays within this many blocks
 */
public record BreachRules(Map<FormationLevel, BreachDifficulty> levels, List<ResourceKey<FormationRune>> elements,
        int mistakes, float mastery, Protection protection, float probeQi, float failureQi, float repairQi,
        int breachedSeconds, float reach) {
    /** A ring more for some linked formations, and time for it. */
    public record Protection(int linkedPerRing, int maxRings, int secondsPerRing) {
        static final Codec<Protection> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("linked_per_ring").forGetter(Protection::linkedPerRing),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_rings").forGetter(Protection::maxRings),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("seconds_per_ring").forGetter(Protection::secondsPerRing)
        ).apply(instance, Protection::new));
    }

    private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

    public static final Codec<BreachRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FormationLevel.perLevelCodec(BreachDifficulty.CODEC).fieldOf("levels").forGetter(BreachRules::levels),
            ExtraCodecs.nonEmptyList(FormationRune.KEY_CODEC.listOf()).fieldOf("elements")
                    .forGetter(BreachRules::elements),
            ExtraCodecs.POSITIVE_INT.fieldOf("mistakes").forGetter(BreachRules::mistakes),
            SHARE.fieldOf("mastery").forGetter(BreachRules::mastery),
            Protection.CODEC.fieldOf("protection").forGetter(BreachRules::protection),
            SHARE.fieldOf("probe_qi").forGetter(BreachRules::probeQi),
            SHARE.fieldOf("failure_qi").forGetter(BreachRules::failureQi),
            SHARE.fieldOf("repair_qi").forGetter(BreachRules::repairQi),
            ExtraCodecs.POSITIVE_INT.fieldOf("breached_seconds").forGetter(BreachRules::breachedSeconds),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(BreachRules::reach)
    ).apply(instance, BreachRules::new));

    private static final ResourceKey<BreachRules> DEFAULT = ResourceKey.create(CTDRegistries.FORMATION_BREACH,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "default"));

    /** Also known on the client. */
    public static BreachRules of(Level level) {
        return of(level.registryAccess());
    }

    public static BreachRules of(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.FORMATION_BREACH).getOrThrow(DEFAULT);
    }

    public int breachedTicks() {
        return breachedSeconds * SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * How hard a formation is for a player.
     *
     * @param linked how many formations it protects
     */
    BreachDifficulty difficulty(FormationLevel power, FormationLevel ofPlayer, int linked) {
        int moreRings = Math.min(linked / protection.linkedPerRing(), protection.maxRings());
        return levels.get(power).widened(1 + mastery * (ofPlayer.ordinal() - power.ordinal()))
                .reinforced(moreRings, moreRings * protection.secondsPerRing());
    }
}
