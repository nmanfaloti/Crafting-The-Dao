package net.ctd.ctdmod.client.forge.weapon;


import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.DomainPayload;
import net.ctd.ctdmod.forge.weapon.DomainStrikePayload;
import net.ctd.ctdmod.forge.weapon.Domains;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The domains around, painted over the finished picture of the world, then what stands in them. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class DomainClient {
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/bruit.png");
    private static final int OPENING = 26;
    /** All is black inside until then, and the time it takes to break. */
    private static final int NIGHT = 16;
    private static final int DAWN = 14;
    private static final int HEARTBEAT = 32;
    private static final float TITLE_REACH = Domains.RADIUS + 4;
    private static final Map<Integer, Domain> OPEN = new HashMap<>();
    private static ShaderInstance shader;
    /** The picture of the world and its depth, to read them while painting over it. */
    private static RenderTarget copy;

    private static final class Domain {
        private final Vec3 centre;
        private final float yaw;
        private final int code;
        private final int owner;
        /** Places all around, on the ground: x, height, z from the centre; null under a roof or over a cliff. */
        private final Vector3f[] places = new Vector3f[DomainScene.PLACES];
        private int age;

        private Domain(DomainPayload payload) {
            centre = payload.centre();
            yaw = payload.yaw();
            code = payload.code();
            owner = payload.owner();
            age = payload.age();
            for (int i = 0; i < DomainScene.PLACES; i++) {
                float w = i * 2.399f;
                float r = Mth.lerp(Mth.sqrt((i + 0.5f) / DomainScene.PLACES), 3.5f, Domains.RADIUS - 1.5f);
                Vec3 at = centre.add(new Vec3(r * Mth.sin(w), 0, r * Mth.cos(w)).yRot(-yaw * Mth.DEG_TO_RAD));
                int ground = Minecraft.getInstance().level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z));
                float up = (float) (ground - centre.y);
                places[i] = Math.abs(up) < 5 ? new Vector3f(r * Mth.sin(w), up, r * Mth.cos(w)) : null;
            }
        }

        private float radius(float partialTick) {
            float t = age + partialTick;
            float close = Mth.clamp((Domains.TICKS - t) / Domains.CLOSING, 0, 1);
            return Domains.RADIUS * LightArt.burst(t, OPENING) * Mth.sqrt(close);
        }
    }

    private DomainClient() {
    }

    static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_domain"),
                    DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void onDomain(DomainPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        Domain known = OPEN.get(payload.owner());
        if (known != null && known.centre.distanceToSqr(payload.centre()) < 1e-4) {
            if (Math.abs(known.age - payload.age()) > 10) {
                known.age = payload.age();
            }
            return;
        }
        if (minecraft.level == null) {
            return;
        }
        OPEN.put(payload.owner(), new Domain(payload));
        if (payload.age() < OPENING) {
            WorldEffects.sound(payload.centre(), SoundEvents.END_PORTAL_SPAWN, 1.5f, 0.6f);
            WorldEffects.sound(payload.centre(), SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.6f);
            if (minecraft.player.position().distanceTo(payload.centre()) < TITLE_REACH) {
                String name = "domain.ctdmod." + WeaponKind.values()[payload.code() / 6].id();
                minecraft.gui.setTimes(8, 34, 14);
                minecraft.gui.setSubtitle(Component.translatable(name));
                minecraft.gui.setTitle(Component.translatable("domain.ctdmod").withColor(DomainScene.color(payload.code())));
                if (payload.owner() == minecraft.player.getId()) {
                    minecraft.gui.setOverlayMessage(Component.translatable(name + ".desc"), false);
                }
            }
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (OPEN.isEmpty() || minecraft.isPaused() || minecraft.level == null) {
            return;
        }
        for (Domain domain : OPEN.values()) {
            domain.age++;
            if (domain.age % HEARTBEAT == 0) {
                WorldEffects.sound(domain.centre, SoundEvents.WARDEN_HEARTBEAT, 2, 0.6f);
            }
            if (domain.age == Domains.TICKS - Domains.CLOSING) {
                WorldEffects.sound(domain.centre, SoundEvents.GLASS_BREAK, 3, 0.5f);
                WorldEffects.sound(domain.centre, SoundEvents.SOUL_ESCAPE.value(), 3, 0.5f);
            }
        }
        OPEN.values().removeIf(domain -> domain.age >= Domains.TICKS);
        if (OPEN.isEmpty() && copy != null) {
            copy.destroyBuffers();
            copy = null;
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        OPEN.clear();
    }

    @SubscribeEvent
    static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
        if (event.getOldPlayer().level() != event.getNewPlayer().level()) {       // another dimension
            OPEN.clear();
        }
    }

    /** Before the other effects, so that they keep their colours. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || OPEN.isEmpty() || shader == null) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        for (Domain domain : OPEN.values()) {
            float radius = domain.radius(partialTick);
            // hidden by the camera: nothing to paint
            if (radius < 0.1f || !event.getFrustum().isVisible(new net.minecraft.world.phys.AABB(domain.centre, domain.centre).inflate(radius))) {
                continue;
            }
            Vec3 centre = domain.centre.subtract(eye);
            paint(domain, radius, centre, new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert(), partialTick);
            if (centre.length() < radius && domain.age > NIGHT) {
                scene(domain, radius, centre, partialTick);
            }
        }
    }

    private static void paint(Domain domain, float radius, Vec3 centre, Matrix4f back, float partialTick) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null || copy.width != main.width || copy.height != main.height) {
            if (copy != null) {
                copy.destroyBuffers();
            }
            copy = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) {                                        // or their depths could not be copied
                copy.enableStencil();
            }
        }
        copy.copyDepthFrom(main);
        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, 16384, 9728);
        main.bindWrite(false);

        int rgb = DomainScene.color(domain.code);
        shader.safeGetUniform("Retour").set(back);
        shader.safeGetUniform("Centre").set((float) centre.x, (float) centre.y, (float) centre.z);
        shader.safeGetUniform("Rayon").set(radius);
        shader.safeGetUniform("Temps").set((Util.getMillis() % 1_000_000) / 1000f);
        shader.safeGetUniform("Force").set(1f);
        shader.safeGetUniform("Nuit").set(1 - LightArt.ramp(domain.age + partialTick, NIGHT, DAWN));
        shader.safeGetUniform("Genre").set(domain.code / 6);
        shader.safeGetUniform("Element").set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        shader.safeGetUniform("Cap").set(-Mth.sin(domain.yaw * Mth.DEG_TO_RAD), Mth.cos(domain.yaw * Mth.DEG_TO_RAD));
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, NOISE);
        RenderSystem.setShaderTexture(1, copy.getColorTextureId());
        RenderSystem.setShaderTexture(2, copy.getDepthTextureId());
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        out.addVertex(-1, -1, 0);
        out.addVertex(1, -1, 0);
        out.addVertex(1, 1, 0);
        out.addVertex(-1, 1, 0);
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** What stands in a domain, and the mark of its owner. */
    private static void scene(Domain domain, float radius, Vec3 centre, float partialTick) {
        Matrix4f frame = new Matrix4f().translate((float) centre.x, (float) centre.y, (float) centre.z).rotateY(-domain.yaw * Mth.DEG_TO_RAD);
        new DomainScene(domain.code, frame, domain.places, domain.age + partialTick, radius).paint();
        Entity owner = Minecraft.getInstance().level.getEntity(domain.owner);
        if (owner != null && !owner.isInvisible() && owner.position().distanceTo(domain.centre) < Domains.RADIUS) {
            Vec3 feet = owner.getPosition(partialTick).subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
            LightBrush mark = new LightBrush(new Matrix4f().translate((float) feet.x, (float) feet.y, (float) feet.z));
            float out = Mth.clamp((Domains.TICKS - domain.age - partialTick) / Domains.CLOSING, 0, 1);
            mark.ground(Light.SIGIL, 0, 0.05f, 0, 1.5f, (domain.age + partialTick) * 0.02f, DomainScene.color(domain.code), 0.75f * out, 5);
            mark.paint();
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** The domain answers a blow. */
    public static void onStrike(DomainStrikePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity target = minecraft.level == null ? null : minecraft.level.getEntity(payload.target());
        if (target != null) {
            WorldEffects.add(new DomainStrike(target, payload.code()));
        }
    }

    /** The bow of its owner is pulled faster at home, here as on the server. */
    @SubscribeEvent
    static void onDraw(LivingEntityUseItemEvent.Tick event) {
        Domain domain = OPEN.isEmpty() || !event.getEntity().level().isClientSide ? null : OPEN.get(event.getEntity().getId());
        if (domain != null && domain.code / 6 == WeaponKind.BOW.ordinal() && domain.age < Domains.TICKS
                && event.getEntity().position().distanceToSqr(domain.centre) < Domains.RADIUS * Domains.RADIUS) {
            Domains.quicken(event);
        }
    }
}
