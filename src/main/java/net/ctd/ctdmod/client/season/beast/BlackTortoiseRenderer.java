package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.ctd.ctdmod.season.beast.BlackTortoise;
import net.ctd.ctdmod.season.beast.BlackTortoise.Act;
import net.ctd.ctdmod.season.beast.BlackTortoise.Coil;
import net.ctd.ctdmod.season.beast.TortoiseSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Black Tortoise. Its shell is drawn where one stands on it: it does not lean while they are there. */
public class BlackTortoiseRenderer extends EntityRenderer<BlackTortoise> {
    private static final int OWN_LIGHT = 7;
    /** Blocks it goes in one stride when it walks, then when it hurries: its legs are short. */
    private static final float WALK = 2.4f;
    private static final float RUN = 4.2f;
    /** Pixels of the tortoise in a block. */
    private static final double PIXELS = 16 / TortoiseSettings.SCALE;

    /** What is kept from one image to the next. */
    private static final class Manner {
        private float seen = Float.NaN;
        private float stride;
        private float runs;
        private float swims;
        private float rears;
        private float roars;
        private float shakes;
        private float rises;
        private float bites;
        private float breathes;
        private float rolls;
        private Vec3 gaze = new Vec3(0, 0, 60);
        private Vec3 jaws;
    }

    private static final Map<BlackTortoise, Manner> MANNERS = new WeakHashMap<>();

    public BlackTortoiseRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 6;
    }

    /** Where the jaws of its serpent were last drawn. */
    static Vec3 jaws(BlackTortoise tortoise) {
        Manner manner = MANNERS.get(tortoise);
        return manner == null || manner.jaws == null ? tortoise.position().add(0, 11, 0) : manner.jaws;
    }

    private static float to(float now, boolean wanted, float quick) {
        return now + ((wanted ? 1 : 0) - now) * quick;
    }

    private static Manner manner(BlackTortoise tortoise, float now, float partialTick) {
        Manner manner = MANNERS.computeIfAbsent(tortoise, first -> new Manner());
        float passed = Float.isNaN(manner.seen) ? 0 : Mth.clamp(now - manner.seen, 0, 4);
        manner.seen = now;
        float slow = 1 - (float) Math.pow(0.90, passed);
        float quick = 1 - (float) Math.pow(0.70, passed);
        float far = (float) tortoise.position().subtract(tortoise.xo, tortoise.yo, tortoise.zo).horizontalDistance();
        Vec3 at = tortoise.position();
        boolean isInTheAir = !tortoise.level().getBlockState(BlockPos.containing(at.x, at.y - 0.7, at.z)).isSolid() && !tortoise.level().getBlockState(BlockPos.containing(at.x, at.y - 2.2, at.z)).isSolid()
                && tortoise.level().getFluidState(BlockPos.containing(at.x, at.y - 0.7, at.z)).isEmpty();
        boolean isRidden = Minecraft.getInstance().player != null && tortoise.carries(Minecraft.getInstance().player);
        manner.runs += (Math.min(1, far / 0.22f) - manner.runs) * slow;
        manner.stride += passed * far / Mth.lerp(manner.runs, WALK, RUN) * Mth.TWO_PI;
        manner.rolls = to(manner.rolls, !isRidden, isRidden ? quick : slow);
        manner.swims = to(manner.swims, isInTheAir, slow);
        manner.rears = to(manner.rears, tortoise.act() == Act.REARS && !isRidden, tortoise.act() == Act.REARS ? slow : quick);
        manner.roars = to(manner.roars, tortoise.isRoaring(), slow);
        manner.shakes = to(manner.shakes, tortoise.act() == Act.SHAKES, slow);
        manner.rises = to(manner.rises, tortoise.coil() == Coil.RISES, slow);
        manner.bites = to(manner.bites, tortoise.coil() == Coil.BITES, quick);
        manner.breathes = to(manner.breathes, tortoise.coil() == Coil.BREATHES, quick);
        Vec3 middle = tortoise.getPosition(partialTick).add(0, TortoiseSettings.STANDS * (1 - tortoise.sunk(partialTick)), 0);
        Vec3 gaze = tortoise.gaze().equals(Vec3.ZERO) ? new Vec3(0, 20, 60) : tortoise.gaze().subtract(middle).yRot(tortoise.getViewYRot(partialTick) * Mth.DEG_TO_RAD).scale(PIXELS);
        manner.gaze = manner.gaze.lerp(gaze, tortoise.coil() == Coil.WATCHES ? slow : quick);
        return manner;
    }

    @Override
    public void render(BlackTortoise tortoise, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float now = tortoise.tickCount + partialTick;
        Manner manner = manner(tortoise, now, partialTick);
        float sunk = tortoise.sunk(partialTick);
        float turn = tortoise.getViewYRot(partialTick);
        int lit = LightTexture.pack(Math.max(OWN_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
        Vec3 jaws = new TortoisePainter(pose, buffers, lit, LivingEntityRenderer.getOverlayCoords(tortoise, 0)).tortoise(new TortoisePainter.Stance(turn, manner.stride, manner.runs, sunk,
                manner.swims, manner.rears, manner.roars, manner.shakes, manner.gaze, manner.rises, manner.bites, manner.breathes, manner.rolls), now);
        manner.jaws = jaws.scale(1 / PIXELS).yRot(-turn * Mth.DEG_TO_RAD).add(tortoise.getPosition(partialTick)).add(0, TortoiseSettings.STANDS * (1 - sunk), 0);
        super.render(tortoise, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BlackTortoise tortoise) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
