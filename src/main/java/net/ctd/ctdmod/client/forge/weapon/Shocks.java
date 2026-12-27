package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.MoonCut;
import net.ctd.ctdmod.client.combat.anim.Shock;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Brings the {@link Shock}s of a movement into the world, in the light of the weapon that strikes. */
public final class Shocks {
    private Shocks() {
    }

    public static void show(LivingEntity body, Shock shock) {
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        Vec3 heading = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 at = body.position().add(heading.scale(shock.ahead())).add(0, shock.up(), 0);
        int rgb = BladeTrail.light(body);
        switch (shock.kind()) {
            case QUAKE -> {
                BlockPos under = BlockPos.containing(at.x, body.getOnPos().getY(), at.z);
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
            case CRESCENT -> {
                float roll = shock.roll() * Mth.DEG_TO_RAD;
                Vector3f way = heading.toVector3f();
                Vector3f aside = new Vector3f(way).cross(0, 1, 0).mul(Mth.cos(roll)).add(0, Mth.sin(roll), 0);
                WorldEffects.add(new CrescentShock(at, way, aside, shock.size(), shock.arc() * Mth.DEG_TO_RAD, rgb));
            }
        }
    }
}
