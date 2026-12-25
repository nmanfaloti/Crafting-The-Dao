package net.ctd.ctdmod.client.render;

import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.flame.FlameManifestation;
import net.ctd.ctdmod.client.flame.FlamePainter;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * The flame of the brazier: one in the middle and shorter ones around it, kept under the belly of a cauldron. The
 * greatest also show themselves around it (see {@link FlameManifestation}).
 */
public class FlameHearthRenderer implements BlockEntityRenderer<FlameHearthEntity> {
    /** Height of the coal. */
    private static final float BED = 0.3f;
    /** Half heights of the flames. Under a cauldron, the tall one must not come out through the bottom of the pot. */
    private static final float TALL = 0.6f;
    private static final float TALL_COVERED = 0.36f;
    private static final float SMALL = 0.26f;
    private static final int SMALL_FLAMES = 5;
    /** Distance from the middle to the small flames. */
    private static final float SPREAD = 0.24f;
    /** Low enough for the flames, which add up, to keep their colour. */
    private static final float SMALL_STRENGTH = 0.45f;
    /** Room left in the middle of a manifestation: for the brazier alone, one block on it, or a formed cauldron. */
    private static final float ALONE = 0.6f;
    private static final float UNDER_BLOCK = 0.8f;
    private static final float UNDER_STRUCTURE = 2.0f;

    /** When each brazier was lit, to open its manifestation; {@link #UNLIT} while it is empty. One found already burning is not there. */
    private final Map<FlameHearthEntity, Long> lit = new WeakHashMap<>();
    private static final long UNLIT = Long.MIN_VALUE;

    public FlameHearthRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FlameHearthEntity hearth, float partialTick, PoseStack pose, MultiBufferSource solid, int light, int overlay) {
        MultiBufferSource buffers = LateBuffers.get();
        if (hearth.flame().isEmpty()) {
            lit.put(hearth, UNLIT);
        }
        hearth.flame().ifPresent(flame -> {
            float power = hearth.power();
            int seed = hearth.getBlockPos().hashCode() & 0x7F;
            boolean covered = !hearth.getLevel().isEmptyBlock(hearth.getBlockPos().above());
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            FlamePainter.burning(flame.value(), FlamePainter.upright(pose, buffers, 0, BED, 0), covered ? TALL_COVERED : TALL,
                    power, 1, seed);
            long now = hearth.getLevel().getGameTime();
            float time = now % 72000 + partialTick;
            FlameManifestation.render(pose, buffers, flame.value(), room(hearth, covered), power, age(hearth, now) + partialTick, time, seed);
            for (int i = 0; i < SMALL_FLAMES; i++) {
                float angle = Mth.TWO_PI * i / SMALL_FLAMES;
                Aura.draw(Aura.Effect.FLAME, pose, buffers, Mth.cos(angle) * SPREAD, BED + SMALL, Mth.sin(angle) * SPREAD, SMALL,
                        0, flame.value().color(), SMALL_STRENGTH * power, seed + 1 + i);
            }
            pose.popPose();
        });
    }

    /** Ticks since it was lit, as far as this player saw it: one that was burning when they came is fully open. */
    private float age(FlameHearthEntity hearth, long now) {
        Long since = lit.computeIfPresent(hearth, (h, at) -> at == UNLIT ? now : at);
        return since == null ? Float.MAX_VALUE : now - since;
    }

    private static float room(FlameHearthEntity hearth, boolean covered) {
        if (hearth.getLevel().getBlockEntity(hearth.getBlockPos().above()) instanceof AlchemyCauldronEntity cauldron
                && cauldron.structure() != null && cauldron.structure().isFormed()) {
            return UNDER_STRUCTURE;
        }
        return covered ? UNDER_BLOCK : ALONE;
    }

    @Override
    public AABB getRenderBoundingBox(FlameHearthEntity hearth) {
        boolean covered = !hearth.getLevel().isEmptyBlock(hearth.getBlockPos().above());
        return hearth.flame().map(flame -> FlameManifestation.bounds(flame.value(), hearth.getBlockPos(), room(hearth, covered)))
                .orElseGet(() -> new AABB(hearth.getBlockPos()));
    }
}
