package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.MoonCut;
import net.ctd.ctdmod.client.combat.anim.Shock;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.feat.RiftWay;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Brings the {@link Shock}s of a movement into the world, in the light of the weapon that strikes. */
public final class Shocks {
    private static final int TICKS = 20;
    /** How far above the ground they may still be when their blow meets it, in blocks. */
    private static final double LANDS = 5;

    private Shocks() {
    }

    /** Where they stand, or will in an instant: someone who is watched lands a little late. */
    private static Vec3 under(LivingEntity body) {
        Vec3 feet = body.position();
        HitResult ground = body.level().clip(new ClipContext(feet.add(0, 0.1, 0), feet.subtract(0, LANDS, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body));
        return ground.getType() == HitResult.Type.MISS ? feet : ground.getLocation();
    }

    public static void show(LivingEntity body, Shock shock) {
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        Vec3 heading = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 at = body.position().add(heading.scale(shock.ahead())).add(0, shock.up(), 0);
        int rgb = BladeTrail.light(body);
        switch (shock.kind()) {
            case QUAKE -> {
                Vec3 ground = under(body);
                at = new Vec3(at.x, ground.y + shock.up(), at.z);
                BlockPos under = BlockPos.containing(at.x, ground.y - 0.2, at.z);
                if (!body.level().getBlockState(under).isAir()) {
                    WorldEffects.add(new QuakeShock(body.level(), at, under, shock.size(), rgb, BladeTrail.hasLight(body) ? rgb : 0));
                }
            }
            case WAVE -> {
                float climb = shock.climb() * Mth.DEG_TO_RAD;
                Vector3f way = heading.toVector3f().mul(Mth.cos(climb)).add(0, Mth.sin(climb), 0);
                WorldEffects.add(new WaveShock(at, way, shock.size(), rgb));
            }
            case DRAGON -> WorldEffects.add(new SkyDragon(body, shock.size(), BladeTrail.hasLight(body) ? rgb : SkyDragon.JADE));
            case MOON -> HarvestMoon.rise(body, at, shock.size());
            case HARVEST -> HarvestMoon.reap(body, at, shock.size());
            case SPARK -> WorldEffects.add(new GuardSpark(body, shock.size()));
            case STILL_MOON -> WorldEffects.add(new StillMoon(body, shock.size(), false));
            case MOON_CUT -> {
                WorldEffects.add(new StillMoon(body, shock.size(), true));
                MoonCut.seen(body);
            }
            case THREAD -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f aside = heading.toVector3f().cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new ThreadShock(at, heading.toVector3f(), aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD, rgb));
            }
            case GLINT -> WorldEffects.add(new ArrowGlint(body, shock.size()));
            case RING -> WorldEffects.add(new ArrowRing(body, at, heading.toVector3f(), shock.size(), rgb));
            case SHOT -> WorldEffects.add(ArrowFlight.seen(body, at, heading, shock.size()));
            case BLOSSOM -> WorldEffects.add(new BlossomShock(at, heading, shock.size()));
            case PETALS -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f aside = heading.toVector3f().cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new PetalCrescent(at, heading.toVector3f(), aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD));
            }
            case RIFT -> {
                float turned = yaw + shock.roll() * Mth.DEG_TO_RAD;
                Vec3 way = new Vec3(-Mth.sin(turned), 0, Mth.cos(turned));
                Vec3 from = RiftWay.next(body.level(), body, under(body), way, shock.ahead());
                if (from != null) {
                    WorldEffects.add(new RiftShock(body, from, way, shock.size()));
                }
            }
            case GASH -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f along = heading.toVector3f().cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new GashShock(at, heading.toVector3f(), along, shock.size()));
            }
            case PALM -> WorldEffects.add(new PalmShock(at, heading.toVector3f(), shock.size(), shock.far(), shock.roll() * Mth.DEG_TO_RAD));
            case RIPPLE -> WorldEffects.add(new RippleShock(body.level(), new Vec3(at.x, under(body).y, at.z), shock.size(), rgb));
            case LASH -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f aside = heading.toVector3f().cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new CrescentShock(at, heading.toVector3f(), aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD, PikeShock.CRIMSON));
                WorldEffects.add(new CrescentShock(at, heading.toVector3f(), aside, shock.size() * PikeShock.WITHIN, shock.arc() * Mth.DEG_TO_RAD, PikeShock.PALE));
            }
            case FLAME_WHEEL -> WorldEffects.add(new FlameWheelShock(new Vec3(at.x, under(body).y, at.z), shock.size()));
            case SPEAR_CROWN -> WorldEffects.add(new SpearCrownShock(new Vec3(at.x, under(body).y, at.z), shock.size()));
            case DRAGON_THRUST -> WorldEffects.add(new DragonThrustShock(at, heading.toVector3f(), shock.size(), shock.far()));
            case BLADE_LOTUS -> WorldEffects.add(new BladeLotusShock(new Vec3(at.x, under(body).y, at.z), shock.size(), shock.delay() * SharedConstants.TICKS_PER_SECOND));
            case PIKE -> WorldEffects.add(new PikeShock(body, heading.toVector3f(), shock));
            case HANDS -> WorldEffects.add(new HandsShock(body, shock));
            case INK -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vec3 aside = heading.cross(new Vec3(0, 1, 0)).scale(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new InkShock(at, heading, aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD));
            }
            case HUNG_CUTS -> WorldEffects.add(new HungCuts(at, heading.toVector3f(), shock.size(), shock.far(), shock.delay() * TICKS));
            case BLACK_ARC -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f aside = heading.toVector3f().cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new BlackArcShock(at, heading.toVector3f(), aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD));
            }
            case STAR_ARC -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f aside = heading.toVector3f().cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new StarArcShock(at, heading.toVector3f(), aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD));
            }
            case WATER -> WorldEffects.add(new WaterShock(new Vec3(at.x, under(body).y, at.z), shock.size()));
            case TWO_INKS -> WorldEffects.add(new TwoInksShock(body, shock));
            case SKY_BLADE -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f aside = heading.toVector3f().cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new SkyBladeShock(at, heading.toVector3f(), aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD));
            }
            case PLANTED_SWORD -> {
                Vec3 way = heading.yRot(-shock.roll() * Mth.DEG_TO_RAD);
                Vec3 foot = body.position().add(way.scale(shock.ahead()));
                WorldEffects.add(new PlantedSwordShock(body.level(), new Vec3(foot.x, under(body).y, foot.z), way.toVector3f().cross(0, 1, 0), shock.size()));
            }
            case PRESSURE -> WorldEffects.add(new PressureShock(under(body), shock.size()));
            case CRESCENT -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f way = heading.toVector3f();
                Vector3f aside = new Vector3f(way).cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new CrescentShock(at, way, aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD, rgb));
            }
        }
    }
}
