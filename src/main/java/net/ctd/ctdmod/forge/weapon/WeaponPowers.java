package net.ctd.ctdmod.forge.weapon;

import net.ctd.ctdmod.combat.CombatQi;
import net.minecraft.network.chat.Component;
import static net.ctd.ctdmod.forge.weapon.Power.line;
import static net.ctd.ctdmod.forge.weapon.Power.zone;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The powers of the weapons, and those under way on the server. They never change a block: what breaks is only drawn. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class WeaponPowers {
    /** Slowness that holds a target in place. */
    private static final int HELD = 9;
    /** How far above and below the caster a target can stand. */
    private static final float HEIGHT = 8;
    /** Ticks between the strike and the first hit, when the power says nothing. */
    private static final int USUAL_DELAY = 6;

    /** By the code of the weapon. */
    private static final Map<Integer, Power> POWERS = Map.of(
            SpiritWeaponItem.code(WeaponKind.SWORD, WeaponRank.MORTAL), line(5, 1, 1.6f).leap(1.5f, 0.1f).piercing(),
            SpiritWeaponItem.code(WeaponKind.SPEAR, WeaponRank.MORTAL), line(5, 1.2f, 1.6f).leap(1.1f, 0.05f).stun(15).piercing(),
            SpiritWeaponItem.code(WeaponKind.GAUNTLETS, WeaponRank.MORTAL), line(4.5f, 1.3f, 1.8f).leap(0.9f, 0.15f).hits(3, 4),
            SpiritWeaponItem.code(WeaponKind.SWORD, WeaponRank.PRIMORDIAL), zone(13, 9.5f, 5).hits(9, 4).delay(8).slow(60).qi(0.12f));

    private static final List<Cast> RUNNING = new ArrayList<>();

    private WeaponPowers() {
    }

    public static Power of(int code) {
        return POWERS.get(code);
    }

    /** Starts the power of a weapon, unless one is already under way. */
    public static boolean cast(ServerPlayer caster, SpiritWeaponItem weapon) {
        if (caster.isSpectator() || running(caster) != null) {
            return false;
        }
        if (!CombatQi.canPay(caster, of(weapon.code()).qi)) {
            caster.displayClientMessage(Component.translatable("message.ctdmod.combat.no_qi"), true);
            return false;
        }
        CombatQi.spend(caster, of(weapon.code()).qi);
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
                int landed = since - delay();
                if (landed >= 0 && landed % power.interval == 0 && landed / power.interval < power.hits) {
                    hit();
                    if (landed / power.interval == power.hits - 1) {
                        Domains.open(caster, code);
                    }
                }
            }
            return age < end;
        }

        /** The drawing needs a moment to reach its targets. */
        private int delay() {
            return power.delay >= 0 ? power.delay : USUAL_DELAY;
        }

        private void move() {
            if (power.leap != 0 || power.rise != 0) {
                Vec3 ahead = world(0, 1).subtract(origin);
                caster.setDeltaMovement(ahead.scale(power.leap).add(0, power.rise, 0));
                caster.hurtMarked = true;
            }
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
                case ZONE -> Math.hypot(x, z - power.a) < power.b + margin;
            };
        }

        private List<LivingEntity> targets() {
            double reach = power.a + power.b + 2;
            return level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(reach, HEIGHT, reach), e -> canHurt(caster, e) && contains(e));
        }

        private void hit() {
            float amount = weaponDamage * power.damage / power.hits;
            DamageSource source = power.piercing ? level.damageSources().indirectMagic(caster, caster) : level.damageSources().playerAttack(caster);
            for (LivingEntity target : targets()) {
                target.invulnerableTime = 0;
                target.hurt(source, amount);
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, power.stun, HELD);
                effect(target, MobEffects.WEAKNESS, power.stun, HELD);
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, power.slow, 2);
            }
        }

        private void effect(LivingEntity target, Holder<MobEffect> effect, int ticks, int strength) {
            if (ticks > 0) {
                target.addEffect(new MobEffectInstance(effect, ticks, strength), caster);
            }
        }
    }
}
