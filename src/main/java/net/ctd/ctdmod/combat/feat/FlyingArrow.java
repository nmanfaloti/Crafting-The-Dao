package net.ctd.ctdmod.combat.feat;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.network.ArrowEndPayload;
import net.ctd.ctdmod.network.ArrowPayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** An arrow on its way. It is no creature of the world: the clients draw it from where it left. */
final class FlyingArrow implements Loose.Thing {
    /** How far it is told, in blocks. */
    private static final double SEEN = 96;

    private static int last;

    private final Fighter fighter;
    private final StrikeAction from;
    private final StrikeAction blow;
    private final ArrowFeat arrow;
    private final ServerLevel level;
    private final int id = ++last;
    /** Whoever the shooter looked at can be touched, even if they are no enemy. */
    @Nullable
    private final LivingEntity aimed;
    private final Set<Entity> met = new HashSet<>();
    private Vec3 at;
    private Vec3 speed;
    private double gone;
    private boolean hits;

    /** @param from the blow that set it loose, @param blow what it does itself */
    FlyingArrow(Fighter fighter, StrikeAction from, StrikeAction blow, ArrowFeat arrow, Vec3 at, Vec3 way) {
        this.fighter = fighter;
        this.from = from;
        this.blow = blow;
        this.arrow = arrow;
        this.at = at;
        level = (ServerLevel) fighter.body().level();
        speed = way.scale(arrow.speed());
        aimed = Blows.aimed(fighter.body(), arrow.range());
        met.add(fighter.body());
        CTDNetworking.sendNear(level, at, SEEN, new ArrowPayload(fighter.body().getId(), id, at, speed, arrow.gravity(), arrow.range(), arrow.size() * (1 + 0.5f * arrow.gathers() * from.charge()), arrow.pierce()));
    }

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        if (fighter.body().level() != level || !fighter.body().isAlive()) {
            end(ArrowEndPayload.End.LOST, at);
            return false;
        }
        Vec3 step = speed.scale(Math.min(1, (arrow.range() - gone) / speed.length()));
        BlockHitResult wall = level.clip(new ClipContext(at, at.add(step), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, fighter.body()));
        Vec3 to = wall.getLocation();
        for (LivingEntity target : on(at, to)) {
            met.add(target);
            Defence.Outcome outcome = Blows.shoot(fighter, blow, target);
            if (outcome == Defence.Outcome.DODGED) {
                continue;
            }
            from.touch(target);
            boolean turned = outcome == Defence.Outcome.DEFLECTED;
            if (!turned) {
                hits = true;
                Deeds.tell(fighter.body(), Deed.ARROW, target, this);
            }
            if (turned || !arrow.pierce()) {
                end(turned ? ArrowEndPayload.End.TURNED : ArrowEndPayload.End.FLESH, touched(target, at, to));
                return false;
            }
        }
        if (wall.getType() != HitResult.Type.MISS) {
            end(ArrowEndPayload.End.STUCK, to);
            return false;
        }
        gone += step.length();
        at = to;
        speed = speed.subtract(0, arrow.gravity(), 0);
        if (gone >= arrow.range() - 1e-3) {
            end(ArrowEndPayload.End.LOST, at);
            return false;
        }
        return true;
    }

    /** Those between two places, the nearest first. */
    private List<LivingEntity> on(Vec3 start, Vec3 end) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(arrow.radius() + 1), other -> !met.contains(other) && other.isAlive() && !other.isSpectator()
                        && !fighter.body().isPassengerOfSameVehicle(other) && (other == aimed || Blows.mayHit(fighter.body(), other)) && crosses(other, start, end))
                .stream().sorted(Comparator.comparingDouble(other -> other.distanceToSqr(start))).toList();
    }

    private boolean crosses(LivingEntity target, Vec3 start, Vec3 end) {
        AABB box = target.getBoundingBox().inflate(arrow.radius());
        return box.contains(start) || box.clip(start, end).isPresent();
    }

    private static Vec3 touched(LivingEntity target, Vec3 start, Vec3 end) {
        return target.getBoundingBox().clip(start, end).orElse(start);
    }

    private void end(ArrowEndPayload.End how, Vec3 where) {
        if (!hits) {
            Deeds.tell(fighter.body(), Deed.MISS, null);
        }
        CTDNetworking.sendNear(level, where, SEEN + arrow.range(), new ArrowEndPayload(id, where, how));
    }
}
