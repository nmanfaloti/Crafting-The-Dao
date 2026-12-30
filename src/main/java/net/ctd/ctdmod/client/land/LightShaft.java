package net.ctd.ctdmod.client.land;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.particle.QiParticle;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** A ray of sun between the leaves, as tall as they are: it leans with the sun, turns to face the player, and fades when they walk into it. */
final class LightShaft extends QiParticle {
    private static final float NEAR = 3;
    private static final float CLEAR = 11;

    private final Vec3 up;
    private final float wide;
    private final float full;
    private float strength;

    private LightShaft(ClientLevel level, double x, double y, double z, double tall, SpriteSet images) {
        super(level, x, y, z);
        pickSprite(images);
        float sun = level.getSunAngle(1);
        up = new Vec3(-Mth.sin(sun), Math.max(0.6, Mth.cos(sun)), 0.25).normalize().scale(tall);
        wide = 0.9f + random.nextFloat() * 1.7f;
        full = 0.10f + random.nextFloat() * 0.12f;
        lifetime = 160 + random.nextInt(160);
        setColor(1, 0.95f, 0.72f);
    }

    @Override
    public AABB getRenderBoundingBox(float partialTicks) {
        return new AABB(getPos(), getPos().add(up)).inflate(wide);
    }

    @Override
    protected void avancer(float t) {
        strength = Mth.sin(Mth.PI * t);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 from = getPos().subtract(camera.getPosition());
        float away = Mth.clamp(((float) Math.hypot(from.x, from.z) - NEAR) / (CLEAR - NEAR), 0, 1);
        float shine = full * strength * away;
        if (shine < 0.004f) {
            return;
        }
        Vec3 side = up.cross(from.add(up.scale(0.5))).normalize().scale(wide);
        Vec3 to = from.add(up);
        corner(buffer, from.subtract(side), getU0(), getV1(), shine);
        corner(buffer, to.subtract(side), getU0(), getV0(), shine);
        corner(buffer, to.add(side), getU1(), getV0(), shine);
        corner(buffer, from.add(side), getU1(), getV1(), shine);
    }

    private void corner(VertexConsumer buffer, Vec3 at, float u, float v, float shine) {
        buffer.addVertex((float) at.x, (float) at.y, (float) at.z).setUv(u, v).setColor(rCol, gCol, bCol, shine).setLight(getLightColor(1));
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegister(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(CTDParticles.LIGHT_SHAFT.get(), images -> (type, level, x, y, z, vx, vy, vz) -> new LightShaft(level, x, y, z, vy, images));
        }
    }
}
