package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * All the black fire on the ground comes back to the blade, through whoever is on its way: see {@link BlackFires}. Then it bursts out around it.
 *
 * @param half    of the width of what comes back
 * @param radius  of the burst, in blocks
 * @param waits   ticks from one to the other
 * @param posture how many times what the blow takes from a posture each takes, and {@code force} how many times its damage it does
 * @param each    how much more the burst does for each fire that came back
 */
public record ClaimFeat(int at, float half, float radius, int waits, float posture, float force, float each) implements Feat {
    public static final String KEY = "claim";
    private static final double HIGH = 4;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<ClaimFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(ClaimFeat::at),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(ClaimFeat::half),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(ClaimFeat::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("waits").forGetter(ClaimFeat::waits),
            SOME.optionalFieldOf("posture", 1f).forGetter(ClaimFeat::posture),
            SOME.optionalFieldOf("force", 1f).forGetter(ClaimFeat::force),
            SOME.optionalFieldOf("each", 0f).forGetter(ClaimFeat::each)).apply(in, ClaimFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        int count = BlackFires.claim(fighter, blow.flying(posture, force), half);
        LivingEntity body = fighter.body();
        int[] left = {waits};
        Ongoing.start(body, () -> {
            if (--left[0] > 0) {
                return true;
            }
            StrikeAction burst = blow.flying(posture, force * (1 + each * count));
            for (LivingEntity target : Blows.around(fighter, body.position(), radius, HIGH)) {
                target.invulnerableTime = 0;
                Blows.shoot(fighter, burst, target);
            }
            return false;
        });
    }
}
