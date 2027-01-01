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
 * Cuts stay in the air where the blade went, straight ahead, and open together: whoever is there then is struck, touched by the blade or not.
 * The movement shows them.
 *
 * @param waits  ticks before they open
 * @param length of the place they hold, in blocks, {@code half} of its width and {@code high} over the feet
 * @param posture how many times what the blow takes from a posture they take, and {@code force} how many times its damage they do
 */
public record HangFeat(int at, int waits, float length, float half, float high, float posture, float force) implements Feat {
    public static final String KEY = "hang";
    static final MapCodec<HangFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(HangFeat::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("waits").forGetter(HangFeat::waits),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(HangFeat::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(HangFeat::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(HangFeat::high),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("posture", 1f).forGetter(HangFeat::posture),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("force", 1f).forGetter(HangFeat::force)).apply(in, HangFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        Vec3 from = body.position();
        Vec3 way = fighter.heading(0);
        StrikeAction far = blow.flying(posture, force);
        int[] left = {waits};
        Ongoing.start(body, () -> {
            if (--left[0] > 0) {
                return true;
            }
            Blows.enemies(fighter, 2 * (length + half)).stream().filter(one -> isThere(from, way, one)).forEach(one -> {
                // the blade may have hurt them an instant ago
                one.invulnerableTime = 0;
                Blows.shoot(fighter, far, one);
            });
            return false;
        });
    }

    private boolean isThere(Vec3 from, Vec3 way, LivingEntity target) {
        Vec3 off = target.position().subtract(from);
        double ahead = off.dot(way);
        double aside = Math.abs(off.x * way.z - off.z * way.x);
        double wide = target.getBbWidth() / 2;
        return ahead > -wide && ahead < length + wide && aside < half + wide && Math.abs(off.y) < high;
    }
}
