package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.SealPayload;
import net.ctd.ctdmod.skill.Resistance;
import net.ctd.ctdmod.skill.Seal;
import net.ctd.ctdmod.skill.SealedInputs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The points of light on bodies, and the seals they become. A world without any has nothing to do. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Seals {
    /** How far they are seen from, in blocks. */
    private static final double SEEN = 48;

    private static final Map<ServerLevel, List<Mark>> MARKS = new WeakHashMap<>();

    /** What is on one body, whoever struck it. */
    private static final class Mark {
        private final LivingEntity target;
        private final List<SealSpot> points = new ArrayList<>();
        /** Who has lit some: they see the next one, and have to aim at it. */
        private final Set<UUID> casters = new HashSet<>();
        /** Ticks before the points, or the seal, are gone. */
        private int left;
        private boolean sealed;
        @Nullable
        private SealedMob mob;

        private Mark(LivingEntity target) {
            this.target = target;
        }

        /** Tells whether it is still there. */
        private boolean tick(ServerLevel level) {
            boolean here = target.isAlive() && target.level() == level && !target.isRemoved();
            if (here && --left > 0) {
                if (mob != null) {
                    mob.tick();
                }
                return true;
            }
            points.clear();
            tell(level, null, null, 0);
            free();
            return false;
        }

        private void seal(int ticks) {
            sealed = true;
            left = ticks;
            Seal.put(target, ticks);
            if (target instanceof ServerPlayer player) {
                SealedInputs.putOut(player);
            } else if (target instanceof Mob creature && !(creature instanceof CombatFoe)) {
                mob = new SealedMob(creature);
            }
        }

        private void free() {
            if (sealed) {
                Seal.lift(target);
            }
            if (mob != null) {
                mob.free();
            }
        }

        private void tell(ServerLevel level, @Nullable ServerPlayer caster, @Nullable Vector3f next, int ticks) {
            CTDNetworking.sendNear(level, target.position(), SEEN,
                    new SealPayload(target.getId(), caster == null ? SealPayload.NOBODY : caster.getId(), List.copyOf(points), Optional.ofNullable(next), sealed, ticks));
        }

        /** It always faces who aims at it. */
        private boolean isNextAimed(ServerPlayer caster, SealingFinger.Points all) {
            if (sealed || points.size() >= all.places().size()) {
                return false;
            }
            Vec3 middle = target.position().add(new Vec3(new SealSpot(all.places().get(points.size()), 0).from(target, SealSpot.bearing(target.position(), caster.position()))));
            Vec3 way = middle.subtract(caster.getEyePosition());
            Vec3 look = caster.getLookAngle();
            double along = way.dot(look);
            return along > 0 && way.subtract(look.scale(along)).length() <= all.within() * SealSpot.size(target);
        }
    }

    private Seals() {
    }

    /** Whether they aim at the next point of a body. */
    static boolean isNextAimed(ServerPlayer caster, LivingEntity target, SealingFinger.Points all) {
        Mark mark = find(MARKS.getOrDefault(caster.serverLevel(), List.of()), target);
        return mark != null && mark.isNextAimed(caster, all);
    }

    /** One more point if they aimed at it, or the seal. Bosses keep none, nor does a player who resists, nor someone already sealed. */
    static void touch(ServerPlayer caster, LivingEntity target, SealingFinger finger, int rank) {
        ServerLevel level = caster.serverLevel();
        if (target.getType().is(Tags.EntityTypes.BOSSES) || Seal.isSealed(target) || Resistance.resists(target)) {
            return;
        }
        List<Mark> marks = MARKS.computeIfAbsent(level, any -> new ArrayList<>());
        Mark mark = find(marks, target);
        if (mark == null) {
            mark = new Mark(target);
            marks.add(mark);
        }
        SealingFinger.Points all = finger.points();
        if (mark.casters.contains(caster.getUUID()) && !mark.isNextAimed(caster, all)) {
            return;
        }
        mark.casters.add(caster.getUUID());
        if (mark.points.size() < all.places().size()) {
            mark.points.add(new SealSpot(all.places().get(mark.points.size()), Mth.wrapDegrees(SealSpot.bearing(target.position(), caster.position()) - target.yBodyRot)));
        }
        mark.left = all.fades();
        int held = finger.hold().on(target, rank);
        boolean whole = mark.points.size() >= all.places().size();
        if (whole && Resistance.overcome(target, held, finger.hold().after())) {
            mark.seal(held);
        }
        mark.tell(level, caster, whole ? null : all.places().get(mark.points.size()), mark.left);
    }

    @Nullable
    private static Mark find(List<Mark> marks, LivingEntity target) {
        for (Mark mark : marks) {
            if (mark.target == target) {
                return mark;
            }
        }
        return null;
    }

    /** How many points someone has on them, for now. */
    public static int points(LivingEntity target) {
        Mark mark = target.level() instanceof ServerLevel level ? find(MARKS.getOrDefault(level, List.of()), target) : null;
        return mark == null ? 0 : mark.points.size();
    }

    /** Before the creatures live their tick. */
    @SubscribeEvent
    static void onTick(LevelTickEvent.Pre event) {
        if (!MARKS.isEmpty() && event.getLevel() instanceof ServerLevel level) {
            List<Mark> marks = MARKS.get(level);
            if (marks != null) {
                marks.removeIf(mark -> !mark.tick(level));
                if (marks.isEmpty()) {
                    MARKS.remove(level);
                }
            }
        }
    }

    @SubscribeEvent
    static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            MARKS.remove(level);
        }
    }
}
