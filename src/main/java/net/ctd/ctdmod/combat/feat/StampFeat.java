package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * A hand of Qi falls flat on the ground before them, or comes out of it. It spares whoever the hand of flesh has touched. The movement shows
 * it: see the shocks of its animation.
 *
 * @param at      when it lands
 * @param ahead   how far before the feet, in blocks, and {@code size} how far around it touches
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record StampFeat(int at, float ahead, float size, float posture, float force) implements Feat {
    static final String KEY = "stamp";
    /** Over and under the ground of who strikes, in blocks. */
    private static final double HIGH = 1.8;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<StampFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(StampFeat::at),
            SOME.fieldOf("ahead").forGetter(StampFeat::ahead),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("size").forGetter(StampFeat::size),
            SOME.fieldOf("posture").forGetter(StampFeat::posture),
            SOME.fieldOf("force").forGetter(StampFeat::force)).apply(in, StampFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Vec3 middle = fighter.body().position().add(fighter.heading(0).scale(ahead));
        Blows.around(fighter, middle, size, HIGH).stream().filter(target -> !blow.touched().contains(target))
                .forEach(target -> Blows.shoot(fighter, blow.flying(posture, force).asTremor(), target));
    }
}
