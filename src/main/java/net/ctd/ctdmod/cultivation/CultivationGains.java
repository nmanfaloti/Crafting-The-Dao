package net.ctd.ctdmod.cultivation;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * What a body gains as its cultivation rises, in {@code data/ctdmod/ctdmod/cultivation_gains/default.json}.
 *
 * @param gains    one for each attribute
 * @param recovery how wounds close by themselves
 * @param flight   how one flies without anything
 */
public record CultivationGains(List<Gain> gains, Recovery recovery, Flight flight) {
    /**
     * @param name   as players read it
     * @param realms what is gained in all at the beginning of each realm, from the first one
     */
    public record Gain(Component name, Holder<Attribute> attribute, AttributeModifier.Operation operation, List<Double> realms) {
        private static final int REALMS = CultivationTier.values().length;

        static final Codec<Gain> CODEC = RecordCodecBuilder.create(in -> in.group(
                ComponentSerialization.CODEC.fieldOf("name").forGetter(Gain::name),
                Attribute.CODEC.fieldOf("attribute").forGetter(Gain::attribute),
                AttributeModifier.Operation.CODEC.fieldOf("operation").forGetter(Gain::operation),
                Codec.DOUBLE.listOf().validate(realms -> realms.size() == REALMS ? DataResult.success(realms)
                        : DataResult.error(() -> "one number for each of the " + REALMS + " realms, not " + realms.size())).fieldOf("realms").forGetter(Gain::realms)
        ).apply(in, Gain::new));

        /** What is gained at this step (1 to 56): the steps of a realm share out what the next one brings, those of the last go on as before. */
        public double at(int step) {
            int realm = CultivationTier.getTierIndexFromSublevel(step) - 1;
            int from = Math.min(realm, REALMS - 2);
            double within = (CultivationTier.getPalierIndexFromSublevel(step) - 1) / (double) CultivationSettings.PALIERS_PER_TIER;
            return realms.get(realm) + within * (realms.get(from + 1) - realms.get(from));
        }
    }

    /**
     * @param realm from which it begins
     * @param share of the whole life, each second
     * @param calm  ticks without giving nor taking a blow before it does
     */
    public record Recovery(int realm, float share, int calm) {
        static final Codec<Recovery> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("realm").forGetter(Recovery::realm),
                Codec.floatRange(0, 1).fieldOf("share").forGetter(Recovery::share),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("calm").forGetter(Recovery::calm)
        ).apply(in, Recovery::new));
    }

    /**
     * @param realm     from which one does
     * @param eachRealm what each realm above adds to the speed of creative mode, as a share of it
     */
    public record Flight(int realm, float eachRealm) {
        static final Codec<Flight> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("realm").forGetter(Flight::realm),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("each_realm").forGetter(Flight::eachRealm)
        ).apply(in, Flight::new));
    }

    public static final Codec<CultivationGains> CODEC = RecordCodecBuilder.create(in -> in.group(
            Gain.CODEC.listOf().fieldOf("gains").forGetter(CultivationGains::gains),
            Recovery.CODEC.fieldOf("recovery").forGetter(CultivationGains::recovery),
            Flight.CODEC.fieldOf("flight").forGetter(CultivationGains::flight)
    ).apply(in, CultivationGains::new));

    private static final ResourceKey<CultivationGains> DEFAULT = ResourceKey.create(CTDRegistries.CULTIVATION_GAINS,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "default"));

    /** Also known on the client. */
    public static CultivationGains of(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.CULTIVATION_GAINS).getOrThrow(DEFAULT);
    }

    /** The first step of a realm. */
    public static int firstStep(int realm) {
        return (Mth.clamp(realm, 1, Gain.REALMS) - 1) * CultivationSettings.PALIERS_PER_TIER + 1;
    }
}
