package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Carries the enemies around who strikes, as water that turns. It does not hurt; whoever nothing moves stays where they are.
 *
 * @param ticks  how long it turns
 * @param around how far it takes hold of someone, in blocks
 * @param radius of the circle it brings them to
 * @param speed  in blocks per tick
 */
public record SwirlFeat(int at, int ticks, float around, float radius, float speed) implements Feat {
    static final String KEY = "swirl";
    static final MapCodec<SwirlFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(SwirlFeat::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(SwirlFeat::ticks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("around").forGetter(SwirlFeat::around),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SwirlFeat::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(SwirlFeat::speed)).apply(in, SwirlFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        int[] left = {ticks};
        Ongoing.start(fighter.body(), () -> {
            Vec3 middle = fighter.body().position();
            for (LivingEntity target : Blows.near(fighter, middle, around)) {
                Blows.send(target, Current.around(middle, target.position(), radius, speed / radius).add(0, target.getDeltaMovement().y, 0));
            }
            return --left[0] > 0;
        });
    }
}
