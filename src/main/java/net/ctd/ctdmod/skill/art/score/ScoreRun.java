package net.ctd.ctdmod.skill.art.score;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import net.ctd.ctdmod.combat.Aftermath;
import net.ctd.ctdmod.combat.Defence.Outcome;
import net.ctd.ctdmod.combat.feat.Loose;
import net.ctd.ctdmod.network.ArtAimPayload;
import net.ctd.ctdmod.network.ArtHitPayload;
import net.ctd.ctdmod.network.ArtLostPayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.PushPayload;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.Scars;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A {@link Score} that the server plays: whom it touches, and what becomes of the ground. */
final class ScoreRun implements Loose.Thing {
    private static final double SEEN = 64;
    /** Over the ground, where the light of an art starts from, in blocks. */
    private static final double HEART = 1;
    /** What a guard leaves of a push. */
    private static final double HELD = 0.35;

    private record Touch(int group, int target) {
    }

    private static int ids;

    private final ArtCast cast;
    private final ScoreShape shape;
    private final int id;
    private Score score;
    private Map<Integer, List<Beat>> beats;
    private final Map<Touch, Integer> touched = new HashMap<>();
    /** Those who dodged a group are not carried by it either. */
    private final Set<Touch> escaped = new HashSet<>();
    private int length;
    private int age = -1;

    ScoreRun(ArtCast cast, ScoreShape shape, Score score, int id) {
        this.cast = cast;
        this.shape = shape;
        this.id = id;
        read(score);
    }

    /** By what the clients know each one. */
    static int next() {
        return ids++;
    }

    private void read(Score score) {
        this.score = score;
        beats = score.beats().stream().collect(Collectors.groupingBy(Beat::at));
        // some only do something to their author, when their mark says so
        length = IntStream.concat(beats.keySet().stream().mapToInt(Integer::intValue), score.marks().stream().mapToInt(Mark::at)).max().orElse(0);
    }

    /** Looks for whom the next strikes are for, where they are now. */
    private void call() {
        List<Score.Call> due = score.calls().stream().filter(call -> call.at() == age).toList();
        if (due.isEmpty()) {
            return;
        }
        List<LivingEntity> prey = cast.prey(shape.range());
        for (Score.Call call : due) {
            // each of them in turn; the place it was aimed at if there is nobody
            Vec3 at = prey.isEmpty() ? score.place() : score.ground(prey.get(call.which() % prey.size()).position());
            score.find(call.which(), at);
            CTDNetworking.sendNear(level(), score.origin(), ScoreShape.SEEN, new ArtAimPayload(id, call.which(), at));
        }
        read(score.again(shape));
    }

    /** Someone cuts a part of it. */
    private void lose() {
        List<Integer> parts = shape.broken(cast, score, age);
        if (!parts.isEmpty()) {
            for (int part : parts) {
                score.lose(part, age);
                CTDNetworking.sendNear(level(), score.origin(), ScoreShape.SEEN, new ArtLostPayload(id, part, age));
            }
            read(score.again(shape));
        }
    }

    @Override
    public ServerLevel level() {
        return cast.level();
    }

    @Override
    public boolean tick() {
        if (!cast.author().isAlive()) {
            return false;
        }
        age++;
        call();
        lose();
        shape.carry(cast, score, age);
        beats.getOrDefault(age, List.of()).forEach(this::play);
        return age < length;
    }

    private void play(Beat beat) {
        Vec3 middle = middle(beat.zone());
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, beat.zone().bounds(), target -> beat.zone().touches(target.getBoundingBox()) && cast.mayTouch(target))) {
            if (!beat.bare() || isBare(middle, target)) {
                reach(beat, middle, target);
            }
        }
        if (beat.scar() > 0) {
            Scars.carve(cast.author(), beat.zone(), beat.scar());
        }
    }

    private void reach(Beat beat, Vec3 middle, LivingEntity target) {
        Touch touch = new Touch(beat.group(), target.getId());
        double held = 1;
        if (beat.share() > 0) {
            Integer before = touched.get(touch);
            if (before != null && (beat.again() == 0 || age - before < beat.again())) {
                return;
            }
            touched.put(touch, age);
            Outcome outcome = cast.touch(target, middle, beat.share());
            if (outcome == Outcome.DODGED || outcome == Outcome.DEFLECTED) {
                escaped.add(touch);
                return;
            }
            shape.reached(cast, target);
            held = outcome == Outcome.GUARDED ? HELD : 1;
            CTDNetworking.sendNear(level(), target.position(), SEEN, new ArtHitPayload(target.getBoundingBox().getCenter(), cast.color()));
        }
        if (beat.force() != null && !escaped.contains(touch)) {
            push(target, beat.force(), held);
        }
    }

    private static void push(LivingEntity target, Force force, double held) {
        Vec3 speed = force.on(target.position()).scale(held);
        if (force.throwing()) {
            Aftermath.fling(target, speed);
        } else if (target instanceof ServerPlayer player) {
            PushPayload.send(player, speed);
        } else {
            target.addDeltaMovement(speed);
        }
    }

    private static Vec3 middle(Zone zone) {
        return switch (zone) {
            case Zone.Disc disc -> disc.centre();
            case Zone.Rim rim -> rim.centre();
            case Zone.Strip strip -> strip.from();
            default -> zone.bounds().getCenter();
        };
    }

    private boolean isBare(Vec3 from, LivingEntity target) {
        return level().clip(new ClipContext(from.add(0, HEART, 0), target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS;
    }
}
