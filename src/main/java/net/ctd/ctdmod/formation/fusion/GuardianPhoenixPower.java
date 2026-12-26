package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * What the shield stops feeds a flame. Once it is full, a phoenix comes out for a while: it dives on the enemies, burns
 * them, and heals the friends under it. Times are in seconds, distances in blocks.
 *
 * @param hits   to fill the flame
 * @param stay   how long the phoenix flies
 * @param height it flies at, over the ground
 * @param every  between two dives
 * @param damage of a dive
 * @param reach  how far from the place of the dive it hurts
 * @param burn   how long those burn
 * @param heal   health given each second
 * @param shade  how far from under it one is healed
 */
public record GuardianPhoenixPower(int hits, int stay, float height, int every, float damage, float reach, int burn,
        float heal, float shade) implements FusionPower {
    public static final MapCodec<GuardianPhoenixPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("hits").forGetter(GuardianPhoenixPower::hits),
            ExtraCodecs.POSITIVE_INT.fieldOf("stay").forGetter(GuardianPhoenixPower::stay),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("height").forGetter(GuardianPhoenixPower::height),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(GuardianPhoenixPower::every),
            Codec.FLOAT.fieldOf("damage").forGetter(GuardianPhoenixPower::damage),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(GuardianPhoenixPower::reach),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("burn").forGetter(GuardianPhoenixPower::burn),
            Codec.FLOAT.fieldOf("heal").forGetter(GuardianPhoenixPower::heal),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("shade").forGetter(GuardianPhoenixPower::shade)
    ).apply(instance, GuardianPhoenixPower::new));
    // What it shows, apart from the phoenix itself
    public static final int ACT_HIT = 2;
    public static final int ACT_DIVE = 3;
    private static final String TAG_FLAME = "Flame";

    @Override
    public MapCodec<GuardianPhoenixPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new GuardianPhoenix(fusion, this);
    }

    /** What the flame already took, in what the power saved. */
    public static int flameIn(CompoundTag data) {
        return data.getInt(TAG_FLAME);
    }

    static CompoundTag withFlame(int hits) {
        CompoundTag data = new CompoundTag();
        data.putInt(TAG_FLAME, hits);
        return data;
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("guardian_phoenix", hits, stay),
                FusionPower.line("guardian_phoenix.dive", every, RuneEffect.number(damage), burn),
                FusionPower.line("guardian_phoenix.heal", RuneEffect.number(heal)));
    }
}
