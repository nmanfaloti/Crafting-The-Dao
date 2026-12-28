package net.ctd.ctdmod.data;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Calcul des gains de Qi.
 * <p>
 * Le Qi max est multiplié à chaque palier : un gain fixe rendrait vite la progression impossible. Les gains sont
 * donc définis par la <b>durée de méditation</b> voulue pour franchir un palier, qui augmente avec le royaume.
 */
public final class GainQi {

    /** Biomes « purs », où la méditation est plus rapide. */
    public static final TagKey<Biome> BIOMES_PURS =
        TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "pure_qi"));

    /** Là où il est le plus dense. */
    public static final TagKey<Biome> BIOMES_DENSES =
        TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "dense_qi"));
    /** Là où il est corrompu : il vient vite, mais il empoisonne. */
    public static final TagKey<Biome> BIOMES_CORROMPUS =
        TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "corrupted_qi"));

    private GainQi() {
    }

    /** Multiplicateur de ce biome : le plus fort de ceux qu'il a. */
    public static float duLieu(Holder<Biome> biome) {
        return biome.is(BIOMES_CORROMPUS) ? CultivationSettings.CORRUPTED_BIOME_MULTIPLIER
            : biome.is(BIOMES_DENSES) ? CultivationSettings.DENSE_BIOME_MULTIPLIER
            : biome.is(BIOMES_PURS) ? CultivationSettings.PURE_BIOME_MULTIPLIER : 1;
    }

    /** Durée de méditation, en ticks et sans bonus, pour franchir un palier du royaume donné (1..14). */
    public static double ticksParPalier(int royaume) {
        return CultivationSettings.MEDITATION_TICKS_PER_PALIER
            * Math.pow(CultivationSettings.MEDITATION_TIME_GROWTH_PER_TIER, royaume - 1);
    }

    /**
     * Qi gagné par une durée de méditation, sans bonus de lieu.
     *
     * @param data  état actuel du joueur
     * @param ticks durée de méditation équivalente
     */
    public static float pourDuree(CultivationData data, double ticks) {
        // Le Qi est conservé au passage de palier : seul l'écart avec le palier précédent reste à remplir.
        double aRemplir = data.level() <= 1
            ? data.maxQi()
            : data.maxQi() * (1 - 1 / CultivationSettings.QI_MAX_GROWTH_FACTOR);
        return (float) (aRemplir * ticks / ticksParPalier(CultivationTier.getTierIndexFromSublevel(data.level())));
    }

    /** Qi gagné à chaque intervalle de méditation, bonus de lieu compris. */
    public static float meditation(ServerPlayer player) {
        float gain = pourDuree(player.getData(CTDAttachments.CULTIVATION), CultivationSettings.MEDITATION_INTERVAL_TICKS);
        gain *= duLieu(player.level().getBiome(player.blockPosition()));
        if (VeinesSpirituelles.estProche(player)) {
            gain *= CultivationSettings.SPIRIT_VEIN_MULTIPLIER;
        }
        return gain;
    }
}
