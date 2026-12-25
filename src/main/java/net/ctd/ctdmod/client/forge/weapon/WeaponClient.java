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
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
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
    /** Same for a sword that is only carried: its point up ahead, almost at the same angle whatever the arm does. */
    private static final float CARRIED = -14;
    private static final float STEADY = 0.8f;
    /** Where the fist closes along each weapon, rank after rank: the middle of its handle. */
    private static final float[][] GRIPS = {
        {-0.20f, -0.26f, -0.235f, -0.345f, -0.33f, -0.20f}, {-0.21f, -0.21f, -0.21f, -0.21f, -0.21f, -0.21f}, {-0.19f, -0.23f, -0.21f, -0.305f, -0.31f, -0.40f},
        {-0.44f, -0.41f, -0.42f, -0.41f, -0.40f, -0.48f}, {0, 0, 0, 0, 0, 0}, {0, 0, 0, 0, 0, 0},
        {-0.14f, -0.175f, -0.145f, -0.16f, -0.165f, -0.175f}, {0.04f, 0.04f, 0.04f, 0.04f, -0.34f, -0.43f}, {-0.56f, -0.58f, -0.56f, -0.58f, -0.56f, -0.59f}};
    /** The higher ranks are drawn bigger: some of it is taken back so that they still fit a hand. */
    private static final float SHRINK = 0.04f;
    /** The gauntlets of this rank are modelled as those of a right hand; the others as those of a left one. */
    private static final int RIGHT_HANDED = 0;
    private static final Map<Integer, PowerFx> POWERS = new HashMap<>();
    /** Wrist of the last player posed: what they hold is drawn right after. */
    private static float wrist = WRIST;
    /** Same, for a bow: upright along a hanging arm, or across an arm that aims. */
    private static float bowTurn = 90;
    private static float bowPull = -1;
    private static final float SCREEN_EYE = 500;

    private WeaponClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(WeaponClient::registerShader);
        modEventBus.addListener((RegisterClientExtensionsEvent event) ->
                event.registerItem(new Held(), ForgeWeapons.ALL.stream().map(item -> (Item) item.get()).toArray(Item[]::new)));
        NeoForge.EVENT_BUS.addListener(WeaponClient::onTick);
        NeoForge.EVENT_BUS.addListener(WeaponClient::onFov);
    }

    private static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_weapon"),
                    DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> WeaponMeshes.shader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_spirit"),
                    DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> WeaponMeshes.spiritShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_sculpt"),
                    DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> WeaponMeshes.sculptShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_serpent"),
                    DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> WeaponMeshes.serpentShader = shader);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        LightBrush.registerShader(event);
        DomainClient.registerShader(event);
    }

    private static void onTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        POWERS.values().removeIf(power -> level == null || power.isOver());
        if (level != null && level.getGameTime() % FORGET_EVERY == 0) {
            WeaponMeshes.forget();
        }
        Strike.watch(level);
        Shot.watch(level);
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
            power = LightArt.paints(payload.code()) ? LightArt.of(payload) : new PowerFx(payload);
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

    private static float light(int block, int sky, ClientLevel level) {
        return Math.max(0.12f, Math.max(block, sky * level.getSkyDarken(1)) / 15f);
    }

    /** How far someone pulls a forged bow, 0 to 1, or -1. */
    private static float pull(LivingEntity entity, float partialTick) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof SpiritWeaponItem
                ? BowItem.getPowerForTime(Math.round(entity.getTicksUsingItem() + partialTick)) : -1;
    }

    /** Wrist of the last player posed, in degrees. */
    public static float wrist() {
        return wrist;
    }

    /** Called after the usual pose of a player. */
    public static void pose(LivingEntity entity, PlayerModel<?> model) {
        PowerFx power = POWERS.isEmpty() ? null : POWERS.get(entity.getId());
        float[] pose = power == null ? null : power.pose();
        wrist = pose == null && entity.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon && weapon.kind() == WeaponKind.SWORD ? carried(model) : WRIST;
        bowPull = pull(entity, 0);
        bowTurn = bowPull < 0 ? 90 : 0;
        if (pose == null) {
            Strike strike = power == null && entity.getMainArm() == HumanoidArm.RIGHT ? Strike.of(entity) : null;
            if (bowPull < 0 && Shot.pose(entity, model)) {
                bowTurn = 0;
                copyClothes(model);
            } else if (strike != null && bowPull < 0) {
                float turned = strike.pose(model, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false), WRIST);
                wrist = turned;
                bowTurn = -turned;
                copyClothes(model);
            }
            return;
        }
        float weight = power.poseWeight(0);
        float lean = pose[0] * Mth.DEG_TO_RAD;
        wrist = Mth.lerp(weight, WRIST, pose[4]);
        bowTurn = Mth.lerp(weight, 90, 90 - Mth.clamp(pose[1], 0, 90));
        turn(model.body, weight, 0, 0, lean, lean);
        turn(model.rightArm, weight, -5, 2, lean, lean - pose[1] * Mth.DEG_TO_RAD);
        turn(model.leftArm, weight, 5, 2, lean, lean - pose[2] * Mth.DEG_TO_RAD);
        model.head.y = Mth.lerp(weight, model.head.y, 12 - 12 * Mth.cos(lean));
        model.head.z = Mth.lerp(weight, model.head.z, -12 * Mth.sin(lean));
        model.rightLeg.xRot = Mth.lerp(weight, model.rightLeg.xRot, -pose[3] * Mth.DEG_TO_RAD);
        model.leftLeg.xRot = Mth.lerp(weight, model.leftLeg.xRot, pose[3] * Mth.DEG_TO_RAD);
        copyClothes(model);
    }

    /** The wrist of someone who carries a sword; it is free again to dig. */
    private static float carried(PlayerModel<?> model) {
        float free = Mth.sqrt(Math.max(0, Mth.sin(Mth.PI * model.attackTime)));
        return Mth.lerp(free, CARRIED - STEADY * model.rightArm.xRot * Mth.RAD_TO_DEG, WRIST);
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
            float pull = player.getUsedItemHand() == InteractionHand.MAIN_HAND == (arm == player.getMainArm()) ? pull(player, partialTick) : -1;
            if (pull >= 0) {                                                       // drawn bow: brought before the eyes
                float side = arm == HumanoidArm.RIGHT ? 1 : -1;
                float up = Mth.clamp((player.getTicksUsingItem() + partialTick) / 5, 0, 1);
                pose.translate(side * (0.56f - 0.26f * up), -0.52f + 0.30f * up, -0.72f - 0.10f * up);
                pose.mulPose(Axis.ZP.rotationDegrees(-side * 14 * up));
                pose.mulPose(Axis.YP.rotationDegrees(side * 6 * up));
                return true;
            }
            if (raise(pose, player, partialTick)) {
                return false;
            }
            float kick = arm == HumanoidArm.RIGHT && player.getMainArm() == arm ? Shot.kick(player, partialTick) : 0;
            if (kick > 0) {                                                        // the bow, still up, jumps back then comes down
                pose.translate(0.30f, -0.22f - 0.05f * (1 - kick), -0.82f + 0.22f * kick * kick);
                pose.mulPose(Axis.ZP.rotationDegrees(-14));
                pose.mulPose(Axis.XP.rotationDegrees(16 * kick * kick));
                return true;
            }
            return Strike.holds(pose, player, arm, partialTick);
        }
    }

    private static final class Renderer extends BlockEntityWithoutLevelRenderer {
        private Renderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(stack.getItem() instanceof SpiritWeaponItem weapon)) {
                return;
            }
            ClientLevel level = Minecraft.getInstance().level;
            float bright = level == null ? 1 : light(LightTexture.block(light), LightTexture.sky(light), level);
            pose.pushPose();
            pose.translate(0.5f, 0.5f, 0.5f);
            place(weapon.kind(), context, pose);
            boolean right = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            boolean worn = right || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            if (weapon.kind() == WeaponKind.GAUNTLETS && worn && right != (weapon.rank().ordinal() == RIGHT_HANDED)) {
                pose.scale(-1, 1, 1);
            }
            float size = 1 - SHRINK * weapon.rank().ordinal();
            pose.scale(size, size, size);
            if (context != ItemDisplayContext.GROUND) {
                pose.translate(0, -GRIPS[weapon.kind().ordinal()][weapon.rank().ordinal()], 0);
            }
            boolean own = context.firstPerson();
            WeaponMeshes.drawWeapon(weapon.code(), pose.last().pose(), bright, own ? pull(Minecraft.getInstance().player, 0) : bowPull);
            pose.popPose();
        }

        private static void place(WeaponKind kind, ItemDisplayContext context, PoseStack pose) {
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
                    pose.mulPose(Axis.XP.rotationDegrees(kind == WeaponKind.BOW ? bowTurn : -wrist));
                    pose.mulPose(Axis.YP.rotationDegrees(kind == WeaponKind.FAN ? 50 : kind == WeaponKind.BOW ? 180 : 90));
                    float size = kind == WeaponKind.DAGGER ? 1.5f : kind == WeaponKind.FAN ? 1.3f : 1.2f;
                    pose.scale(size, size, size);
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
