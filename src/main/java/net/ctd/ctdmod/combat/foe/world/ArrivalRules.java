package net.ctd.ctdmod.combat.foe.world;

import java.util.Arrays;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.Odds;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * How often cultivators are met in the wild, from {@code data/ctdmod/ctdmod/cultivator_arrivals/default.json}. Distances are in blocks, times in ticks.
 *
 * @param every    time between two draws, each with this {@code chance} for each player
 * @param nearest  how close to the player they come at least, and {@code farthest} at most
 * @param most     how many there may be within {@code around} of a player
 * @param skills   how often each skill comes, by the best mastery the player has of a style
 * @param leaves   when they go away
 */
public record ArrivalRules(int every, float chance, int nearest, int farthest, int most, int around, Map<MasteryLevel, Map<DuelSkill, Integer>> skills, Leaves leaves) {

    /**
     * @param beyond how far from every player they are alone, and {@code alone} how long they stay so
     * @param idle   how long they stay without a fight, if nobody sees them go
     */
    public record Leaves(int beyond, int alone, int idle) {
        static final Codec<Leaves> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("beyond").forGetter(Leaves::beyond),
                ExtraCodecs.POSITIVE_INT.fieldOf("alone").forGetter(Leaves::alone),
                ExtraCodecs.POSITIVE_INT.fieldOf("idle").forGetter(Leaves::idle)).apply(in, Leaves::new));
    }

    public static final Codec<ArrivalRules> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(ArrivalRules::every),
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(ArrivalRules::chance),
            ExtraCodecs.POSITIVE_INT.fieldOf("nearest").forGetter(ArrivalRules::nearest),
            ExtraCodecs.POSITIVE_INT.fieldOf("farthest").forGetter(ArrivalRules::farthest),
            ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(ArrivalRules::most),
            ExtraCodecs.POSITIVE_INT.fieldOf("around").forGetter(ArrivalRules::around),
            Codec.unboundedMap(MasteryLevel.CODEC, Codec.unboundedMap(DuelSkill.CODEC, ExtraCodecs.NON_NEGATIVE_INT)).fieldOf("skills").forGetter(ArrivalRules::skills),
            Leaves.CODEC.fieldOf("leaves").forGetter(ArrivalRules::leaves)).apply(in, ArrivalRules::new));

    private static final ResourceKey<ArrivalRules> DEFAULT = ResourceKey.create(CTDRegistries.CULTIVATOR_ARRIVALS, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "default"));

    public static ArrivalRules of(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.CULTIVATOR_ARRIVALS).getOrThrow(DEFAULT);
    }

    /** Whom someone with this mastery meets. @param draw from 0 to 1, excluded */
    public DuelSkill skill(MasteryLevel best, float draw) {
        Map<DuelSkill, Integer> often = skills.get(best);
        return often == null ? DuelSkill.DISCIPLE : Odds.pick(Arrays.asList(DuelSkill.values()), skill -> often.getOrDefault(skill, 0), draw);
    }
}
