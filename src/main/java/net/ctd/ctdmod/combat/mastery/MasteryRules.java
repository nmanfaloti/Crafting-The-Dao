package net.ctd.ctdmod.combat.mastery;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * The numbers of the mastery of every style, from {@code data/ctdmod/ctdmod/combat_mastery/default.json}.
 *
 * @param levels    points each level asks for; one that is not there asks for none
 * @param deeds     points each {@link Deed} gives, by name
 * @param repeated  share of them for one that was already done lately, among the last {@code remembers}
 * @param mostPerFoe points the same enemy gives at most, besides their defeat
 * @param dummiesTo the level that those who do not fight back can lead to
 * @param rest      share of its rest that the technique still takes from {@link MasteryLevel#ADEPT} on
 */
public record MasteryRules(Map<MasteryLevel, Integer> levels, Map<String, Integer> deeds, float repeated, int remembers, int mostPerFoe, MasteryLevel dummiesTo, float rest) {
    private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

    public static final Codec<MasteryRules> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.unboundedMap(MasteryLevel.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("levels").forGetter(MasteryRules::levels),
            Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT).fieldOf("deeds").forGetter(MasteryRules::deeds),
            SHARE.fieldOf("repeated").forGetter(MasteryRules::repeated),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("remembers").forGetter(MasteryRules::remembers),
            ExtraCodecs.POSITIVE_INT.fieldOf("most_per_foe").forGetter(MasteryRules::mostPerFoe),
            MasteryLevel.CODEC.fieldOf("dummies_to").forGetter(MasteryRules::dummiesTo),
            SHARE.fieldOf("rest").forGetter(MasteryRules::rest)).apply(in, MasteryRules::new));

    private static final ResourceKey<MasteryRules> DEFAULT = ResourceKey.create(CTDRegistries.COMBAT_MASTERY, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "default"));

    /** Also known on the client. */
    public static MasteryRules of(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.COMBAT_MASTERY).getOrThrow(DEFAULT);
    }

    public int asks(MasteryLevel level) {
        return levels.getOrDefault(level, 0);
    }

    public int worth(String deed) {
        return deeds.getOrDefault(deed, 0);
    }
}
