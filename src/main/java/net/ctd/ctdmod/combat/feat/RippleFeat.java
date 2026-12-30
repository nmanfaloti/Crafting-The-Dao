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
import net.minecraft.world.phys.Vec3;

/**
 * The ground is struck, and a wave runs in it all around, as in water. Whoever is off the ground as it passes is spared, and so is whoever the
 * weapon itself has touched. The movement shows it: see the shocks of its animation.
 *
 * @param ahead   where the ground is struck, in blocks before the feet, and {@code size} how far the wave goes from there
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record RippleFeat(int at, float ahead, float size, float posture, float force) implements Feat {
    static final String KEY = "ripple";
    /** Blocks per tick. */
    public static final float SPEED = 0.75f;
    /** Over the ground of who strikes: a jump goes over it. In blocks. */
    private static final double HIGH = 0.7;
    /** Those who jump are looked for too: once it has passed under them, it does not come back. */
    private static final double SEEN = 3;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<RippleFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(RippleFeat::at),
            SOME.fieldOf("ahead").forGetter(RippleFeat::ahead),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("size").forGetter(RippleFeat::size),
            SOME.fieldOf("posture").forGetter(RippleFeat::posture),
            SOME.fieldOf("force").forGetter(RippleFeat::force)).apply(in, RippleFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Loose.add(new Wave(fighter, blow));
    }

    /** One that runs. */
    private final class Wave implements Loose.Thing {
        private final Fighter fighter;
        private final StrikeAction blow;
        private final ServerLevel level;
        private final Vec3 middle;
        /** Those it has passed, touched or not. */
        private final Set<Entity> passed = new HashSet<>();
        private float open;

        private Wave(Fighter fighter, StrikeAction blow) {
            this.fighter = fighter;
            this.blow = blow;
            level = (ServerLevel) fighter.body().level();
            middle = fighter.body().position().add(fighter.heading(0).scale(ahead));
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public boolean tick() {
            if (fighter.body().level() != level || !fighter.body().isAlive()) {
                return false;
            }
            open = Math.min(size, open + SPEED);
            for (LivingEntity target : Blows.around(fighter, middle, open, SEEN)) {
                if (passed.add(target) && target.getY() - middle.y < HIGH && !blow.touched().contains(target)) {
                    Blows.shoot(fighter, blow.flying(posture, force).asTremor(), target);
                }
            }
            return open < size;
        }
    }
}
