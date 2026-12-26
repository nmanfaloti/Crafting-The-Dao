package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * A giant lotus grows while friends meditate in both zones. Once in bloom, one of them can pick it: it gives Qi to all
 * those who are there. An enemy who walks on it makes it smaller.
 *
 * @param growSeconds    of meditation to bloom. Several friends add up
 * @param qi             share of all their Qi given to each friend
 * @param trampleReach   how far from its stem an enemy tramples it, in blocks
 * @param trampleSeconds of meditation lost at each second an enemy is there
 */
public record DaoLotusPower(int growSeconds, float qi, float trampleReach, int trampleSeconds)
        implements FusionPower {
    public static final MapCodec<DaoLotusPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("grow_seconds").forGetter(DaoLotusPower::growSeconds),
            Codec.floatRange(0, 1).fieldOf("qi").forGetter(DaoLotusPower::qi),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("trample_reach").forGetter(DaoLotusPower::trampleReach),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("trample_seconds").forGetter(DaoLotusPower::trampleSeconds)
    ).apply(instance, DaoLotusPower::new));
    /** The last stage is the bloom. */
    public static final int STAGES = 5;
    // What it shows, apart from the lotus itself
    public static final int ACT_GROWN = 2;
    public static final int ACT_PICKED = 3;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final String TAG_GROWN = "Grown";
    private static final String TAG_STAGE_START = "StageStart";

    @Override
    public MapCodec<DaoLotusPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new DaoLotus(fusion, this);
    }

    /** Seconds of meditation it already had, in what the power saved. */
    static int grownIn(CompoundTag data) {
        return data.getInt(TAG_GROWN);
    }

    /** @param stageStart when its stage began, for it to grow little by little for the players */
    static CompoundTag save(int seconds, long stageStart) {
        CompoundTag data = new CompoundTag();
        data.putInt(TAG_GROWN, seconds);
        data.putLong(TAG_STAGE_START, stageStart);
        return data;
    }

    public static long stageStartIn(CompoundTag data) {
        return data.getLong(TAG_STAGE_START);
    }

    /** From 1 to {@link #STAGES}. */
    public int stageIn(CompoundTag data) {
        return 1 + Math.min(grownIn(data), growSeconds) * (STAGES - 1) / growSeconds;
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("dao_lotus", growSeconds / SECONDS_PER_MINUTE),
                FusionPower.line("dao_lotus.pick", FormationEffect.percent(qi)),
                FusionPower.line("dao_lotus.trample"));
    }
}
