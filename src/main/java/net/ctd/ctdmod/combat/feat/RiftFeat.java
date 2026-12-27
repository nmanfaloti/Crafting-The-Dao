package net.ctd.ctdmod.combat.feat;

import java.util.HashSet;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The ground splits ahead of the weapon, step by step, until a wall or its end. Whoever is off the ground as it passes is spared, and so is
 * whoever the weapon itself has touched. The movement shows it: see the shocks of its animation.
 *
 * @param angle   to the right of where the striker looks, in degrees
 * @param ahead   how far before the feet it starts, in blocks, and {@code length} how far it goes from there
 * @param wide    how far aside of it someone is still touched, in blocks
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record RiftFeat(int at, float angle, float ahead, float length, float wide, float posture, float force) implements Feat {
    static final String KEY = "rift";
    /** Blocks per tick. */
    public static final float SPEED = 1.4f;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<RiftFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(RiftFeat::at),
            Codec.FLOAT.optionalFieldOf("angle", 0f).forGetter(RiftFeat::angle),
            SOME.fieldOf("ahead").forGetter(RiftFeat::ahead),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(RiftFeat::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(RiftFeat::wide),
            SOME.fieldOf("posture").forGetter(RiftFeat::posture),
            SOME.fieldOf("force").forGetter(RiftFeat::force)).apply(in, RiftFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Loose.add(new Rift(fighter, blow));
    }

    /** One that is opening. */
    private final class Rift implements Loose.Thing {
        /** Over the ground: a jump goes over it. In blocks. */
        private static final double HIGH = 0.7;

        private final Fighter fighter;
        private final StrikeAction blow;
        private final ServerLevel level;
        private final Vec3 way;
        private final Set<Entity> struck = new HashSet<>();
        private Vec3 end;
        private float open;

        private Rift(Fighter fighter, StrikeAction blow) {
            this.fighter = fighter;
            this.blow = blow;
            level = (ServerLevel) fighter.body().level();
            way = fighter.heading(angle);
            end = fighter.body().position();
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public boolean tick() {
            LivingEntity body = fighter.body();
            if (body.level() != level || !body.isAlive()) {
                return false;
            }
            float step = Math.min(SPEED, length - open);
            // its first step goes from the feet to where it starts
            double further = open == 0 ? ahead + step : step;
            for (double done = 0; done < further; ) {
                double part = Math.min(RiftWay.STEP, further - done);
                end = RiftWay.next(level, body, end, way, part);
                if (end == null) {
                    return false;
                }
                done += part;
                if (open > 0 || done >= ahead) {
                    touch();
                }
            }
            open += step;
            return !Mth.equal(open, length);
        }

        private void touch() {
            for (LivingEntity target : Blows.around(fighter, end, wide, HIGH)) {
                if (!blow.touched().contains(target) && struck.add(target)) {
                    Blows.shoot(fighter, blow.flying(posture, force).asTremor(), target);
                }
            }
        }
    }
}
