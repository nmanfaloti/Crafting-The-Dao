package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.SealedWay;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.skill.art.shape.GroundPath;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A blow leaves black fire on the ground, one after the other along a line: see {@link BlackFires}.
 *
 * @param angle   to the right of where they look, in degrees
 * @param ahead   how far the first one is, in blocks, behind them if it is negative, and {@code step} from one to the next
 * @param lasts   ticks it burns
 * @param posture how many times what the blow takes from a posture each touch takes, and {@code force} how many times its damage it does
 */
public record FireFeat(int at, float angle, float ahead, float step, int count, float radius, int lasts, float posture, float force) implements Feat {
    public static final String KEY = "black_fire";
    private static final double SEARCH = 3;

    static final MapCodec<FireFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(FireFeat::at),
            Codec.FLOAT.optionalFieldOf("angle", 0f).forGetter(FireFeat::angle),
            Codec.FLOAT.fieldOf("ahead").forGetter(FireFeat::ahead),
            Codec.FLOAT.optionalFieldOf("step", 0f).forGetter(FireFeat::step),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(FireFeat::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(FireFeat::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(FireFeat::lasts),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("posture", 0f).forGetter(FireFeat::posture),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("force").forGetter(FireFeat::force)).apply(in, FireFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        Vec3 way = fighter.heading(angle);
        StrikeAction burn = blow.flying(posture, force);
        for (int i = 0; i < count; i++) {
            Vec3 at = SealedWay.before(body.level(), body.position(), body.position().add(way.scale(ahead + step * i)));
            BlackFires.light(fighter, GroundPath.ground(body.level(), at, SEARCH), radius, burn, lasts);
        }
    }
}
