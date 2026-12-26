package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Arrows that leave a bow. Nothing is taken from a quiver.
 *
 * @param count   how many at once, and {@code spread} how far apart, in degrees
 * @param scatter how far from where they are meant they fall, in blocks
 * @param low     whether they are meant for the ground under someone, and not for where one looks
 * @param speed   in blocks per tick
 * @param gravity what they lose of it downwards at each tick
 * @param range   in blocks
 * @param radius  how far aside of their way they still touch, in blocks
 * @param pierce  whether they go through whoever they touch
 * @param posture how many times what the blow takes from a posture each takes, and {@code force} how many times its damage it does
 * @param gathers how much more it does if the blow was gathered whole
 * @param size    how big they look
 */
public record ArrowFeat(int at, int count, float spread, float scatter, boolean low, float speed, float gravity, float range, float radius, boolean pierce, float posture, float force, float gathers,
        float size) implements Feat {
    private static final float SPEED = 3.2f;
    private static final float GRAVITY = 0.006f;
    private static final float RANGE = 24;
    private static final float RADIUS = 0.25f;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<ArrowFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(ArrowFeat::at),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(ArrowFeat::count),
            SOME.optionalFieldOf("spread", 0f).forGetter(ArrowFeat::spread),
            SOME.optionalFieldOf("scatter", 0f).forGetter(ArrowFeat::scatter),
            Codec.BOOL.optionalFieldOf("low", false).forGetter(ArrowFeat::low),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("speed", SPEED).forGetter(ArrowFeat::speed),
            SOME.optionalFieldOf("gravity", GRAVITY).forGetter(ArrowFeat::gravity),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("range", RANGE).forGetter(ArrowFeat::range),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("radius", RADIUS).forGetter(ArrowFeat::radius),
            Codec.BOOL.optionalFieldOf("pierce", false).forGetter(ArrowFeat::pierce),
            SOME.optionalFieldOf("posture", 1f).forGetter(ArrowFeat::posture),
            SOME.optionalFieldOf("force", 1f).forGetter(ArrowFeat::force),
            SOME.optionalFieldOf("gathers", 0f).forGetter(ArrowFeat::gathers),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("size", 1f).forGetter(ArrowFeat::size)).apply(in, ArrowFeat::new));

    @Override
    public String kind() {
        return "arrow";
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        RandomSource random = body.getRandom();
        Vec3 from = Aim.from(body);
        Vec3 way = low ? Aim.ground(fighter, range).subtract(from).normalize() : Aim.way(fighter, range);
        double far = low ? Aim.ground(fighter, range).distanceTo(from) : range;
        StrikeAction flying = blow.flying(posture, force * (1 + gathers * blow.charge()));
        for (int i = 0; i < count; i++) {
            Vec3 own = turned(way, spread * (i - (count - 1) / 2f)).scale(far).add(aside(random), 0, aside(random)).normalize();
            Loose.add(new FlyingArrow(fighter, blow, flying, this, from, own));
        }
        body.level().playSound(null, from.x, from.y, from.z, SoundEvents.ARROW_SHOOT, body.getSoundSource(), 0.6f + 0.3f * size, 1.35f - 0.3f * size + 0.1f * random.nextFloat());
    }

    private double aside(RandomSource random) {
        return scatter * (2 * random.nextFloat() - 1);
    }

    /** To the right, about the vertical. */
    private static Vec3 turned(Vec3 way, float degrees) {
        return way.yRot(-degrees * Mth.DEG_TO_RAD);
    }
}
