package net.ctd.ctdmod.forge.weapon;

import static net.ctd.ctdmod.forge.weapon.Power.cone;
import static net.ctd.ctdmod.forge.weapon.Power.line;
import static net.ctd.ctdmod.forge.weapon.Power.zone;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.weapon.Power.Shots;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The 54 powers, and those under way on the server. They never change a block: what breaks is only drawn. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class WeaponPowers {
    /** Slowness that holds a target in place. */
    private static final int HELD = 9;
    /** How far above and below the caster a target can stand. */
    private static final float HEIGHT = 8;
    private static final float BEHIND_REACH = 8;

    /** Six ranks per kind of weapon, in the order of the enums. */
    private static final Power[] POWERS = {
            // sword
            line(5, 1, 1.6f).leap(1.5f, 0.1f).piercing(),
            line(13, 3.5f, 1.8f).stretch(1.5f).push(1.2f),
            zone(13, 7, 2.4f).scale(1.6f).stun(50).slow(80),
            line(16, 5, 3.4f).hits(4, 9).delay(3).pull(0.6f).piercing(),
            line(16, 6.5f, 3.4f).steps(0, 0, -2.8f, 2.4f, 2.4f, 4.2f, -2.6f, 6.4f, 3, 8.2f, -1.4f, 10.4f, 0.6f, 13).shadows().delay(28).lift(0.35f),
            zone(13, 9.5f, 5).hits(9, 4).delay(8).slow(60),
            // spear
            line(5, 1.2f, 1.6f).leap(1.1f, 0.05f).stun(15).piercing(),
            line(11, 1.8f, 1.8f).lift(0.9f),
            zone(13.5f, 8, 2.6f).scale(1.5f).hits(5, 6).slow(60),
            zone(9, 8, 3.4f).delay(14).leap(0.5f, 0.6f).push(1.2f).lift(0.5f).shots(Shots.DESTROYS),
            line(14, 5, 2.6f).hits(2, 13).delay(3).guard().push(1.6f).shots(Shots.RETURNS),
            zone(15.5f, 7, 5.5f).delay(30).lift(0.8f).push(0.8f),
            // sabre
            cone(4.5f, 70, 1.4f).fire(4).push(1.1f),
            line(11, 1.8f, 1.8f).fire(6).hits(3, 8),
            cone(18, 35, 2.4f).scale(1.4f).fire(8).hits(3, 6),
            cone(19, 60, 3.2f).hits(3, 7).delay(4).fire(8).push(0.3f).shots(Shots.DESTROYS),
            zone(4, 6.5f, 3).steps(0, 0, 2.9f, 1.4f, -1.8f, 2.6f, 1.6f, 4.6f, -2.6f, 6, 0.5f, 7.6f).shadows().hits(4, 5).delay(8),
            zone(10.5f, 7.5f, 5).fire(10).hits(5, 6).delay(8).push(0.2f),
            // axe
            cone(4, 50, 1.6f).stun(30),
            line(12, 2.2f, 1.8f).lift(1),
            zone(10.5f, 8, 2.8f).scale(1.4f).leap(0, 0.7f).stun(30).push(0.6f),
            zone(0, 9, 3.4f).hits(5, 7).delay(6).slow(60).piercing(),
            zone(6, 5, 3).delay(12).guard().leap(0.1f, 0.5f).stun(40),
            line(14, 5, 5.5f).delay(24).stun(40).lift(0.6f),
            // bow
            line(20, 0.9f, 2.2f).stretch(3).piercing(),
            zone(10.6f, 5, 2).scale(1.4f).hits(4, 6).slow(80),
            zone(13.5f, 7.5f, 3).scale(1.5f).hits(6, 6).fire(5),
            line(30, 3, 3.8f).hits(2, 8).delay(8).piercing().fire(6).push(0.8f),
            zone(11.8f, 7, 3.6f).hits(9, 3).delay(4).blind(40),
            zone(11, 5.5f, 5.5f).hits(3, 6).delay(20).piercing().stun(30),
            // gauntlets
            line(4.5f, 1.3f, 1.8f).leap(0.9f, 0.15f).hits(3, 4),
            zone(0, 7.5f, 1.8f).scale(1.5f).lift(0.8f).push(0.8f),
            zone(0, 9, 2.6f).scale(1.6f).hits(3, 8).push(0.7f).slow(40),
            cone(16, 35, 3.4f).delay(8).dispel().push(1.2f).piercing(),
            line(16, 4.5f, 3).delay(16).push(2.6f).lift(0.3f),
            zone(9, 6.5f, 5.5f).hits(2, 10).delay(14).stun(50),
            // dagger
            zone(3, 2.5f, 2).behind().poison(100),
            zone(0, 6, 1).scale(1.3f).hits(4, 8).poison(120).blind(80).hide(120),
            line(11, 4, 2.6f).steps(0, 0, -2.5f, 2.2f, 1.5f, 3.4f, -1.9f, 5.6f, 2.2f, 6.8f, -0.5f, 9).hits(2, 10),
            zone(9, 8.5f, 3.2f).hits(4, 8).delay(6).blind(80),
            zone(3, 3, 3.4f).delay(8).guard().behind().poison(120),
            zone(10.5f, 7, 5).hits(5, 6).delay(8).blind(60).slow(80),
            // fan
            cone(8, 40, 0.8f).push(2).shots(Shots.RETURNS),
            zone(9, 4.5f, 1.8f).scale(1.3f).pull(0.6f).lift(0.5f).hits(4, 6),
            zone(11.7f, 8, 2.6f).scale(1.3f).pull(0.5f).lift(0.6f).hits(6, 6),
            zone(0, 9.5f, 2.4f).hits(2, 20).delay(4).levitate(20).shots(Shots.RETURNS),
            zone(0, 7, 0.6f).heal(10).stun(100),
            zone(0, 10, 5).levitate(20).hits(5, 8).delay(4).shots(Shots.RETURNS),
            // scythe
            cone(4.5f, 85, 1.4f).drain(0.35f),
            zone(6.2f, 4, 1.6f).stun(50).pull(0.8f),
            zone(0, 8, 2.4f).scale(1.5f).hits(6, 6).drain(0.25f),
            zone(0, 9, 3.2f).delay(20).execute(0.2f).piercing(),
            zone(6.5f, 6, 1.8f).linked().hits(3, 8).delay(6),
            cone(16, 80, 5).delay(20).execute(0.25f).drain(0.2f)};

    private static final List<Cast> RUNNING = new ArrayList<>();

    private WeaponPowers() {
    }

    public static Power of(int code) {
        return POWERS[code];
    }

    /** Starts the power of a weapon, unless one is already under way. */
    public static boolean cast(ServerPlayer caster, SpiritWeaponItem weapon) {
        if (caster.isSpectator() || running(caster) != null) {
            return false;
        }
        Cast cast = new Cast(caster, weapon);
        RUNNING.add(cast);
        cast.tell(false);
        return true;
    }

    static boolean canHurt(ServerPlayer caster, LivingEntity target) {
        return target != caster && target.isAlive() && !target.isSpectator() && !target.isAlliedTo(caster)
                && !(target instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID()))
                && !(target instanceof Player other && !caster.canHarmPlayer(other));
    }

    public static boolean casts(Entity caster) {
        return !RUNNING.isEmpty() && running(caster) != null;
    }

    private static Cast running(Entity caster) {
        for (Cast cast : RUNNING) {
            if (cast.caster == caster) {
                return cast;
            }
        }
        return null;
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (!RUNNING.isEmpty()) {
            RUNNING.removeIf(cast -> !cast.tick());
        }
    }

    @SubscribeEvent
    static void onStopped(ServerStoppedEvent event) {
        RUNNING.clear();
    }

    @SubscribeEvent
    static void onDamage(LivingIncomingDamageEvent event) {
        Cast cast = RUNNING.isEmpty() ? null : running(event.getEntity());
        if (cast != null && cast.power.guard && cast.age < cast.strike && event.getSource().getEntity() != null) {
            cast.stored += event.getAmount();
            event.setCanceled(true);
        }
    }

    /** One power under way. */
    private static final class Cast {
        private final ServerPlayer caster;
        private final ServerLevel level;
        private final int code;
        private final Power power;
        private final float weaponDamage;
        private final int strike;
        private final int end;
        private Vec3 origin;
        private float yaw;
        private int age;
        private float stored;

        private Cast(ServerPlayer caster, SpiritWeaponItem weapon) {
            this.caster = caster;
            this.level = caster.serverLevel();
            this.code = weapon.code();
            this.power = of(code);
            this.weaponDamage = SpiritWeaponItem.strike(weapon.kind(), weapon.rank());
            this.strike = weapon.rank().strikeTick();
            this.end = weapon.rank().powerTicks();
            here();
        }

        private void here() {
            origin = caster.position();
            yaw = caster.getYRot();
        }

        private void tell(boolean struck) {
            if (caster.connection.hasChannel(PowerPayload.TYPE)) {                  // not the made-up players of the tests
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(caster, new PowerPayload(caster.getId(), code, struck, origin, yaw));
            }
        }

        /** Where a point of the frame of the caster is in the world. */
        private Vec3 world(float x, float z) {
            float sin = Mth.sin(yaw * Mth.DEG_TO_RAD);
            float cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
            return origin.add(x * cos - z * sin, 0, x * sin + z * cos);
        }

        /** @return whether it goes on */
        private boolean tick() {
            if (caster.isRemoved() || caster.isDeadOrDying() || caster.serverLevel() != level) {
                return false;
            }
            age++;
            int since = age - strike;
            if (since == 0) {
                here();
                tell(true);
                move();
            }
            if (since >= 0) {
                int step = since / Power.STEP_TICKS;
                if (since % Power.STEP_TICKS == 0 && step > 0 && 2 * step < power.steps.length && (!power.shadows || 2 * step + 2 == power.steps.length)) {
                    blink(world(power.steps[2 * step], power.steps[2 * step + 1]), caster.getYRot() + (power.shadows ? 180 : 0));
                }
                shots();
                int landed = since - delay();
                if (landed >= 0 && landed % power.interval == 0 && landed / power.interval < power.hits) {
                    hit(landed / power.interval);
                    if (landed / power.interval == power.hits - 1) {
                        Domains.open(caster, code);
                    }
                }
            }
            return age < end;
        }

        /** The drawing needs a moment to reach its targets. */
        private int delay() {
            if (power.delay >= 0) {
                return power.delay;
            }
            return power.shape == Power.Shape.CONE && power.a < 6 || power.behind ? 2 : 6;
        }

        private void move() {
            if (power.leap != 0 || power.rise != 0) {
                Vec3 ahead = world(0, 1).subtract(origin);
                caster.setDeltaMovement(ahead.scale(power.leap).add(0, power.rise, 0));
                caster.hurtMarked = true;
            }
            if (power.behind) {
                level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(BEHIND_REACH), this::canHurt).stream()
                        .filter(target -> target.position().subtract(origin).normalize().dot(world(0, 1).subtract(origin)) > 0.6)
                        .min(Comparator.comparingDouble(caster::distanceToSqr))
                        .ifPresent(target -> {
                            Vec3 away = target.position().subtract(origin).multiply(1, 0, 1).normalize();
                            blink(target.position().add(away.scale(1.2 + target.getBbWidth() / 2)), yaw + 180);
                            origin = target.position().subtract(world(0, power.a).subtract(origin));   // the strike follows the target
                        });
            }
            if (power.hide > 0) {
                caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, power.hide, 0, false, false));
            }
            if (power.heal > 0) {
                for (Player friend : level.getEntitiesOfClass(Player.class, new AABB(origin, origin).inflate(power.b))) {
                    friend.heal(power.heal);
                    friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                }
            }
        }

        /** Moves the caster there if there is room, on the ground just above or below. */
        private void blink(Vec3 to, float turned) {
            for (int up : new int[] {0, 1, -1, 2, -2}) {
                Vec3 place = to.add(0, up, 0);
                AABB room = caster.getDimensions(caster.getPose()).makeBoundingBox(place);
                if (level.hasChunkAt(net.minecraft.core.BlockPos.containing(place)) && level.noCollision(caster, room)) {
                    caster.connection.teleport(place.x, place.y, place.z, turned, caster.getXRot());
                    caster.fallDistance = 0;
                    return;
                }
            }
        }

        private boolean canHurt(LivingEntity target) {
            return WeaponPowers.canHurt(caster, target);
        }

        private boolean contains(Entity target) {
            Vec3 to = target.position().subtract(origin);
            if (Math.abs(to.y) > HEIGHT) {
                return false;
            }
            float sin = Mth.sin(yaw * Mth.DEG_TO_RAD);
            float cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
            double x = to.x * cos + to.z * sin;
            double z = to.z * cos - to.x * sin;
            double margin = target.getBbWidth() / 2;
            return switch (power.shape) {
                case LINE -> z > -margin && z < power.a + margin && Math.abs(x) < power.b + margin;
                case CONE -> Math.hypot(x, z) < power.a + margin && Math.abs(Mth.atan2(x, z)) * Mth.RAD_TO_DEG < power.b + 10;
                case ZONE -> Math.hypot(x, z - power.a) < power.b + margin;
            };
        }

        private <T extends Entity> List<T> inside(Class<T> type, java.util.function.Predicate<T> who) {
            double reach = power.a + power.b + 2;
            return level.getEntitiesOfClass(type, new AABB(origin, origin).inflate(reach, HEIGHT, reach), e -> who.test(e) && contains(e));
        }

        private void shots() {
            if (power.shots == Shots.IGNORES) {
                return;
            }
            for (Projectile shot : inside(Projectile.class, p -> p.getOwner() != caster)) {
                if (power.shots == Shots.DESTROYS) {
                    shot.discard();
                } else {
                    Vec3 speed = shot.getDeltaMovement();
                    shot.setDeltaMovement(speed.scale(-1.2));
                    shot.setOwner(caster);
                    shot.hurtMarked = true;
                }
            }
        }

        private void hit(int index) {
            List<LivingEntity> targets = inside(LivingEntity.class, this::canHurt);
            Vec3 middle = power.shape == Power.Shape.ZONE ? world(0, power.a) : origin;
            float amount = weaponDamage * power.damage / power.hits + (index == 0 ? stored : 0);
            if (power.linked) {
                amount *= 1 + 0.25f * Math.min(8, targets.size() - 1);
            }
            DamageSource source = power.piercing ? level.damageSources().indirectMagic(caster, caster) : level.damageSources().playerAttack(caster);
            for (LivingEntity target : targets) {
                if (power.dispel) {
                    target.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(e -> e.value().isBeneficial()).toList()
                            .forEach(target::removeEffect);
                }
                float before = target.getHealth();
                target.invulnerableTime = 0;
                boolean weak = before < target.getMaxHealth() * power.execute && !target.getType().is(Tags.EntityTypes.BOSSES);
                if (target.hurt(source, weak ? before * 20 : amount) && power.drain > 0) {
                    caster.heal((before - Math.max(0, target.getHealth())) * power.drain);
                }
                shake(target, middle);
            }
        }

        /** Everything but the damage. */
        private void shake(LivingEntity target, Vec3 middle) {
            Vec3 out = target.position().subtract(middle).multiply(1, 0, 1).normalize();
            double hold = 1 - Mth.clamp(target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), 0, 1);
            Vec3 speed = out.scale(power.push - power.pull).add(0, power.lift, 0).scale(hold);
            if (speed.lengthSqr() > 0) {
                target.setDeltaMovement(target.getDeltaMovement().scale(0.4).add(speed));
                target.hurtMarked = true;
            }
            if (power.fire > 0) {
                target.igniteForSeconds(power.fire);
            }
            effect(target, MobEffects.MOVEMENT_SLOWDOWN, power.stun, HELD);
            effect(target, MobEffects.WEAKNESS, power.stun, HELD);
            effect(target, MobEffects.MOVEMENT_SLOWDOWN, power.slow, 2);
            effect(target, MobEffects.POISON, power.poison, 1);
            effect(target, MobEffects.BLINDNESS, power.blind, 0);
            effect(target, MobEffects.LEVITATION, power.levitate, 1);
        }

        private void effect(LivingEntity target, Holder<MobEffect> effect, int ticks, int strength) {
            if (ticks > 0) {
                target.addEffect(new MobEffectInstance(effect, ticks, strength), caster);
            }
        }
    }
}
