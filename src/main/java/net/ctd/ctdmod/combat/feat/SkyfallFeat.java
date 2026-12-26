package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * An arrow shot at the sky, that comes back much later as a column of light, a rain of arrows around it.
 *
 * @param delay    ticks before it falls
 * @param locks    ticks before the fall from which it does not follow anyone any more: time enough to leave
 * @param range    how far it can be meant, in blocks
 * @param radius   of the column, in blocks
 * @param rains    how many times the rain touches, every {@code every} ticks after the column
 * @param rain     how far around it falls, in blocks
 * @param columns  how many fall at once: the others on each side, {@code apart} blocks from each other, without rain
 * @param posture  how many times what the blow takes from a posture each rain takes, and {@code force} how many times its damage it does
 */
public record SkyfallFeat(int at, int delay, int locks, float range, float radius, int rains, int every, float rain, float posture, float force, int columns, float apart) implements Feat {
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<SkyfallFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(SkyfallFeat::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("delay").forGetter(SkyfallFeat::delay),
            ExtraCodecs.POSITIVE_INT.fieldOf("locks").forGetter(SkyfallFeat::locks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SkyfallFeat::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SkyfallFeat::radius),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("rains").forGetter(SkyfallFeat::rains),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(SkyfallFeat::every),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("rain").forGetter(SkyfallFeat::rain),
            SOME.fieldOf("posture").forGetter(SkyfallFeat::posture),
            SOME.fieldOf("force").forGetter(SkyfallFeat::force),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("columns", 1).forGetter(SkyfallFeat::columns),
            SOME.optionalFieldOf("apart", 0f).forGetter(SkyfallFeat::apart)).apply(in, SkyfallFeat::new));

    @Override
    public String kind() {
        return "skyfall";
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        body.level().playSound(null, body.getX(), body.getEyeY(), body.getZ(), SoundEvents.TRIDENT_THUNDER.value(), body.getSoundSource(), 0.5f, 1.8f);
        for (int column = 0; column < columns; column++) {
            Loose.add(new Skyfall(fighter, blow, this, column));
        }
    }
}
