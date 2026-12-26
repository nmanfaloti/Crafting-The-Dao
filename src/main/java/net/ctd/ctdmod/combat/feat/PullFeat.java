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
 * Draws the enemies to a place before the feet. It does not hurt; whoever nothing moves stays where they are.
 *
 * @param ticks  how long it pulls
 * @param ahead  where to, in blocks before the feet as it starts
 * @param around how far from there it takes hold of someone
 * @param speed  the fastest it draws them, in blocks per tick
 */
public record PullFeat(int at, int ticks, float ahead, float around, float speed) implements Feat {
    public static final String KEY = "pull";
    public static final MapCodec<PullFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(PullFeat::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(PullFeat::ticks),
            Codec.FLOAT.fieldOf("ahead").forGetter(PullFeat::ahead),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("around").forGetter(PullFeat::around),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(PullFeat::speed)).apply(in, PullFeat::new));
    /** Share of the way left that is done in a tick: they slow down as they come, and do not go past. */
    private static final double SOFT = 0.35;

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Vec3 centre = fighter.body().position().add(fighter.ahead().scale(ahead));
        int[] left = {ticks};
        Ongoing.start(fighter.body(), () -> {
            for (LivingEntity target : Blows.near(fighter, centre, around)) {
                Vec3 way = centre.subtract(target.position()).multiply(1, 0, 1);
                double far = way.length();
                Blows.send(target, way.normalize().scale(Math.min(speed, far * SOFT)).add(0, target.getDeltaMovement().y, 0));
            }
            return --left[0] > 0;
        });
    }
}
