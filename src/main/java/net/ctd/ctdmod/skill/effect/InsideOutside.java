package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.mixin.ShulkerBulletAccessor;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.PalmPayload;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * A disc between two palms that swallows what flies at the caster, and gives all of it back where they look. What it holds stays in the
 * world, still, before them: whatever happens, nothing is lost.
 *
 * @param arc    how wide it is ahead, in degrees
 * @param room   how many projectiles it holds; full, it gives them back at once
 * @param more   ranks for one more
 * @param cost   of each one, as a share of all the Qi the caster can hold
 * @param moment ticks after it opens during which what comes is free, and stronger
 * @param power  how much stronger
 * @param passes times a projectile can be sent back; then it falls
 */
public record InsideOutside(float arc, int room, int more, float cost, int moment, float power, int passes) implements SkillEffect {
    public static final TagKey<EntityType<?>> SWALLOWED = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "swallowed_by_palm"));

    /** Of a tick. */
    private static final int MILLISECONDS = 50;
    /** How far the disc is seen from, in blocks. */
    private static final double SEEN = 64;
    /** Where the disc is, from the eyes, and how far from its middle it holds things. */
    private static final double AHEAD = 0.9;
    private static final double BELOW = 0.35;
    private static final double AROUND = 0.25;
    /** Before a wall, in blocks. */
    private static final double MARGIN = 0.2;
    /** What is looked at from farther than this, or nearer, is not aimed at. */
    private static final double FARTHEST = 64;
    private static final double NEAREST = 3;
    /** Nothing is given back slower than this, in blocks per tick. */
    private static final double SLOWEST = 0.6;

    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();

    public static final MapCodec<InsideOutside> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.floatRange(0, 360).fieldOf("arc").forGetter(InsideOutside::arc),
            ExtraCodecs.POSITIVE_INT.fieldOf("room").forGetter(InsideOutside::room),
            ExtraCodecs.POSITIVE_INT.fieldOf("one_more_every").forGetter(InsideOutside::more),
            Codec.floatRange(0, 1).fieldOf("cost").forGetter(InsideOutside::cost),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("moment").forGetter(InsideOutside::moment),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("power").forGetter(InsideOutside::power),
            ExtraCodecs.POSITIVE_INT.fieldOf("passes").forGetter(InsideOutside::passes)
    ).apply(in, InsideOutside::new));

    /** @param speed it came with @param power how much stronger it goes back */
    private record Held(Projectile projectile, double speed, float power) {
    }

    /** One cast of it. */
    private static final class Run {
        private final InsideOutside effect;
        private final int room;
        private final List<Held> held = new ArrayList<>();
        /** Ticks since it opened. */
        private int age;

        private Run(InsideOutside effect, int room) {
            this.effect = effect;
            this.room = room;
        }
    }

    @Override
    public MapCodec<InsideOutside> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("inside_outside", "room", roomAt(rank)),
                Fact.of("inside_outside", "cost", cost * paid * 100),
                Fact.of("inside_outside", "moment", moment * MILLISECONDS, power));
    }

    private int roomAt(int rank) {
        return room + (rank - 1) / more;
    }

    // ------------------------------------------------------------------ the disc

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        Run run = new Run(this, roomAt(rank));
        RUNS.put(caster, run);
        tell(caster, run, PalmPayload.State.OPEN);
        return false;
    }

    @Override
    public boolean hold(ServerPlayer caster, int rank, int held) {
        Run run = RUNS.get(caster);
        if (run == null) {
            return false;
        }
        run.age++;
        carry(caster, run);
        return run.held.size() < run.room;
    }

    @Override
    public void follow(ServerPlayer caster, int rank, int since) {
        Run run = RUNS.get(caster);
        if (run != null) {
            run.age++;
            carry(caster, run);
        }
    }

    @Override
    public boolean release(ServerPlayer caster, int rank) {
        Run run = RUNS.get(caster);
        if (run == null) {
            return false;
        }
        run.held.removeIf(held -> held.projectile.isRemoved());
        tell(caster, run, PalmPayload.State.GIVEN);
        RUNS.remove(caster);
        Vec3 aim = aim(caster);
        for (int i = 0; i < run.held.size(); i++) {
            Held held = run.held.get(i);
            Projectile projectile = held.projectile;
            projectile.setPos(place(caster, i, run.room));
            Vec3 way = aim.subtract(projectile.position());
            projectile.shoot(way.x, way.y, way.z, (float) Math.max(SLOWEST, held.speed), 0);
            projectile.hasImpulse = true;
            LentProjectiles.lend(projectile, caster, held.power);
            if (projectile instanceof ShulkerBullet bullet) {
                // it would look for the caster again
                ((ShulkerBulletAccessor) bullet).ctdmod$setFinalTarget(null);
                ((ShulkerBulletAccessor) bullet).ctdmod$setTargetId(null);
            }
        }
        return !run.held.isEmpty();
    }

    /** What they look at, or far ahead. */
    private static Vec3 aim(ServerPlayer caster) {
        Vec3 eyes = caster.getEyePosition();
        HitResult seen = ProjectileUtil.getHitResultOnViewVector(caster, other -> !other.isSpectator() && other.isPickable() && !(other instanceof Projectile), FARTHEST);
        // the place told for a creature is that of its feet: what counts is how far it is along the look
        double far = seen instanceof EntityHitResult hit ? hit.getEntity().getBoundingBox().getCenter().distanceTo(eyes) : seen.getLocation().distanceTo(eyes);
        return eyes.add(caster.getLookAngle().scale(Math.max(NEAREST, far)));
    }

    /** What was not given back falls. */
    @Override
    public void end(ServerPlayer caster) {
        Run run = RUNS.remove(caster);
        if (run != null) {
            tell(caster, run, PalmPayload.State.GONE);
            run.held.forEach(held -> fall(held.projectile));
        }
    }

    private static void fall(Projectile projectile) {
        if (projectile instanceof AbstractHurtingProjectile || projectile.isNoGravity()) {
            projectile.discard();
        } else {
            projectile.setDeltaMovement(Vec3.ZERO);
            projectile.hasImpulse = true;
        }
    }

    private void tell(ServerPlayer caster, Run run, PalmPayload.State state) {
        CTDNetworking.sendNear(caster.serverLevel(), caster.position(), SEEN,
                new PalmPayload(caster.getId(), state, run.held.stream().map(held -> held.projectile.getId()).toList(), run.room));
    }

    private static void carry(ServerPlayer caster, Run run) {
        for (int i = 0; i < run.held.size(); i++) {
            Projectile projectile = run.held.get(i).projectile;
            projectile.setPos(place(caster, i, run.room));
            // the tick that brought it there also made it fall a little
            projectile.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** Around the middle of the disc, never through a wall. */
    private static Vec3 place(ServerPlayer caster, int index, int room) {
        Vec3 eyes = caster.getEyePosition();
        Vec3 ahead = caster.getLookAngle();
        Vec3 right = Vec3.directionFromRotation(0, caster.getYRot() + 90);
        Vec3 up = right.cross(ahead);
        float angle = Mth.TWO_PI * index / room;
        Vec3 there = eyes.add(ahead.scale(AHEAD)).add(up.scale(AROUND * Mth.sin(angle) - BELOW)).add(right.scale(AROUND * Mth.cos(angle)));
        HitResult wall = caster.level().clip(new ClipContext(eyes, there, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return wall.getType() == HitResult.Type.MISS ? there : wall.getLocation().subtract(there.subtract(eyes).normalize().scale(MARGIN));
    }

    // ------------------------------------------------------------------ what comes

    /** Tells whether the projectile goes no farther. */
    private boolean swallow(ServerPlayer caster, Run run, Projectile projectile) {
        Vec3 speed = projectile.getDeltaMovement();
        if (run.held.size() >= run.room || !projectile.getType().is(SWALLOWED) || projectile instanceof AbstractArrow arrow && arrow.isNoPhysics() || !isAhead(caster, speed)) {
            return false;
        }
        if (LentProjectiles.passes(projectile) >= passes) {
            projectile.setPos(place(caster, 0, run.room));
            fall(projectile);
            return true;
        }
        boolean caught = run.age <= moment;
        if (!caught && !SkillCaster.of(caster).pay(cost)) {
            return false;
        }
        run.held.add(new Held(projectile, speed.length(), caught ? power : 1));
        projectile.setDeltaMovement(Vec3.ZERO);
        projectile.setPos(place(caster, run.held.size() - 1, run.room));
        tell(caster, run, caught ? PalmPayload.State.CAUGHT : PalmPayload.State.SWALLOWED);
        return true;
    }

    /** Whether something that flies so comes from where they look. */
    private boolean isAhead(ServerPlayer caster, Vec3 speed) {
        return speed.lengthSqr() > 0 && -speed.normalize().dot(caster.getLookAngle()) >= Mth.cos(arc / 2 * Mth.DEG_TO_RAD);
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Flights {
        private Flights() {
        }

        /** After the shields and the blades, that stop it before the body. */
        @SubscribeEvent(priority = EventPriority.LOW)
        static void onImpact(ProjectileImpactEvent event) {
            if (!RUNS.isEmpty() && event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer caster) {
                Run run = RUNS.get(caster);
                if (run != null && run.effect.swallow(caster, run, event.getProjectile())) {
                    event.setCanceled(true);
                }
            }
        }

        /** Time does not pass for what is held. */
        @SubscribeEvent
        static void onTick(EntityTickEvent.Pre event) {
            if (!RUNS.isEmpty() && event.getEntity() instanceof Projectile projectile && isHeld(projectile)) {
                event.setCanceled(true);
            }
        }

        private static boolean isHeld(Projectile projectile) {
            for (Run run : RUNS.values()) {
                for (Held held : run.held) {
                    if (held.projectile == projectile) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
