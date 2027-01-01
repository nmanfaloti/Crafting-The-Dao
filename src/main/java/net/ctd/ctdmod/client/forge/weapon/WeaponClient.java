package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.BowCarry;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.sect.weapon.SectWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** How the forged weapons are held and drawn, and the powers under way. */
public final class WeaponClient {
    private static final int FORGET_EVERY = 200;
    /** Wrist of someone who does nothing, in degrees: the weapon points ahead, a little up. */
    private static final float WRIST = -20;
    /** Same for what is only carried, by kind: almost at the same angle whatever the arm does. A sword has its point up ahead, a scythe stands. */
    private static final Map<WeaponKind, Float> CARRIED = new HashMap<>(Map.of(WeaponKind.SWORD, -14f, WeaponKind.SCYTHE, -80f));
    private static final float STEADY = 0.8f;
    private static final Map<Integer, PowerFx> POWERS = new HashMap<>();
    /** Wrist of the last player posed: what they hold is drawn right after. */
    private static float wrist = WRIST;
    private static final float SCREEN_EYE = 500;

    private WeaponClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(WeaponClient::registerShader);
        modEventBus.addListener((RegisterClientExtensionsEvent event) ->
                event.registerItem(new Held(), Stream.concat(ForgeWeapons.ALL.stream(), SectWeapons.ALL.stream()).map(item -> (Item) item.get()).toArray(Item[]::new)));
        modEventBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new MoltenMetal(), Forge.MOLTEN_METAL.get()));
        NeoForge.EVENT_BUS.addListener(WeaponClient::onTick);
        NeoForge.EVENT_BUS.addListener(WeaponClient::onFov);
    }

    private static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_weapon"),
                    DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> WeaponMeshes.shader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_spirit"),
                    DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> WeaponMeshes.spiritShader = shader);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        LightBrush.registerShader(event);
        FlameSheath.registerShader(event);
        DomainClient.registerShader(event);
    }

    private static void onTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        POWERS.values().removeIf(power -> level == null || power.isOver());
        if (level != null && level.getGameTime() % FORGET_EVERY == 0) {
            WeaponMeshes.forget();
        }
        Strike.watch(level);
    }

    /** The caster of a power sees it with a wider or narrower view, as far as the settings of the game allow. */
    private static void onFov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        PowerFx power = POWERS.isEmpty() || minecraft.player == null || !event.usedConfiguredFov() ? null : POWERS.get(minecraft.player.getId());
        if (power != null) {
            event.setFOV(event.getFOV() + power.zoom((float) event.getPartialTick()) * minecraft.options.fovEffectScale().get());
        }
    }

    public static boolean casts(LivingEntity entity) {
        return POWERS.containsKey(entity.getId());
    }

    public static void onPower(PowerPayload payload) {
        PowerFx power = POWERS.get(payload.entity());
        if (power == null) {
            power = SpiritWeaponItem.rank(payload.code()) == WeaponRank.PRIMORDIAL ? new SwordArt(payload) : new PowerFx(payload);
            POWERS.put(payload.entity(), power);
            WorldEffects.add(power);
        }
        if (payload.struck()) {
            power.strike(payload);
        }
    }

    /**
     * Draws a weapon upright on a screen.
     *
     * @param height in pixels of the screen, @param turn in radians, @param heat 0 cold to 1 white-hot
     */
    public static void drawOnScreen(GuiGraphics graphics, int code, float x, float y, float height, float turn, float heat) {
        graphics.flush();
        // seen from far in front, or the metal would shine as if looked at from the corner of the screen
        Matrix4fStack view = RenderSystem.getModelViewStack().pushMatrix();
        view.mul(graphics.pose().last().pose()).translate(x, y, 100 + SCREEN_EYE);
        RenderSystem.applyModelViewMatrix();
        WeaponMeshes.drawForged(code, new Matrix4f().translate(0, 0, -SCREEN_EYE).scale(height, -height, height).rotateY(turn), 1, heat, 1);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** Daylight and lamps at a place, 0 to 1. */
    static float light(Vec3 place) {
        ClientLevel level = Minecraft.getInstance().level;
        BlockPos pos = BlockPos.containing(place);
        return level == null ? 1 : light(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos), level);
    }

    static float light(int block, int sky, ClientLevel level) {
        return Math.max(0.12f, Math.max(block, sky * level.getSkyDarken(1)) / 15f);
    }

    /** Wrist of the last player posed, in degrees. */
    public static float wrist() {
        return wrist;
    }

    /** Called after the usual pose of a player. */
    public static void pose(LivingEntity entity, PlayerModel<?> model) {
        TemperFire.holder(entity);
        if (MoltenMetal.pose(entity, model)) {
            copyClothes(model);
            return;
        }
        PowerFx power = POWERS.isEmpty() ? null : POWERS.get(entity.getId());
        float[] pose = power == null ? null : power.pose();
        wrist = pose == null && entity.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon && CARRIED.containsKey(weapon.kind()) ? carried(model, CARRIED.get(weapon.kind())) : WRIST;
        if (pose == null && WeaponHold.isBow(entity.getMainHandItem())) {
            wrist = BowCarry.pose(entity, model);
            copyClothes(model);
            return;
        }
        if (pose == null) {
            Strike strike = power == null && entity.getMainArm() == HumanoidArm.RIGHT ? Strike.of(entity) : null;
            if (strike != null) {
                wrist = strike.pose(model, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false), WRIST);
                copyClothes(model);
            }
            return;
        }
        float weight = power.poseWeight(0);
        float lean = pose[0] * Mth.DEG_TO_RAD;
        wrist = Mth.lerp(weight, WRIST, pose[4]);
        turn(model.body, weight, 0, 0, lean, lean);
        turn(model.rightArm, weight, -5, 2, lean, lean - pose[1] * Mth.DEG_TO_RAD);
        turn(model.leftArm, weight, 5, 2, lean, lean - pose[2] * Mth.DEG_TO_RAD);
        model.head.y = Mth.lerp(weight, model.head.y, 12 - 12 * Mth.cos(lean));
        model.head.z = Mth.lerp(weight, model.head.z, -12 * Mth.sin(lean));
        model.rightLeg.xRot = Mth.lerp(weight, model.rightLeg.xRot, -pose[3] * Mth.DEG_TO_RAD);
        model.leftLeg.xRot = Mth.lerp(weight, model.leftLeg.xRot, pose[3] * Mth.DEG_TO_RAD);
        copyClothes(model);
    }

    /** The wrist of someone who carries a weapon; it is free again to dig. */
    private static float carried(PlayerModel<?> model, float rest) {
        float free = Mth.sqrt(Math.max(0, Mth.sin(Mth.PI * model.attackTime)));
        return Mth.lerp(free, rest - STEADY * model.rightArm.xRot * Mth.RAD_TO_DEG, WRIST);
    }

    private static void copyClothes(PlayerModel<?> model) {
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }

    /** The upper body leans around the hips, 12 pixels under the neck. */
    private static void turn(ModelPart part, float weight, float x, float y, float lean, float angle) {
        part.x = Mth.lerp(weight, part.x, x);
        part.y = Mth.lerp(weight, part.y, 12 - (12 - y) * Mth.cos(lean));
        part.z = Mth.lerp(weight, part.z, -(12 - y) * Mth.sin(lean));
        part.xRot = Mth.lerp(weight, part.xRot, angle);
        part.yRot = Mth.lerp(weight, part.yRot, 0);
        part.zRot = Mth.lerp(weight, part.zRot, 0);
    }

    /** What a power under way does to the hand of its caster, before their own eyes. Tells whether there is one. */
    public static boolean raise(PoseStack pose, LocalPlayer player, float partialTick) {
        PowerFx power = POWERS.get(player.getId());
        if (power == null) {
            return false;
        }
        float since = power.seconds(partialTick) - power.strikeSeconds();
        float up = Anime.lisse((since + power.strikeSeconds()) / (power.strikeSeconds() - 0.2f)) * (1 - Anime.vif((since + 0.12f) / 0.2f));
        float down = Anime.vif((since + 0.12f) / 0.2f) * (1 - Anime.lisse((since - 0.5f) / 0.5f));
        pose.translate(0, 0.25f * up - 0.12f * down, 0.12f * up - 0.30f * down);
        pose.mulPose(Axis.XP.rotationDegrees(28 * up - 38 * down));
        return true;
    }

    private static final class Held implements IClientItemExtensions {
        private Renderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) {
                renderer = new Renderer();
            }
            return renderer;
        }

        /** In first person, a power raises the weapon, then throws it forward. */
        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
            if (raise(pose, player, partialTick)) {
                return false;
            }
            return Strike.holds(pose, player, arm, partialTick);
        }
    }

    /** How bright a weapon is under a light of the game. */
    static float brightness(int light) {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? 1 : light(LightTexture.block(light), LightTexture.sky(light), level);
    }

    static final class Renderer extends BlockEntityWithoutLevelRenderer {
        private Renderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(stack.getItem() instanceof SpiritWeaponItem weapon)) {
                return;
            }
            float bright = brightness(light);
            pose.pushPose();
            pose.translate(0.5f, 0.5f, 0.5f);
            place(weapon.kind(), context, pose);
            boolean right = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            boolean worn = right || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            if (weapon.kind() == WeaponKind.GAUNTLETS && worn && !right) {
                pose.scale(-1, 1, 1);
            }
            WeaponLook look = WeaponLook.of(weapon.code());
            pose.scale(look.size(), look.size(), look.size());
            if (context != ItemDisplayContext.GROUND) {
                pose.translate(0, -look.grip(), 0);
            }
            int burns = weapon.code();
            if (weapon.kind() == WeaponKind.BOW && worn) {
                burns = BowShapes.draw(weapon.code(), pose.last().pose(), bright);
            } else {
                if (context.firstPerson()) {                                // out of a fight; in one, it is drawn as others see it
                    WeaponMeshes.longer = WeaponHold.ownEyes(stack).blade();
                }
                WeaponMeshes.drawWeapon(weapon.code(), pose.last().pose(), bright, WeaponMeshes.hidden);
            }
            if (worn) {
                TemperFire.held(burns, pose.last().pose());
            } else if (context.firstPerson()) {                             // drawn by the game itself, which tells nobody when it is done
                TemperFire.burnAtOnce(weapon.code(), pose.last().pose());
                WeaponMeshes.longer = 1;
            }
            pose.popPose();
        }

        static void place(WeaponKind kind, ItemDisplayContext context, PoseStack pose) {
            boolean left = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            float side = left ? -1 : 1;
            switch (context) {
                case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                    pose.translate(0, -0.125f, 0.08f);                              // the middle of the fist
                    if (kind == WeaponKind.GAUNTLETS) {                            // worn: along the arm, fingers down
                        pose.translate(0, 0, 0.06f);
                        pose.mulPose(Axis.XP.rotationDegrees(-90));
                        pose.mulPose(Axis.YP.rotationDegrees(side * 90));           // the thumb ahead, the back of the hand outside
                        pose.scale(1.2f, 1.2f, 1.2f);
                        return;
                    }
                    pose.mulPose(Axis.XP.rotationDegrees(-wrist));
                    pose.mulPose(Axis.YP.rotationDegrees(90));
                    pose.scale(1.2f, 1.2f, 1.2f);
                }
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                    pose.mulPose(Strike.inHand(kind, side));
                    float size = Strike.sizeInHand(kind);
                    pose.scale(size, size, size);
                }
                default -> {
                    pose.mulPose(Axis.ZP.rotationDegrees(-45));
                    pose.scale(0.6f, 0.6f, 0.6f);
                }
            }
        }
    }
}
