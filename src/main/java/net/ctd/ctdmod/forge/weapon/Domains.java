package net.ctd.ctdmod.forge.weapon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The domains primordial weapons open after their power: a sphere with laws of its own, which favour its owner. No block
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
    /** Scythe: part of the damage given back as health, and part of its health under which a target dies. */
    private static final float DRAIN = 0.15f;
    private static final float REAPED = 0.15f;
    /** Sword: a second blade falls a moment after each blow, for a part of its damage. */
    private static final float SECOND_BLADE = 0.35f;
    public static final int BLADE_FALLS = 7;
    /** Spear and axe: blocks of reach, and how little the owner can be pushed. */
    private static final float REACH = 2;
    private static final int BURN_SECONDS = 5;
    /** Axe: what those around the target take of the blow, and how near they stand. */
    private static final float SHAKEN = 0.4f;
    private static final float QUAKE = 3.5f;
    /** Bow: an arrow comes out of a rift that far from the one its archer aims at, within that angle (its cosine). */
    private static final double RIFT = 3;
    private static final double AIMED = 0.94;
    /** Gauntlets: each blow of a series is stronger than the last. */
    private static final float SERIES = 0.12f;
    private static final int SERIES_MOST = 10;
    private static final int SERIES_TICKS = 50;
    /** Dagger: strength of a blow from behind, and how long its owner is seen after a blow. */
    private static final float BACKSTAB = 2;
    private static final int SEEN_TICKS = 40;
    /** The sure hit: now and then the domain itself strikes the enemies it holds, a few at a time. */
    private static final int SURE_EVERY = 30;
    private static final int SURE_FROM = 40;
    private static final float SURE_DAMAGE = 4;
    private static final int SURE_MOST = 8;
    /** Its barrier: whoever is that near to it from inside is thrown back. */
    private static final double BARRIER = 1.5;
    private static final ResourceLocation GIFT = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "weapon_domain");

    private static final class Domain {
        private final ServerPlayer owner;
        private final ServerLevel level;
        private final int code;
        private final Vec3 centre;
        private final float yaw;
        private int age;
        private int series;
        private int lastBlow = -SEEN_TICKS;

        private Domain(ServerPlayer owner, int code) {
            this.owner = owner;
            this.level = owner.serverLevel();
            this.code = code;
            this.centre = owner.position();
            this.yaw = owner.getYRot();
        }

        private WeaponKind kind() {
            return WeaponKind.values()[code / 6];
        }

        /** What the owner receives besides strength and speed; the attributes leave with them. */
        private void bless(boolean home) {
            switch (kind()) {
                case SPEAR -> {
                    give(Attributes.ENTITY_INTERACTION_RANGE, home ? REACH : 0);
                    effect(home, MobEffects.JUMP, 2);
                }
                case SABRE -> effect(home, MobEffects.FIRE_RESISTANCE, 0);
                case AXE -> {
                    give(Attributes.KNOCKBACK_RESISTANCE, home ? 1 : 0);
                    effect(home, MobEffects.DAMAGE_RESISTANCE, 1);
                }
                case DAGGER -> {
                    if (age - lastBlow >= SEEN_TICKS) {
                        effect(home, MobEffects.INVISIBILITY, 0);
                    }
                }
                case FAN -> {
                    effect(home, MobEffects.JUMP, 2);
                    effect(home, MobEffects.SLOW_FALLING, 0);
                }
                default -> { }
            }
        }

        private void effect(boolean home, Holder<MobEffect> effect, int level) {
            if (home) {
                owner.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, level, true, false, true));
            }
        }

        private void give(Holder<Attribute> attribute, double amount) {
            AttributeInstance own = owner.getAttribute(attribute);
            own.removeModifier(GIFT);
            if (amount > 0) {
                own.addTransientModifier(new AttributeModifier(GIFT, amount, AttributeModifier.Operation.ADD_VALUE));
            }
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
            int delay = kind() == WeaponKind.SWORD ? BLADE_FALLS : 2;
            prey().stream().limit(SURE_MOST).forEach(target -> {
                ECHOES.add(new Echo(this, target, SURE_DAMAGE, level.getGameTime() + delay));
                show(target);
            });
        }

        /** @return whether it goes on */
        private boolean tick() {
            boolean lost = owner.isRemoved() || owner.isDeadOrDying() || owner.serverLevel() != level;
            if (lost && age < TICKS - CLOSING) {
                age = TICKS - CLOSING;
                tell();
                bless(false);
                return false;
            }
            if (age % REMIND_EVERY == 0) {
                tell();
            }
            if (age % EFFECT_EVERY == 0 && age < TICKS - CLOSING) {
                bless(holds(owner));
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
            } else if (age == TICKS - CLOSING) {
                bless(false);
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
        return code % 6 == WeaponRank.PRIMORDIAL.ordinal();
    }

    /** Opens the domain of a weapon around its owner, in place of the one they had. */
    static void open(ServerPlayer owner, int code) {
        if (exists(code)) {
            OPEN.removeIf(domain -> {
                if (domain.owner == owner) {
                    domain.bless(false);
                }
                return domain.owner == owner;
            });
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
    static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Domain domain = home(event.getSource().getEntity(), target);
        if (domain == null || echoing) {
            return;
        }
        switch (domain.kind()) {
            case SCYTHE -> {
                if (target.getHealth() < REAPED * target.getMaxHealth() && !target.getType().is(Tags.EntityTypes.BOSSES)) {
                    event.setAmount(Math.max(event.getAmount(), 20 * target.getMaxHealth()));
                }
            }
            case GAUNTLETS -> {
                int before = domain.age - domain.lastBlow <= SERIES_TICKS ? domain.series : 0;
                event.setAmount(event.getAmount() * (1 + SERIES * before));
            }
            case DAGGER -> {
                Vec3 way = target.position().subtract(domain.owner.position()).multiply(1, 0, 1).normalize();
                if (way.dot(Vec3.directionFromRotation(0, target.getYRot())) > 0.3) {
                    event.setAmount(event.getAmount() * BACKSTAB);
                    domain.show(target);
                }
            }
            default -> { }
        }
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        Domain domain = home(event.getSource().getEntity(), target);
        if (domain == null || echoing || event.getNewDamage() <= 0) {
            return;
        }
        switch (domain.kind()) {
            // no more than the health it had: what kills far beyond it must not heal far beyond it
            case SCYTHE -> domain.owner.heal(DRAIN * Math.min(event.getNewDamage(), target.getMaxHealth()));
            case SWORD -> {
                ECHOES.add(new Echo(domain, target, SECOND_BLADE * event.getNewDamage(), domain.level.getGameTime() + BLADE_FALLS));
                domain.show(target);
            }
            case SABRE -> target.igniteForSeconds(BURN_SECONDS);
            case AXE -> {
                for (LivingEntity near : domain.level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(QUAKE),
                        e -> e != target && WeaponPowers.canHurt(domain.owner, e))) {
                    ECHOES.add(new Echo(domain, near, SHAKEN * event.getNewDamage(), domain.level.getGameTime() + 1));
                }
                domain.show(target);
            }
            case GAUNTLETS -> domain.series = domain.age - domain.lastBlow <= SERIES_TICKS ? Math.min(SERIES_MOST, domain.series + 1) : 1;
            case DAGGER -> domain.owner.removeEffect(MobEffects.INVISIBILITY);
            default -> { }
        }
        domain.lastBlow = domain.age;
    }

    /** Whoever fights above the clouds does not fall hard. */
    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        if (at(event.getEntity(), WeaponKind.SPEAR) != null) {
            event.setCanceled(true);
        }
    }

    /** The domain of that kind where its owner stands. */
    @Nullable
    private static Domain at(@Nullable Entity owner, WeaponKind kind) {
        for (Domain domain : OPEN) {
            if (domain.owner == owner && domain.kind() == kind && domain.holds(owner)) {
                return domain;
            }
        }
        return null;
    }

    /** In the domain of the bow, distance is nothing: the arrow comes out right before the one its archer aims at. */
    @SubscribeEvent
    static void onArrow(EntityJoinLevelEvent event) {
        if (OPEN.isEmpty() || event.loadedFromDisk() || !(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof ServerPlayer archer)) {
            return;
        }
        Domain domain = at(archer, WeaponKind.BOW);
        if (domain == null) {
            return;
        }
        Vec3 eye = archer.getEyePosition();
        Vec3 look = archer.getLookAngle();
        LivingEntity aimed = domain.level.getEntitiesOfClass(LivingEntity.class, new AABB(domain.centre, domain.centre).inflate(RADIUS),
                        e -> domain.holds(e) && WeaponPowers.canHurt(archer, e) && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > AIMED).stream()
                .max(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look))).orElse(null);
        if (aimed == null || aimed.distanceToSqr(archer) < 4 * RIFT * RIFT) {
            return;
        }
        Vec3 middle = aimed.getBoundingBox().getCenter();
        Vec3 from = middle.add(eye.subtract(middle).normalize().scale(RIFT));
        double speed = arrow.getDeltaMovement().length();
        arrow.setPos(from);
        arrow.setDeltaMovement(middle.subtract(from).normalize().scale(speed));
        domain.show(aimed);
    }

    /** The string is pulled twice as fast; the client of the archer does the same. */
    @SubscribeEvent
    static void onDraw(LivingEntityUseItemEvent.Tick event) {
        if (!event.getEntity().level().isClientSide && at(event.getEntity(), WeaponKind.BOW) != null) {
            quicken(event);
        }
    }

    public static void quicken(LivingEntityUseItemEvent.Tick event) {
        if (event.getItem().getItem() instanceof SpiritWeaponItem weapon && weapon.kind() == WeaponKind.BOW) {
            event.setDuration(event.getDuration() - 1);
        }
    }

    /** The wind of the fan sends back what is thrown at its owner, where they look. */
    @SubscribeEvent
    static void onProjectile(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!OPEN.isEmpty() && event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer player
                && projectile.getOwner() != player && at(player, WeaponKind.FAN) != null) {
            event.setCanceled(true);
            double speed = projectile.getDeltaMovement().length();
            projectile.deflect((thrown, by, random) -> {
                thrown.setDeltaMovement(player.getLookAngle().scale(speed));
                thrown.hasImpulse = true;
            }, player, player, true);
        }
    }
}
