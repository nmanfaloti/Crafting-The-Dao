package net.ctd.ctdmod.client.skill;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BentLimbs;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/**
 * The skin of diamond: the body once more, a little thicker, cut in facets by the {@code diamond_shell} shader. It grows from the feet
 * to the head, bends where the body bends, lights up under the blows, and goes as it came.
 */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DiamondShell extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Over the clothes, and over an armour, in pixels. */
    private static final float THIN = 0.7f;
    private static final float THICK = 1.3f;
    /** Ticks it takes to grow, and to go. */
    private static final float GROWS = 9;
    private static final float GOES = 10;
    /** What is seen of it on one's own arms, that are near the eyes. */
    private static final float NEAR_EYES = 0.75f;
    /** Where the feet and the top of the head are in the frame of a model, in blocks: y goes down. */
    private static final float FEET = 1.5f;
    private static final float CROWN = -0.5f;

    /** @param from game time @param until the same */
    private record Span(long from, long until) {
    }

    private static final Map<LivingEntity, Span> WORN = new WeakHashMap<>();
    private static final Map<PlayerSkin.Model, DiamondShell> LAYERS = new EnumMap<>(PlayerSkin.Model.class);
    @Nullable
    private static ShaderInstance shader;

    private static final class Type extends RenderType {
        private static final RenderType SHELL = create("ctdmod_diamond_shell", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTransparencyState(new TransparencyStateShard("ctdmod_diamond_shell", () -> {
                            RenderSystem.enableBlend();
                            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE,
                                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                        }, () -> {
                            RenderSystem.disableBlend();
                            RenderSystem.defaultBlendFunc();
                        }))
                        .createCompositeState(false));

        private Type() {
            super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    /** The same body, this much thicker. */
    private static final class Shape {
        private final PlayerModel<AbstractClientPlayer> model;
        private final BentLimbs limbs;

        private Shape(boolean slim, float thick) {
            model = new PlayerModel<>(LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(thick), slim), 64, 64).bakeRoot(), slim);
            limbs = new BentLimbs(slim, thick);
        }
    }

    private final Shape thin;
    private final Shape thick;

    private DiamondShell(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        thin = new Shape(slim, THIN);
        thick = new Shape(slim, THICK);
    }

    /** After all the others: what is drawn under it later would not be seen. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model shape : event.getSkins()) {
            if (event.getSkin(shape) instanceof PlayerRenderer renderer) {
                DiamondShell layer = new DiamondShell(renderer, shape == PlayerSkin.Model.SLIM);
                LAYERS.put(shape, layer);
                renderer.addLayer(layer);
            }
        }
    }

    @SubscribeEvent
    static void onShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "diamond_shell"),
                DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
    }

    /** Someone turns to diamond for this many ticks. */
    static void wear(LivingEntity body, int ticks) {
        long now = body.level().getGameTime();
        Span before = WORN.get(body);
        // renewed before its end, it does not grow again
        WORN.put(body, new Span(before != null && now < before.until - GOES ? before.from : now, now + ticks));
    }

    /** How much of it there is now, 0 to 1. */
    private static float grown(LivingEntity body, float partialTick) {
        Span span = WORN.isEmpty() ? null : WORN.get(body);
        if (span == null || shader == null) {
            return 0;
        }
        float now = body.level().getGameTime() + partialTick;
        if (now >= span.until) {
            WORN.remove(body);
            return 0;
        }
        return Mth.clamp(Math.min((now - span.from) / GROWS, (span.until - now) / GOES), 0, 1);
    }

    private static float struck(LivingEntity body, float partialTick) {
        return body.hurtTime <= 0 ? 0 : Mth.clamp((body.hurtTime - partialTick) / Math.max(1, body.hurtDuration), 0, 1);
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
            float partialTick, float age, float headYaw, float headPitch) {
        float grown = grown(player, partialTick);
        if (grown <= 0 || player.isInvisible()) {
            return;
        }
        Shape shape = isArmoured(player) ? thick : thin;
        PlayerModel<AbstractClientPlayer> body = getParentModel();
        VertexConsumer out = new Facets(buffers.getBuffer(Type.SHELL), stack.last().pose(), grown, struck(player, partialTick), 1);
        shape.model.head.copyFrom(body.head);
        shape.model.body.copyFrom(body.body);
        draw(shape.model.head, stack, out);
        draw(shape.model.body, stack, out);
        float sits = MeditationClient.assise(player);
        BodyPose pose = CombatAnimator.shown(player);
        if (sits > 0) {
            shape.limbs.seated(body, sits, stack, out);
        } else if (pose != null) {
            shape.limbs.skin(body, pose, stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        } else {
            shape.model.rightArm.copyFrom(body.rightArm);
            shape.model.leftArm.copyFrom(body.leftArm);
            shape.model.rightLeg.copyFrom(body.rightLeg);
            shape.model.leftLeg.copyFrom(body.leftLeg);
            draw(shape.model.rightArm, stack, out);
            draw(shape.model.leftArm, stack, out);
            draw(shape.model.rightLeg, stack, out);
            draw(shape.model.leftLeg, stack, out);
        }
    }

    private static boolean isArmoured(LivingEntity body) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.isArmor() && !body.getItemBySlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void draw(ModelPart part, PoseStack stack, VertexConsumer out) {
        part.render(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /** On an arm that the player sees with their own eyes, over it. @param arm as it has just been drawn */
    public static void onArm(PoseStack stack, MultiBufferSource buffers, AbstractClientPlayer player, ModelPart arm, HumanoidArm side) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        SkillLight.onArm(stack, buffers, player, arm, partialTick);
        float grown = grown(player, partialTick);
        DiamondShell layer = LAYERS.get(player.getSkin().model());
        if (grown <= 0 || layer == null) {
            return;
        }
        ModelPart shell = side == HumanoidArm.RIGHT ? layer.thin.model.rightArm : layer.thin.model.leftArm;
        shell.copyFrom(arm);
        draw(shell, stack, new Facets(buffers.getBuffer(Type.SHELL), null, grown, struck(player, partialTick), NEAR_EYES));
    }

    /** Tells the shader, in the colour of each corner: how high it is on the body, how much has grown, how hard it is struck, how strong it is. */
    private static final class Facets implements VertexConsumer {
        private final VertexConsumer out;
        @Nullable
        private final Vector3f feet;
        private final Vector3f up = new Vector3f();
        private final Vector3f at = new Vector3f();
        private final float tall;
        private final float grown;
        private final float struck;
        private final float strength;

        /** @param model the frame of the whole body, or null when only a part of it is drawn: it is then all as high */
        private Facets(VertexConsumer out, @Nullable Matrix4f model, float grown, float struck, float strength) {
            this.out = out;
            this.grown = grown;
            this.struck = struck;
            this.strength = strength;
            feet = model == null ? null : model.transformPosition(new Vector3f(0, FEET, 0));
            if (model != null) {
                model.transformPosition(up.set(0, CROWN, 0)).sub(feet);
            }
            tall = Math.max(up.lengthSquared(), 1e-6f);
        }

        private int told(float x, float y, float z) {
            float high = feet == null ? 0.5f : Mth.clamp(at.set(x, y, z).sub(feet).dot(up) / tall, 0, 1);
            return FastColor.ARGB32.colorFromFloat(strength, high, grown, struck);
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            out.addVertex(x, y, z, told(x, y, z), u, v, overlay, light, nx, ny, nz);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            out.addVertex(x, y, z).setColor(told(x, y, z));
            return this;
        }

        /** The colour is ours. */
        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }
}
