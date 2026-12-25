package net.ctd.ctdmod.client.alchemy;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.alchemy.repair.RepairGame;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.alchemy.CrackState;
import net.ctd.ctdmod.client.alchemy.CrackPattern.Pixel;
import net.ctd.ctdmod.client.alchemy.fx.AlchemyFx;
import net.ctd.ctdmod.client.alchemy.fx.BrewFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the cracks of a cauldron being repaired: dark with embers inside, then filled with molten metal from the middle to the ends, white-hot
 * when they are ready to be sealed, and closing from the ends once they are.
 */
public final class CrackRenderer {
    private static final int HOLLOW = 0xFF120A08;
    private static final int EMBER = 0xFFB02A0C;
    private static final int WHITE_HOT = 0xFFFFF3D0;
    /** How dark the pot is beside a crack. */
    private static final float RIM = 0.35f;
    /** How far the pixels stand out of the pot, so that they are not mixed up with its own. */
    private static final float OUT = 0.008f;
    private static final float PIXEL = 1 / 16f;

    private CrackRenderer() {
    }

    /** With the pose at the corner of the core block. */
    public static void render(AlchemyCauldronEntity cauldron, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        CrackState state = cauldron.cracks();
        float shown = state.shown(partialTick);
        if (shown <= 0) {
            return;
        }
        CrackPattern pattern = CrackPattern.of(cauldron.tier(), state.facing(viewer(cauldron)));
        BrewFx brew = AlchemyFx.brew(cauldron.getBlockPos());
        int metal = 0xFF000000 | cauldron.tier().repair().map(repair -> repair.color()).orElse(0);
        float time = cauldron.getLevel().getGameTime() % 24000 + partialTick;
        boolean sealing = brew != null && brew.stage() == RefiningGame.Stage.OPENING;
        float filled = brew == null ? 0 : sealing ? 1 : brew.progress();
        float pulse = 0.5f + 0.5f * Mth.sin(time * (sealing ? 0.45f : 0.12f));
        int molten = FastColor.ARGB32.lerp((sealing ? 0.5f : 0.3f) + 0.3f * pulse, metal, WHITE_HOT);
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f pose = poseStack.last().pose();

        for (int crack = 0; crack < Math.min(state.open(), pattern.cracks().size()); crack++) {
            boolean next = state.isRepairing() && crack >= state.open() - RepairGame.MOST_POINTS;
            for (Pixel pixel : pattern.cracks().get(crack)) {
                if (pixel.rim()) {
                    draw(buffer, pose, pixel, HOLLOW, shown * RIM);
                    continue;
                }
                float heat = next ? Mth.clamp((filled * 1.15f - pixel.at()) * 6, 0, 1) : 0;
                int cold = FastColor.ARGB32.lerp(0.5f * pulse * (1 - pixel.at()), HOLLOW, EMBER);
                draw(buffer, pose, pixel, FastColor.ARGB32.lerp(heat, cold, molten), shown);
            }
        }
        state.forEachClosing(partialTick, (crack, closed) -> {
            if (crack < pattern.cracks().size()) {
                for (Pixel pixel : pattern.cracks().get(crack)) {
                    if (pixel.rim()) {
                        draw(buffer, pose, pixel, HOLLOW, shown * RIM * (1 - closed));
                    } else if (pixel.at() <= 1 - closed) {
                        draw(buffer, pose, pixel, FastColor.ARGB32.lerp(closed, WHITE_HOT, metal), shown);
                    }
                }
            }
        });
    }

    /** Angle of the player around the cauldron. */
    private static float viewer(AlchemyCauldronEntity cauldron) {
        Vec3 way = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(cauldron.getBlockPos().getCenter());
        return (float) Math.atan2(way.z, way.x);
    }

    private static void draw(VertexConsumer buffer, Matrix4f pose, Pixel pixel, int color, float shown) {
        int faded = FastColor.ARGB32.color(Math.round(255 * shown), color);
        // out of the pot only on its open sides: beside another pixel, the two would overlap and flicker
        float x0 = edge(pixel, pixel.x(), Direction.WEST), x1 = edge(pixel, pixel.x() + 1, Direction.EAST);
        float y0 = edge(pixel, pixel.y(), Direction.DOWN), y1 = edge(pixel, pixel.y() + 1, Direction.UP);
        float z0 = edge(pixel, pixel.z(), Direction.NORTH), z1 = edge(pixel, pixel.z() + 1, Direction.SOUTH);
        for (Direction face : pixel.faces()) {
            boolean far = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            for (int corner = 0; corner < 4; corner++) {
                boolean u = corner == 1 || corner == 2;
                boolean v = corner >= 2;
                switch (face.getAxis()) {
                    case X -> buffer.addVertex(pose, far ? x1 : x0, u ? y1 : y0, v ? z1 : z0).setColor(faded);
                    case Y -> buffer.addVertex(pose, u ? x1 : x0, far ? y1 : y0, v ? z1 : z0).setColor(faded);
                    case Z -> buffer.addVertex(pose, u ? x1 : x0, v ? y1 : y0, far ? z1 : z0).setColor(faded);
                }
            }
        }
    }

    private static float edge(Pixel pixel, int at, Direction side) {
        return at * PIXEL + (pixel.faces().contains(side) ? OUT * side.getAxisDirection().getStep() : 0);
    }
}
