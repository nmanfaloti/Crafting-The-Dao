package net.ctd.ctdmod.formation.effect;

import java.util.Comparator;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.DomeShape;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.mixin.ShulkerBulletAccessor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Makes projectiles coming from outside bounce off the dome of a {@link CelestialShieldEffect}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class ShieldProjectileHandler {
    public static final TagKey<EntityType<?>> REPELLED = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "repelled_by_shield"));

    /** Saved on a projectile that already used the energy of a shield. */
    private static final String TAG_PAID = CTDMod.MODID + ":repelled_by_shield";

    /** Share of its speed a projectile keeps. */
    private static final double KEPT_SPEED = 0.5;
    /** Slowest speed away from the dome, in blocks per tick, so that nothing comes to rest on it. */
    private static final double MIN_SPEED_AWAY = 0.25;
    /** Spread of the bounces, as for the shot of a bow. It makes what falls straight on the top roll off. */
    private static final float SPREAD = 6;
    /** Distance from the dome after a bounce. */
    private static final double GAP = 0.05;
    private static final int SPARKS = 8;
    private static final double SPARK_SPEED = 0.15;

    private ShieldProjectileHandler() {
    }

    /** The place where a projectile meets a shield. The position and the normal are those of the dome. */
    private record Contact(ActiveFormation shield, Vec3 position, Vec3 normal) {
    }

    /** What stands behind the dome is not hit: the projectile bounces at the end of its tick. */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!canBeRepelled(projectile)) {
            return;
        }
        Vec3 from = projectile.position();
        Vec3 to = from.add(projectile.getDeltaMovement());
        Optional<Contact> contact = findContact(projectile, from, to);
        if (contact.isPresent()
                && from.distanceToSqr(contact.get().position()) < distanceToHit(event.getRayTraceResult(), from, to)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Projectile projectile && canBeRepelled(projectile)) {
            Vec3 from = new Vec3(projectile.xo, projectile.yo, projectile.zo);
            findContact(projectile, from, projectile.position()).ifPresent(contact -> repel(projectile, contact));
        }
    }

    private static boolean canBeRepelled(Projectile projectile) {
        return !projectile.level().isClientSide() && !projectile.isRemoved() && !isComingBack(projectile)
                && projectile.getType().is(REPELLED);
    }

    /** A trident coming back to its thrower goes through everything, the dome too. */
    private static boolean isComingBack(Projectile projectile) {
        return projectile instanceof AbstractArrow arrow && arrow.isNoPhysics();
    }

    /** The first shield met on the way. */
    private static Optional<Contact> findContact(Projectile projectile, Vec3 from, Vec3 to) {
        return FormationManager.onTheWay(projectile.level(), from, to).stream()
                .filter(formation -> formation.formation().effect() instanceof CelestialShieldEffect)
                .flatMap(shield -> contactWith(shield, from, to).stream())
                .min(Comparator.comparingDouble(contact -> from.distanceToSqr(contact.position())));
    }

    private static Optional<Contact> contactWith(ActiveFormation shield, Vec3 from, Vec3 to) {
        DomeShape dome = DomeShape.of(shield.shape().radius());
        Vec3 center = Vec3.atBottomCenterOf(shield.shape().core());
        return dome.entry(from.subtract(center), to.subtract(center))
                .map(point -> new Contact(shield, point.add(center), dome.normal(point)));
    }

    /** Squared distance to what is hit. The location of an entity hit is not on the way, but at its feet. */
    private static double distanceToHit(HitResult hit, Vec3 from, Vec3 to) {
        if (hit instanceof EntityHitResult entityHit) {
            return entityHit.getEntity().getBoundingBox().clip(from, to).orElse(hit.getLocation()).distanceToSqr(from);
        }
        return hit.getLocation().distanceToSqr(from);
    }

    private static void repel(Projectile projectile, Contact contact) {
        Vec3 normal = contact.normal();
        Vec3 speed = projectile.getDeltaMovement();
        // Mirrored by the dome, then slowed down
        Vec3 away = speed.subtract(normal.scale(2 * speed.dot(normal))).scale(KEPT_SPEED);
        away = away.add(normal.scale(Math.max(0, MIN_SPEED_AWAY - away.dot(normal))));
        projectile.setPos(contact.position().add(normal.scale(GAP)));
        projectile.shoot(away.x, away.y, away.z, (float) away.length(), SPREAD);
        if (projectile instanceof ShulkerBullet bullet) {
            loseTarget((ShulkerBulletAccessor) bullet);
        }
        showBounce((ServerLevel) projectile.level(), contact.position());
        useEnergy(projectile, contact.shield());
    }

    /** Otherwise the bullet would come back again and again. */
    private static void loseTarget(ShulkerBulletAccessor bullet) {
        bullet.ctdmod$setFinalTarget(null);
        bullet.ctdmod$setTargetId(null);
    }

    private static void showBounce(ServerLevel level, Vec3 position) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, position.x, position.y, position.z, SPARKS, 0, 0, 0,
                SPARK_SPEED);
        level.playSound(null, position.x, position.y, position.z, SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.BLOCKS, 1f, 1f);
    }

    /** Each projectile uses energy once, however many times it bounces. */
    private static void useEnergy(Projectile projectile, ActiveFormation shield) {
        CompoundTag data = projectile.getPersistentData();
        if (!data.getBoolean(TAG_PAID)) {
            data.putBoolean(TAG_PAID, true);
            shield.useEnergy(((CelestialShieldEffect) shield.formation().effect()).energyPerProjectile());
        }
    }
}
