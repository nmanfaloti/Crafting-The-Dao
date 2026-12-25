package net.ctd.ctdmod.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The domain a primordial weapon opens after its power: a sphere with laws of its own, which favour its owner. No block
 * changes, only what is seen.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Domains {
    public static final int TICKS = 300;
    /** The last of them, when it falls apart. */
    public static final int CLOSING = 24;
    public static final float RADIUS = 24;
    private static final int REMIND_EVERY = 20;
    private static final double SEEN_FROM = 160;
    /** Effects are given again before they end, and hardly outlive the domain. */
    private static final int EFFECT_EVERY = 10;
    private static final int EFFECT_TICKS = 30;
    /** A second blade falls a moment after each blow, for a part of its damage. */
    private static final float SECOND_BLADE = 0.35f;
    public static final int BLADE_FALLS = 7;
    /** The sure hit: now and then the domain itself strikes the enemies it holds, a few at a time. */
    private static final int SURE_EVERY = 30;
    private static final int SURE_FROM = 40;
    private static final float SURE_DAMAGE = 4;
    private static final int SURE_MOST = 8;
    /** Its barrier: whoever is that near to it from inside is thrown back. */
    private static final double BARRIER = 1.5;

    private static final class Domain {
        private final ServerPlayer owner;
        private final ServerLevel level;
        private final int code;
        private final Vec3 centre;
        private final float yaw;
        private int age;

        private Domain(ServerPlayer owner, int code) {
            this.owner = owner;
            this.level = owner.serverLevel();
            this.code = code;
            this.centre = owner.position();
            this.yaw = owner.getYRot();
        }

        private void show(LivingEntity target) {
            for (ServerPlayer player : level.players()) {
                if (player.position().distanceToSqr(centre) < SEEN_FROM * SEEN_FROM && player.connection.hasChannel(DomainStrikePayload.TYPE)) {
                    PacketDistributor.sendToPlayer(player, new DomainStrikePayload(target.getId(), code));
                }
            }
        }

        private boolean holds(Entity entity) {
            return entity.level() == level && entity.position().distanceToSqr(centre) < RADIUS * RADIUS;
        }

        private void tell() {
            DomainPayload payload = new DomainPayload(owner.getId(), code, centre, yaw, age);
            for (ServerPlayer player : level.players()) {
                if (player.position().distanceToSqr(centre) < SEEN_FROM * SEEN_FROM && player.connection.hasChannel(DomainPayload.TYPE)) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        /** Its enemies, not the animals and villagers who happen to be there. */
        private List<LivingEntity> prey() {
            return level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(RADIUS),
                    e -> (e instanceof Enemy || e instanceof Player) && holds(e) && WeaponPowers.canHurt(owner, e));
        }

        private void imprison() {
            for (LivingEntity target : prey()) {
                Vec3 inward = centre.subtract(target.position());
                if (inward.length() > RADIUS - BARRIER) {
                    target.setDeltaMovement(inward.normalize().scale(0.5));
                    target.hurtMarked = true;
                }
            }
        }

        private void sureHit() {
            prey().stream().limit(SURE_MOST).forEach(target -> {
                ECHOES.add(new Echo(this, target, SURE_DAMAGE, level.getGameTime() + BLADE_FALLS));
                show(target);
            });
        }

        /** @return whether it goes on */
        private boolean tick() {
            boolean lost = owner.isRemoved() || owner.isDeadOrDying() || owner.serverLevel() != level;
            if (lost && age < TICKS - CLOSING) {
                age = TICKS - CLOSING;
                tell();
                return false;
            }
            if (age % REMIND_EVERY == 0) {
                tell();
            }
            if (age % EFFECT_EVERY == 0 && age < TICKS - CLOSING) {
                if (holds(owner)) {
                    owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, EFFECT_TICKS, 1, true, false, true));
                    owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, EFFECT_TICKS, 1, true, false, true));
                }
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(RADIUS),
                        e -> holds(e) && WeaponPowers.canHurt(owner, e))) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EFFECT_TICKS, 1, true, false), owner);
                }
            }
            if (age < TICKS - CLOSING) {
                imprison();
                if (age >= SURE_FROM && age % SURE_EVERY == 0) {
                    sureHit();
                }
            }
            return ++age < TICKS;
        }
    }

    /** A blow the domain gives by itself, a moment after the one of its owner. */
    private record Echo(Domain domain, LivingEntity target, float amount, long at) {
    }

    private static final List<Domain> OPEN = new ArrayList<>();
    private static final List<Echo> ECHOES = new ArrayList<>();
    /** While the domain itself strikes: its blows call no others. */
    private static boolean echoing;

    private Domains() {
    }

    public static boolean exists(int code) {
        return SpiritWeaponItem.rank(code) == WeaponRank.PRIMORDIAL;
    }

    /** Opens the domain of a weapon around its owner, in place of the one they had. */
    static void open(ServerPlayer owner, int code) {
        if (exists(code)) {
            OPEN.removeIf(domain -> domain.owner == owner);
            OPEN.add(new Domain(owner, code));
        }
    }

    /** The domain where someone fights at home. */
    @Nullable
    private static Domain home(@Nullable Entity fighter, Entity target) {
        for (Domain domain : OPEN) {
            if (domain.owner == fighter && target != fighter && domain.holds(fighter) && domain.holds(target)) {
                return domain;
            }
        }
        return null;
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (!OPEN.isEmpty()) {
            OPEN.removeIf(domain -> !domain.tick());
        }
        if (!ECHOES.isEmpty()) {
            List<Echo> due = ECHOES.stream().filter(echo -> echo.at <= echo.domain.level.getGameTime()).toList();
            ECHOES.removeAll(due);
            due.forEach(echo -> strike(echo.domain, echo.target, echo.amount));
        }
    }

    @SubscribeEvent
    static void onStopped(ServerStoppedEvent event) {
        OPEN.clear();
        ECHOES.clear();
    }

    private static void strike(Domain domain, LivingEntity target, float amount) {
        if (!target.isAlive() || domain.owner.isRemoved()) {
            return;
        }
        Vec3 motion = target.getDeltaMovement();                                  // the domain does not push them out of itself
        echoing = true;
        try {
            target.invulnerableTime = 0;
            target.hurt(domain.level.damageSources().playerAttack(domain.owner), amount);
        } finally {
            echoing = false;
        }
        target.setDeltaMovement(motion);
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        Domain domain = home(event.getSource().getEntity(), target);
        if (domain == null || echoing || event.getNewDamage() <= 0) {
            return;
        }
        ECHOES.add(new Echo(domain, target, SECOND_BLADE * event.getNewDamage(), domain.level.getGameTime() + BLADE_FALLS));
        domain.show(target);
    }
}
