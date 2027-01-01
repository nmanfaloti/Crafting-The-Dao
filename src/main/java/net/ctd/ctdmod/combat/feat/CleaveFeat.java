package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A blow goes on far beyond the blade, straight ahead: whoever stands in its way is touched, once. The movement shows it.
 *
 * @param angle   to the right of where they look, in degrees
 * @param length  of what it cuts, in blocks, {@code half} of its width and {@code high} over the feet
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record CleaveFeat(int at, float angle, float length, float half, float high, float posture, float force) implements Feat {
    public static final String KEY = "cleave";
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<CleaveFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(CleaveFeat::at),
            Codec.FLOAT.optionalFieldOf("angle", 0f).forGetter(CleaveFeat::angle),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(CleaveFeat::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(CleaveFeat::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(CleaveFeat::high),
            SOME.optionalFieldOf("posture", 1f).forGetter(CleaveFeat::posture),
            SOME.optionalFieldOf("force", 1f).forGetter(CleaveFeat::force)).apply(in, CleaveFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        Vec3 way = fighter.heading(angle);
        StrikeAction far = blow.flying(posture, force);
        Blows.enemies(fighter, length + half).stream()
                .filter(one -> isAcross(body, way, one) && !blow.touched().contains(one) && body.hasLineOfSight(one))
                .forEach(one -> Blows.shoot(fighter, far, one));
    }

    private boolean isAcross(LivingEntity body, Vec3 way, LivingEntity target) {
        Vec3 off = target.position().subtract(body.position());
        double ahead = off.dot(way);
        double aside = Math.abs(off.x * way.z - off.z * way.x);
        double wide = target.getBbWidth() / 2;
        return ahead > -wide && ahead < length + wide && aside < half + wide && Math.abs(off.y) < high;
    }
}
