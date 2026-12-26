package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Optional;

/**
 * The seasons follow each other in both zones. In spring a wave makes the plants grow, in summer the furnaces and the
 * brewing stands work faster, in autumn the ripe plants are harvested, and in winter the enemies freeze.
 *
 * @param seasonSeconds how long each season lasts
 * @param waveSeconds   between two waves of spring
 * @param machineSpeed  what summer multiplies the speed of the machines by
 * @param maxMachines   how many of them it reaches at most in each zone
 * @param harvest       what autumn multiplies the harvests by
 * @param freezeSeconds spent in winter before an enemy is frozen
 * @param frozenSeconds without being able to move
 */
public record FourSeasonsPower(int seasonSeconds, int waveSeconds, float machineSpeed, int maxMachines, int harvest,
        int freezeSeconds, int frozenSeconds) implements FusionPower {
    /** The plants are looked for during this long before each wave. */
    static final int GATHER_TICKS = 10 * SharedConstants.TICKS_PER_SECOND;
    /** For a wave to reach the edge of the zones. */
    static final int WAVE_TICKS = 2 * SharedConstants.TICKS_PER_SECOND;
    private static final int SHORTEST_WAVE = 15;
    private static final int SECONDS_PER_MINUTE = 60;

    public static final MapCodec<FourSeasonsPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("season_seconds").forGetter(FourSeasonsPower::seasonSeconds),
            Codec.intRange(SHORTEST_WAVE, Integer.MAX_VALUE).fieldOf("wave_seconds")
                    .forGetter(FourSeasonsPower::waveSeconds),
            Codec.floatRange(1, Float.MAX_VALUE).fieldOf("machine_speed").forGetter(FourSeasonsPower::machineSpeed),
            ExtraCodecs.POSITIVE_INT.fieldOf("max_machines").forGetter(FourSeasonsPower::maxMachines),
            ExtraCodecs.POSITIVE_INT.fieldOf("harvest").forGetter(FourSeasonsPower::harvest),
            ExtraCodecs.POSITIVE_INT.fieldOf("freeze_seconds").forGetter(FourSeasonsPower::freezeSeconds),
            ExtraCodecs.POSITIVE_INT.fieldOf("frozen_seconds").forGetter(FourSeasonsPower::frozenSeconds)
    ).apply(instance, FourSeasonsPower::new));
    /** What it shows, apart from the season itself. */
    public static final int ACT_FROZEN = 2;
    public static final int ACT_HARVEST = 3;
    /** What works faster in summer. */
    public static final TagKey<Block> MACHINES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "hastened_by_summer"));
    private static final String TAG_SEASON = "Season";
    private static final String TAG_SINCE = "Since";

    /**
     * The season it is now.
     *
     * @param since when it began
     */
    public record Now(Season season, long since) {
        CompoundTag save() {
            CompoundTag data = new CompoundTag();
            data.putInt(TAG_SEASON, season.ordinal());
            data.putLong(TAG_SINCE, since);
            return data;
        }
    }

    /** In what the power saved. Empty before the first season. */
    public static Optional<Now> nowIn(CompoundTag data) {
        if (!data.contains(TAG_SEASON, Tag.TAG_ANY_NUMERIC)) {
            return Optional.empty();
        }
        int season = Mth.clamp(data.getInt(TAG_SEASON), 0, Season.values().length - 1);
        return Optional.of(new Now(Season.values()[season], data.getLong(TAG_SINCE)));
    }

    /** Ticks since the last wave of spring left the centres, also known on the client. Negative before the first. */
    public float waveAge(float seasonAge) {
        float age = seasonAge - GATHER_TICKS;
        return age < 0 ? age : age % (waveSeconds * SharedConstants.TICKS_PER_SECOND);
    }

    /** How far a wave is from its centre, 1 being the edge of the zone. */
    public static float waveReach(float waveAge) {
        return waveAge / WAVE_TICKS;
    }

    @Override
    public MapCodec<FourSeasonsPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new FourSeasons(fusion, this);
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("four_seasons", seasonSeconds / SECONDS_PER_MINUTE),
                FusionPower.line("four_seasons.spring", waveSeconds),
                FusionPower.line("four_seasons.summer", RuneEffect.number(machineSpeed)),
                FusionPower.line("four_seasons.autumn", harvest),
                FusionPower.line("four_seasons.winter", frozenSeconds));
    }
}
