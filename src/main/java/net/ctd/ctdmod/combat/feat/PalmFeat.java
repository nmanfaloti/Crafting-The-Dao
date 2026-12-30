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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a palm pushes, a hand of Qi or only the air, goes straight ahead until a wall or its end. It spares whoever the hand of flesh has touched.
 * The movement shows it: see the shocks of its animation.
 *
 * @param ahead   how far before the feet it starts, in blocks, and {@code length} how far it goes from there
 * @param wide    half of its width, in blocks
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record PalmFeat(int at, float ahead, float length, float wide, float posture, float force) implements Feat {
    static final String KEY = "palm";
    /** Ticks it takes to get there, however far it is. */
    public static final int GOES = 4;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<PalmFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(PalmFeat::at),
            SOME.fieldOf("ahead").forGetter(PalmFeat::ahead),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(PalmFeat::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(PalmFeat::wide),
            SOME.fieldOf("posture").forGetter(PalmFeat::posture),
            SOME.fieldOf("force").forGetter(PalmFeat::force)).apply(in, PalmFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Loose.add(new Palm(fighter, blow));
    }

    /** One on its way. */
    private final class Palm implements Loose.Thing {
        /** Between two places where it looks for someone, in blocks. */
        private static final double STEP = 0.5;
        /** How far over and under its middle it touches, in blocks. */
        private static final double HIGH = 2;
        private static final double CHEST = 1.2;

        private final Fighter fighter;
        private final StrikeAction blow;
        private final ServerLevel level;
        private final Vec3 from;
        private final Vec3 way;
        private final Set<Entity> struck = new HashSet<>();
        private double gone;
        private int age;

        private Palm(Fighter fighter, StrikeAction blow) {
            this.fighter = fighter;
            this.blow = blow;
            level = (ServerLevel) fighter.body().level();
            from = fighter.body().position();
            way = fighter.heading(0);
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
            double goal = ahead + length * Math.min(1.0, ++age / (double) GOES);
            for (gone = Math.max(gone, ahead); gone < goal; gone += STEP) {
                Vec3 at = from.add(way.scale(gone));
                Vec3 chest = from.add(0, CHEST, 0);
                if (level.clip(new ClipContext(chest, at.add(0, CHEST, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getType() != HitResult.Type.MISS) {
                    return false;
                }
                for (LivingEntity target : Blows.around(fighter, at, wide, HIGH)) {
                    if (!blow.touched().contains(target) && struck.add(target)) {
                        Blows.shoot(fighter, blow.flying(posture, force), target);
                    }
                }
            }
            return age < GOES;
        }
    }
}
