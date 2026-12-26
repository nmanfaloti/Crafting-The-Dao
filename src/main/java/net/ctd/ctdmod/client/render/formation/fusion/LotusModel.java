package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.formation.fusion.DaoLotusPower;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Vector3f;

/**
 * The shape of the lotus at one of its stages, computed once by {@link LotusGrower}.
 *
 * @param corners of all the quads: the place of each one, then its place in the picture
 * @param colors  of each corner
 * @param heart   height of its heart
 */
record LotusModel(float[] corners, int[] colors, float heart) {
    /** Numbers for each corner. */
    static final int VERTEX_SIZE = 5;
    private static final LotusModel[] NEAR = new LotusModel[DaoLotusPower.STAGES];
    private static final LotusModel[] FAR = new LotusModel[DaoLotusPower.STAGES];

    /**
     * @param stage from 1 to {@link DaoLotusPower#STAGES}
     * @param isFar for fewer details
     */
    static LotusModel of(int stage, boolean isFar) {
        LotusModel[] models = isFar ? FAR : NEAR;
        LotusModel model = models[stage - 1];
        if (model == null) {
            model = LotusGrower.grow(stage, isFar);
            models[stage - 1] = model;
        }
        return model;
    }

    void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        Vector3f place = new Vector3f();
        int at = 0;
        for (int color : colors) {
            pose.pose().transformPosition(corners[at], corners[at + 1], corners[at + 2], place);
            buffer.addVertex(place.x, place.y, place.z).setColor(color).setUv(corners[at + 3], corners[at + 4])
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            at += VERTEX_SIZE;
        }
    }
}
