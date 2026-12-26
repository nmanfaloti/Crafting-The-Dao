package net.ctd.ctdmod.client.skill;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.forge.weapon.PalmPull;
import net.ctd.ctdmod.client.forge.weapon.PalmReturn;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.render.formation.FormationRenderTypes;
import net.ctd.ctdmod.network.PalmPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * The discs between the palms of those who swallow what flies at them. They turn with the hands. What they hold is drawn on them, and not
 * where it is in the world.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class TaijiDiscs {
    private static final RenderType WHOLE = FormationRenderTypes.glow(texture("taiji_disc"));
    /** One lets see through its middle: it is before the eyes. */
    private static final RenderType CLEAR = FormationRenderTypes.glow(texture("taiji_disc_clear"));
    private static final RenderType RING = FormationRenderTypes.glow(texture("taiji_ring"));
    /** The disc in its picture, that also has what flies around it. */
    private static final float IN_PICTURE = 0.8f;

    /** Blocks: seen by the others, and by who holds it. */
    private static final float RADIUS = 0.42f;
    private static final float OWN_RADIUS = 0.30f;
    /** From the palms to the disc. */
    private static final float AHEAD = 0.18f;
    private static final float OWN_AHEAD = 0.10f;
    /** Ticks to open, and to disappear once nothing holds it open. */
    private static final float OPENS = 3;
    private static final float CLOSES = 2;
    /** Ticks a ring flies from it. */
    private static final float FLASH = 7;
    /** Someone who opens it holds it no longer than this, whatever the server forgot to tell. */
    private static final int LONGEST = 100;
    /** Where what it holds is, as a share of its radius, and how big it is there. */
    private static final float PLACE = 0.58f;
    private static final float SCALE = 1.0f;
    private static final float TRIDENT = 0.75f;
    private static final float ITEM = 0.75f;

    private static final float MODEL_SCALE = 0.9375f;
    private static final float MODEL_TOP = 1.501f;

    private static final class Disc {
        private final int opened;
        private final int room;
        private List<Integer> held = List.of();
        private int flash = Integer.MIN_VALUE;
        /** When it began to disappear. */
        private int closed = Integer.MAX_VALUE;

        private Disc(int room) {
            this.room = room;
            opened = now;
        }

        private float open(float time) {
            float grown = Mth.clamp((time - opened) / OPENS, 0, 1);
            float left = closed == Integer.MAX_VALUE ? 1 : Mth.clamp(1 - (time - closed) / CLOSES, 0, 1);
            return (1 - (1 - grown) * (1 - grown)) * left;
        }
    }

    private static final Map<Integer, Disc> DISCS = new HashMap<>();
    private static int now;

    private TaijiDiscs() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/skill/" + name + ".png");
    }

    // ------------------------------------------------------------------ what the server tells

    public static void show(PalmPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity caster = level == null ? null : level.getEntity(told.caster());
        if (caster == null) {
            return;
        }
        Vec3 chest = caster.position().add(0, caster.getBbHeight() * 0.6, 0);
        if (told.state() == PalmPayload.State.OPEN) {
            DISCS.put(told.caster(), new Disc(told.room()));
            WorldEffects.sound(chest, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.6f, 1.5f);
            return;
        }
        Disc disc = DISCS.get(told.caster());
        if (disc == null) {
            return;
        }
        if (told.state() == PalmPayload.State.CAUGHT || told.state() == PalmPayload.State.SWALLOWED) {
            Entity last = level.getEntity(told.held().getLast());
            if (last != null) {
                WorldEffects.add(new PalmPull(caster, last.getDeltaMovement()));
            }
        }
        switch (told.state()) {
            case CAUGHT -> {
                disc.flash = now;
                WorldEffects.sound(chest, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 1.3f);
                WorldEffects.sound(chest, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.4f, 1.7f);
            }
            case SWALLOWED -> WorldEffects.sound(chest, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.4f, 1.4f);
            case GIVEN -> {
                WorldEffects.add(new PalmReturn(caster, told.held().stream().map(level::getEntity).filter(Objects::nonNull).toList()));
                WorldEffects.sound(chest, SoundEvents.WIND_CHARGE_BURST.value(), 0.8f, 1.1f);
            }
            default -> {
            }
        }
        boolean ends = told.state() == PalmPayload.State.GIVEN || told.state() == PalmPayload.State.GONE;
        disc.held = ends ? List.of() : told.held();
        if (ends) {
            disc.closed = Math.min(disc.closed, now);
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            DISCS.clear();
        } else if (!DISCS.isEmpty() && !Minecraft.getInstance().isPaused()) {
            now++;
            DISCS.entrySet().removeIf(entry -> now > entry.getValue().closed + CLOSES || now > entry.getValue().opened + LONGEST || level.getEntity(entry.getKey()) == null);
        }
    }

    /** Whether something is in a disc, and not where it seems to be. */
    public static boolean holds(Entity entity) {
        if (!DISCS.isEmpty()) {
            for (Disc disc : DISCS.values()) {
                if (disc.held.contains(entity.getId())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Time does not pass there. */
    @SubscribeEvent
    static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity().level().isClientSide && holds(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ how it looks

    /** For the others. */
    @SubscribeEvent
    static void onPlayer(RenderPlayerEvent.Post event) {
        Disc disc = DISCS.isEmpty() ? null : DISCS.get(event.getEntity().getId());
        BodyPose pose = disc == null ? null : CombatAnimator.shown(event.getEntity());
        if (pose == null || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot)));
        Matrix4f model = new Matrix4f().scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE).translate(0, -MODEL_TOP, 0);
        draw(disc, stack, event.getMultiBufferSource(), model.transformPosition(pose.fistAt(-1, slim)), model.transformPosition(pose.fistAt(1, slim)), AHEAD, RADIUS, false,
                event.getPartialTick());
        stack.popPose();
    }

    /**
     * For who holds it.
     *
     * @param stack before their eyes: x right, y up, z back
     * @param right where their hands are seen
     */
    public static void drawOwn(AbstractClientPlayer player, PoseStack stack, MultiBufferSource buffers, Vector3f right, Vector3f left, float partialTick) {
        Disc disc = DISCS.get(player.getId());
        if (disc != null) {
            draw(disc, stack, buffers, right, left, OWN_AHEAD, OWN_RADIUS, true, partialTick);
        }
    }

    private static void draw(Disc disc, PoseStack stack, MultiBufferSource buffers, Vector3f right, Vector3f left, float ahead, float radius, boolean own, float partialTick) {
        float time = now + partialTick;
        float open = disc.open(time);
        if (open <= 0) {
            return;
        }
        stack.pushPose();
        stack.translate((right.x + left.x) / 2, (right.y + left.y) / 2, (right.z + left.z) / 2 - ahead);
        float since = time - disc.flash;
        if (since < FLASH) {
            float gone = since / FLASH;
            float wide = 1 - (1 - gone) * (1 - gone);
            picture(stack, buffers.getBuffer(RING), radius * (1.05f + 0.55f * wide), 1 - gone);
            picture(stack, buffers.getBuffer(RING), radius * (1.05f + 0.95f * wide), 0.6f * (1 - gone));
        }
        stack.mulPose(Axis.ZP.rotation((float) Mth.atan2(right.y - left.y, right.x - left.x)));
        picture(stack, buffers.getBuffer(own ? CLEAR : WHOLE), radius * open, 1);
        for (int i = 0; i < disc.held.size(); i++) {
            Entity held = Minecraft.getInstance().level.getEntity(disc.held.get(i));
            if (held != null) {
                stack.pushPose();
                stack.mulPose(Axis.ZP.rotation(Mth.TWO_PI * i / disc.room));
                stack.translate(radius * PLACE * open, 0, 0);
                draw(held, stack, buffers, radius * open, partialTick);
                stack.popPose();
            }
        }
        stack.popPose();
    }

    /** Lying on the disc, and going around its middle. */
    private static void draw(Entity held, PoseStack stack, MultiBufferSource buffers, float radius, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (held instanceof ItemSupplier thrown) {
            stack.scale(ITEM * radius, ITEM * radius, ITEM * radius);
            minecraft.getItemRenderer().renderStatic(thrown.getItem(), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, stack, buffers, held.level(), held.getId());
            return;
        }
        float scale = radius * (held instanceof ThrownTrident ? TRIDENT : SCALE);
        // it is drawn along z once it does not turn
        stack.mulPose(Axis.XP.rotationDegrees(-90));
        stack.scale(scale, scale, scale);
        held.setYRot(0);
        held.setXRot(0);
        held.yRotO = 0;
        held.xRotO = 0;
        minecraft.getEntityRenderDispatcher().getRenderer(held).render(held, 0, partialTick, stack, buffers, LightTexture.FULL_BRIGHT);
    }

    private static void picture(PoseStack stack, VertexConsumer out, float radius, float strength) {
        float half = radius / IN_PICTURE;
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1;
            float y = i < 2 ? -1 : 1;
            out.addVertex(stack.last(), x * half, y * half, 0).setColor(1, 1, 1, strength).setUv((x + 1) / 2, (1 - y) / 2).setLight(LightTexture.FULL_BRIGHT).setNormal(stack.last(), 0, 0, 1);
        }
    }
}
