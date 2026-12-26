package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.InnerCorePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The cores of Qi that wait in bodies. A world without any has nothing to do. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class InnerCores {
    /** How far one is seen from, in blocks. */
    private static final double SEEN = 48;
    /** Where the heart is, as a share of the height of the body. */
    private static final double HEART = 0.7;

    private static final Map<ServerLevel, List<Core>> WAITING = new WeakHashMap<>();

    private static final class Core {
        private final ServerPlayer caster;
        private final LivingEntity target;
        private final InnerBlast blast;
        private final int rank;
        /** Where the palm went. */
        private final Vec3 way;
        private int left;

        private Core(ServerPlayer caster, LivingEntity target, InnerBlast blast, int rank) {
            this.caster = caster;
            this.target = target;
            this.blast = blast;
            this.rank = rank;
            Vec3 between = target.position().subtract(caster.position()).multiply(1, 0, 1);
            way = between.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, caster.getYRot()) : between.normalize();
            left = blast.delay();
        }

        private Vec3 heart() {
            return target.position().add(0, target.getBbHeight() * HEART, 0);
        }

        /** Tells whether it still waits. */
        private boolean tick(ServerLevel level) {
            if (target.level() != level || target.isRemoved() && !target.isDeadOrDying()) {
                tell(level, InnerCorePayload.GONE);
                return false;
            }
            boolean dead = target.isDeadOrDying();
            if (!dead && --left > 0) {
                return true;
            }
            tell(level, InnerCorePayload.BURST);
            if (dead) {
                splash(level);
            } else {
                blast.burst(caster, target, rank, 1);
            }
            return false;
        }

        /** The body is no more there to hold it. */
        private void splash(ServerLevel level) {
            float radius = blast.splash().radius();
            Vec3 heart = heart();
            level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius), other -> other != target && other.isAlive() && Blows.mayHit(caster, other)
                            && other.getBoundingBox().distanceToSqr(heart) <= radius * radius && sees(level, heart, other))
                    .forEach(other -> blast.burst(caster, other, rank, blast.splash().share()));
        }

        private boolean sees(ServerLevel level, Vec3 from, LivingEntity other) {
            return level.clip(new ClipContext(from, other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target))
                    .getType() == HitResult.Type.MISS;
        }

        private void tell(ServerLevel level, int fuse) {
            CTDNetworking.sendNear(level, heart(), SEEN, new InnerCorePayload(target.getId(), caster.getId(), heart(), way, fuse));
        }
    }

    private InnerCores() {
    }

    /** A second one from the same caster only takes the place of the first. */
    static void leave(ServerPlayer caster, LivingEntity target, InnerBlast blast, int rank) {
        ServerLevel level = caster.serverLevel();
        List<Core> cores = WAITING.computeIfAbsent(level, any -> new ArrayList<>());
        cores.removeIf(core -> core.target == target && core.caster.getUUID().equals(caster.getUUID()));
        Core core = new Core(caster, target, blast, rank);
        cores.add(core);
        core.tell(level, core.left);
    }

    public static boolean isIn(LivingEntity target) {
        return target.level() instanceof ServerLevel level && WAITING.getOrDefault(level, List.of()).stream().anyMatch(core -> core.target == target);
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (!WAITING.isEmpty() && event.getLevel() instanceof ServerLevel level) {
            tick(level);
        }
    }

    private static void tick(ServerLevel level) {
        List<Core> cores = WAITING.remove(level);
        if (cores == null) {
            return;
        }
        // what a burst sets off may leave new ones meanwhile
        List<Core> left = new ArrayList<>();
        for (Core core : cores) {
            if (core.tick(level)) {
                left.add(core);
            }
        }
        if (!left.isEmpty()) {
            WAITING.computeIfAbsent(level, any -> new ArrayList<>()).addAll(left);
        }
    }

    @SubscribeEvent
    static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            WAITING.remove(level);
        }
    }
}
