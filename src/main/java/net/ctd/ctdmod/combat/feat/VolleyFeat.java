package net.ctd.ctdmod.combat.feat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.VolleyPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Blades hidden in the sleeves leave as a fan. Tied to a thread, they wait where they ended, then all come back to the hand. Each one
 * touched is touched once on the way out and once on the way back, however many blades go through them.
 *
 * @param count    how many
 * @param spread   from one to the next, in degrees
 * @param distance how far they go, in blocks, if no wall is there
 * @param wide     how far aside of their way they still touch, in blocks
 * @param out      ticks to go there
 * @param stays    ticks they wait there
 * @param back     ticks to come back; 0 if nothing brings them back
 * @param low      whether they end planted in the ground
 * @param size     how many times larger than in the hand they are
 * @param posture  how many times what the blow takes from a posture each way takes, and {@code force} how many times its damage it does
 */
public record VolleyFeat(int at, int count, float spread, float distance, float wide, int out, int stays, int back, boolean low, float size, float posture, float force) implements Feat {
    public static final String KEY = "volley";
    static final MapCodec<VolleyFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(VolleyFeat::at),
            ExtraCodecs.intRange(1, 64).fieldOf("count").forGetter(VolleyFeat::count),
            Codec.floatRange(0, 360).optionalFieldOf("spread", 0f).forGetter(VolleyFeat::spread),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("distance").forGetter(VolleyFeat::distance),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(VolleyFeat::wide),
            ExtraCodecs.POSITIVE_INT.fieldOf("out").forGetter(VolleyFeat::out),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("stays", 0).forGetter(VolleyFeat::stays),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("back", 0).forGetter(VolleyFeat::back),
            Codec.BOOL.optionalFieldOf("low", false).forGetter(VolleyFeat::low),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("size", 1f).forGetter(VolleyFeat::size),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("posture", 1f).forGetter(VolleyFeat::posture),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("force", 1f).forGetter(VolleyFeat::force)).apply(in, VolleyFeat::new));
    /** How far they are seen from, in blocks. */
    private static final double SEEN = 64;
    /** Where the hands are, in blocks above the feet, for someone as high as a player. */
    private static final double HANDS = 1.25;

    @Override
    public String kind() {
        return KEY;
    }

    /** Where the hands of someone are, from their feet. */
    public static Vec3 hands(Vec3 feet) {
        return feet.add(0, HANDS, 0);
    }

    /** Where they are on their way, 0 in the hand to 1 where they end. They come back faster and faster. */
    public static float along(float ticks, int out, int stays, int back) {
        if (ticks <= out + stays || back == 0) {
            return Math.min(1, ticks / out);
        }
        float home = Math.min(1, (ticks - out - stays) / back);
        return 1 - home * home;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        Vec3 start = hands(body.position());
        List<Vec3> ends = ends(fighter, start);
        CTDNetworking.sendNear((ServerLevel) body.level(), start, SEEN, new VolleyPayload(body.getId(), start, ends, out, stays, back, size));
        Set<LivingEntity> struck = new HashSet<>();
        StrikeAction flying = blow.flying(posture, force);
        int[] age = {0};
        Ongoing.start(body, () -> {
            int before = age[0]++;
            boolean home = age[0] > out + stays;
            if (age[0] == out + stays + 1) {
                struck.clear();
            }
            if (age[0] <= out || home) {
                Vec3 from = home ? hands(body.position()) : start;
                for (Vec3 end : ends) {
                    pass(fighter, flying, from.lerp(end, along(before, out, stays, back)), from.lerp(end, along(age[0], out, stays, back)), struck);
                }
            }
            return age[0] < out + stays + back;
        });
    }

    private List<Vec3> ends(Fighter fighter, Vec3 start) {
        LivingEntity body = fighter.body();
        Vec3 way = low ? fighter.ahead() : Aim.way(fighter, distance);
        List<Vec3> ends = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vec3 aimed = start.add(way.yRot(-spread * (i - (count - 1) / 2f) * Mth.DEG_TO_RAD).scale(distance));
            Vec3 met = body.level().clip(new ClipContext(start, aimed, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation();
            ends.add(low ? Aim.floor(body, met) : met);
        }
        return ends;
    }

    /** One of them goes from a place to another in a tick. */
    private void pass(Fighter fighter, StrikeAction flying, Vec3 from, Vec3 to, Set<LivingEntity> struck) {
        for (LivingEntity target : Blows.near(fighter, from.lerp(to, 0.5), from.distanceTo(to) / 2 + wide + 1)) {
            AABB reached = target.getBoundingBox().inflate(wide);
            if (!struck.contains(target) && (reached.contains(to) || reached.clip(from, to).isPresent())) {
                struck.add(target);
                Blows.shoot(fighter, flying, target);
            }
        }
    }
}
