package net.ctd.ctdmod.skill.art.shape;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.combat.Defence.Outcome;
import net.ctd.ctdmod.combat.feat.Loose;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.CrescentNewsPayload;
import net.ctd.ctdmod.network.CrescentNewsPayload.News;
import net.ctd.ctdmod.network.CrescentPayload;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A {@link CrescentShape} on its way. It is no creature of the world: the clients draw it from where it left. */
final class FlyingCrescent implements Loose.Thing {
    /** How far it is told, in blocks. */
    private static final double SEEN = 80;
    /** It leaves from this far before its author, in blocks. */
    private static final double AHEAD = 0.7;
    /** How high over the ground it cuts, and how high its middle is, in blocks. */
    private static final double HIGH = 1.5;
    private static final double MIDDLE = 0.8;

    private static int last;

    private final ArtCast cast;
    private final CrescentShape shape;
    private final ServerLevel level;
    private final Vec3 way;
    private final int id = ++last;
    private final Set<Entity> met = new HashSet<>();
    private final int index;
    /** Ticks before it leaves. */
    private int late;
    private Vec3 at;
    private double gone;

    FlyingCrescent(ArtCast cast, CrescentShape shape, int index, Vec3 way, int late) {
        this.cast = cast;
        this.shape = shape;
        level = cast.level();
        this.way = way;
        this.index = index;
        this.late = late;
    }

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        if (cast.author().isRemoved() || cast.author().level() != level) {
            return at != null && tell(News.FADED, at);
        }
        if (late-- > 0) {
            return true;
        }
        if (at == null) {
            at = cast.author().position();
            CTDNetworking.sendNear(level, at, SEEN, new CrescentPayload(id, at.add(way.scale(AHEAD)), way, shape, cast.color(), cast.look(), index));
        }
        double far = Math.min(gone == 0 ? shape.speed() + AHEAD : shape.speed(), shape.range() - gone);
        Vec3 next = GroundPath.step(level, at, way.scale(far));
        if (next == null) {
            return tell(News.STOPPED, at);
        }
        for (LivingEntity target : between(at, next)) {
            met.add(target);
            Vec3 where = target.position().add(0, Math.min(MIDDLE, target.getBbHeight() / 2), 0);
            Outcome outcome = cast.touch(target, at, 1);
            if (outcome == Outcome.DEFLECTED) {
                return tell(News.TURNED, where);
            }
            if (outcome != Outcome.DODGED) {
                tell(News.CUT, where);
            }
        }
        at = next;
        gone += far;
        return gone < shape.range() - 1e-3 || tell(News.FADED, at);
    }

    /** Those it goes through from one place to the next, the nearest first. */
    private List<LivingEntity> between(Vec3 from, Vec3 to) {
        double far = to.subtract(from).horizontalDistance();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(shape.width(), HIGH, shape.width()), target -> {
            Vec3 off = target.position().subtract(from).multiply(1, 0, 1);
            double along = off.dot(way);
            double half = target.getBbWidth() / 2;
            double low = Math.min(from.y, to.y);
            return !met.contains(target) && along >= -half && along <= far + half && off.subtract(way.scale(along)).length() <= shape.width() / 2 + half
                    && target.getBoundingBox().minY <= Math.max(from.y, to.y) + HIGH && target.getBoundingBox().maxY >= low && cast.mayTouch(target) && isBare(from, target);
        }).stream().sorted(Comparator.comparingDouble(target -> target.distanceToSqr(from))).toList();
    }

    /** Whether no wall hides someone from it. */
    private boolean isBare(Vec3 from, LivingEntity target) {
        return level.clip(new ClipContext(from.add(0, MIDDLE, 0), target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS;
    }

    /** Tells whether it goes on: never, once it is over. */
    private boolean tell(News news, Vec3 where) {
        CTDNetworking.sendNear(level, where, SEEN, new CrescentNewsPayload(id, where, news));
        return false;
    }
}
