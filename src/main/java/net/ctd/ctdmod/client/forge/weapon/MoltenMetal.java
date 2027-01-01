package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.forge.Billet;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Liquid metal, or a blade still red, that the Qi of the smith holds over their hand without touching it. */
final class MoltenMetal extends BlockEntityWithoutLevelRenderer implements IClientItemExtensions {
    private static final int QI = 0x7FE3FF;
    private static final int EMBER = 0xFF7A1E;
    private static final int DROPS = 5;

    MoltenMetal() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return this;
    }

    private static float seconds() {
        return Util.getMillis() % 1_000_000 / 1000f;
    }

    /** Before the eyes rather than in the fist, slow to follow. */
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * 0.44f, -0.34f - 0.7f * equip + 0.02f * Mth.sin(1.7f * seconds()), -0.95f - 0.35f * Mth.sin(Mth.sqrt(swing) * Mth.PI));
        return true;
    }

    /** The arm is held out, palm up. Called after the usual pose of a player. */
    static boolean pose(LivingEntity entity, PlayerModel<?> model) {
        if (!entity.getMainHandItem().is(Forge.MOLTEN_METAL.get())) {
            return false;
        }
        var part = entity.getMainArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        part.xRot = -1.15f + 0.05f * Mth.sin(1.7f * seconds());
        part.yRot = 0;
        part.zRot = 0;
        return true;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Billet billet = stack.get(Forge.BILLET.get());
        boolean flat = context == ItemDisplayContext.GUI;
        boolean held = context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        if (held && !context.firstPerson()) {
            pose.translate(0, 0.42f, 0);
        }
        float size = context.firstPerson() ? 0.24f : flat ? 0.56f : context == ItemDisplayContext.FIXED ? 0.5f : 0.3f;
        if (billet != null && billet.shaped()) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(flat ? -45 : context.firstPerson() ? -62 : context == ItemDisplayContext.FIXED ? 90 : -70));
            if (!flat && context != ItemDisplayContext.FIXED) {
                pose.mulPose(Axis.YP.rotation(0.4f * Mth.sin(0.7f * seconds())));
            }
            float length = flat ? 1.15f : context == ItemDisplayContext.FIXED ? 2.4f : 0.85f;
            pose.scale(length, length, length);
            WeaponMeshes.drawForged(billet.weapon(), pose.last().pose(), 1, 0.72f + 0.06f * Mth.sin(3 * seconds()), 1);
            pose.popPose();
        } else {
            LightBrush metal = new LightBrush(pose.last().pose());
            int tint = billet == null ? EMBER : colour(billet);
            Vector3f middle = new Vector3f();
            if (flat) {
                metal.quad(Light.LIQUID, middle, new Vector3f(size, 0, 0), new Vector3f(0, size, 0), tint, 1, 0);
            } else {
                metal.facing(Light.LIQUID, middle, size, 0, tint, 1, 0);
            }
            metal.paint(true);
        }
        if (held) {
            qi(pose.last().pose(), size, billet == null ? QI : billet.element().map(ForgeElement::color).orElse(QI));
        }
        pose.popPose();
    }

    /** Of the flame that melted it. */
    private static int colour(Billet billet) {
        var level = Minecraft.getInstance().level;
        return level == null ? EMBER : billet.fire(level.registryAccess()).map(fire -> fire.flame().value()).map(AlchemyFlame::color).orElse(EMBER);
    }

    /** Threads of Qi that turn around it, and the seal they come from, under it. */
    private static void qi(Matrix4f frame, float size, int color) {
        LightBrush b = new LightBrush(frame);
        float time = seconds();
        b.ground(Light.TAIJI, 0, -1.15f * size, 0, 0.75f * size, time * 0.8f, color, 0.8f, 0);
        for (int i = 0; i < 2; i++) {
            float turn = time * (1.6f + 0.5f * i) + i * Mth.PI;
            Vector3f[] thread = new Vector3f[17];
            for (int k = 0; k < thread.length; k++) {
                float way = k / 16f;
                float angle = turn + 4.4f * way;
                float far = size * (1.05f - 0.35f * way);
                thread[k] = LightBrush.v(far * Mth.cos(angle), size * (0.7f - 1.75f * way + 0.1f * Mth.sin(3 * angle)), far * Mth.sin(angle));
            }
            b.ribbon(Light.PILLAR, thread, k -> 0.10f * size * Mth.sin(k * Mth.PI), color, k -> 0.9f, true, i);
        }
        for (int i = 0; i < DROPS; i++) {
            float way = Mth.frac(time * 0.35f + i * 0.382f);
            float angle = i * 2.4f + 2 * way;
            b.facing(Light.SPARK, LightBrush.v(0.7f * size * Mth.cos(angle), size * (1.9f * way - 0.9f), 0.7f * size * Mth.sin(angle)), 0.14f * size, 0, EMBER, Mth.sin(way * Mth.PI), i);
        }
        b.paint();
    }
}
