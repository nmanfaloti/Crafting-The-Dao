package net.ctd.ctdmod.client.flame;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The running beasts of fire, 16 pixels to a block. They look towards -z, their feet at y = 24 as vanilla models do. */
final class FlameBeastModel {
    private static final int SKIN = 64;

    /** A beast, and the places of its body where the fire is highest, from its brow to its tail. */
    private record Species(ModelPart root, List<Vec3> mane) {
    }

    private static final List<Species> SPECIES = List.of(
            new Species(bake(FlameBeastModel::wolf), List.of(at(3, -8), at(5, -3), at(7, 3), at(8, 9), at(9, 15))),
            new Species(bake(FlameBeastModel::tiger), List.of(at(5, -8), at(5, -3), at(7, 3), at(7, 9), at(5, 17))),
            new Species(bake(FlameBeastModel::horned), List.of(at(4, -9), at(2, -3), at(5, 3), at(8, 9), at(9, 12))));

    private FlameBeastModel() {
    }

    private static Vec3 at(double y, double z) {
        return new Vec3(0, y, z).scale(1 / 16.0);
    }

    private static Species species(int number) {
        return SPECIES.get(Math.floorMod(number, SPECIES.size()));
    }

    /** Places of the flames of its back, in blocks, in the space of the model. */
    static List<Vec3> mane(int species) {
        return species(species).mane();
    }

    /**
     * @param stride  how far it is in its gallop, in radians
     * @param gallop  how much it runs, 0 to 1
     * @param skin    receives its body
     * @param eyes    receives its eyes
     */
    static void render(int species, float stride, float gallop, PoseStack pose, VertexConsumer skin, VertexConsumer eyes) {
        ModelPart root = species(species).root();
        root.getChild("right_front_leg").xRot = Mth.sin(stride) * gallop;
        root.getChild("left_front_leg").xRot = Mth.sin(stride + 0.5f) * gallop;
        root.getChild("right_hind_leg").xRot = Mth.sin(stride + Mth.PI + 0.7f) * gallop;
        root.getChild("left_hind_leg").xRot = Mth.sin(stride + Mth.PI + 1.2f) * gallop;
        root.getChild("head").xRot = 0.12f * Mth.sin(stride + 1) * gallop;
        root.getChild("tail").xRot = 1.1f + 0.25f * Mth.sin(stride - 1) * gallop;
        ModelPart look = root.getChild("head").getChild("eyes");
        look.visible = false;
        root.render(pose, skin, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        look.visible = true;
        pose.pushPose();
        root.getChild("head").translateAndRotate(pose);
        look.render(pose, eyes, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    // SHAPES

    private static ModelPart bake(java.util.function.Consumer<PartDefinition> shape) {
        MeshDefinition mesh = new MeshDefinition();
        shape.accept(mesh.getRoot());
        return LayerDefinition.create(mesh, SKIN, SKIN).bakeRoot();
    }

    private static CubeListBuilder cube(int u, int v, float x, float y, float z, float w, float h, float l) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, l);
    }

    private static void legs(PartDefinition root, float thick, float hip, float frontZ, float hindZ, float apart) {
        float half = thick / 2;
        CubeListBuilder leg = cube(0, 40, -half, 0, -half, thick, 24 - hip, thick).texOffs(12, 40).addBox(-half, 22 - hip, -half - 1, thick, 2, 1);
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-apart, hip, frontZ));
        root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(apart, hip, frontZ));
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-apart, hip, hindZ));
        root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(apart, hip, hindZ));
    }

    private static void eyes(PartDefinition head, float x, float y, float z) {
        head.addOrReplaceChild("eyes", cube(0, 0, -x - 1, y, z - 0.1f, 2, 1, 1).texOffs(0, 0).addBox(x - 1, y, z - 0.1f, 2, 1, 1), PartPose.ZERO);
    }

    /** Lean, with a deep chest, pointed ears and a long muzzle. */
    private static void wolf(PartDefinition root) {
        root.addOrReplaceChild("chest", cube(0, 0, -4, 7, -6, 8, 9, 8), PartPose.ZERO);
        root.addOrReplaceChild("loins", cube(24, 20, -3, 8, 2, 6, 6, 8), PartPose.ZERO);
        root.addOrReplaceChild("neck", cube(0, 20, -3, -3, -6, 6, 6, 6), PartPose.offsetAndRotation(0, 9, -4, -0.35f, 0, 0));
        PartDefinition head = root.addOrReplaceChild("head", cube(32, 0, -3.5f, -3, -5, 7, 6, 5)
                .texOffs(40, 12).addBox(-1.5f, 0, -9, 3, 3, 4)
                .texOffs(0, 34).addBox(-3.5f, -7, -2, 2, 4, 1).addBox(1.5f, -7, -2, 2, 4, 1), PartPose.offset(0, 7, -9));
        eyes(head, 2, -1, -5);
        root.addOrReplaceChild("tail", cube(40, 40, -1.5f, 0, -1.5f, 3, 9, 3), PartPose.offset(0, 9, 10));
        legs(root, 2.5f, 14, -4, 8, 2.6f);
    }

    /** Low and heavy, with a broad head, short ears and a long tail. */
    private static void tiger(PartDefinition root) {
        root.addOrReplaceChild("chest", cube(0, 0, -5, 8, -6, 10, 9, 8), PartPose.ZERO);
        root.addOrReplaceChild("loins", cube(24, 20, -4, 9, 2, 8, 7, 9), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", cube(32, 0, -4.5f, -4, -6, 9, 8, 6)
                .texOffs(40, 14).addBox(-2.5f, 0, -8, 5, 4, 2)
                .texOffs(0, 34).addBox(-5, -5.5f, -3, 3, 2, 1).addBox(2, -5.5f, -3, 3, 2, 1)
                .texOffs(0, 52).addBox(-6, 0, -4, 1.5f, 4, 2).addBox(4.5f, 0, -4, 1.5f, 4, 2), PartPose.offset(0, 10, -6));
        eyes(head, 2.5f, -1.5f, -6);
        root.addOrReplaceChild("tail", cube(40, 40, -1, 0, -1, 2, 13, 2), PartPose.offset(0, 10, 11));
        legs(root, 3.5f, 15, -3.5f, 8.5f, 3);
    }

    /** All shoulders, its great horns forward. */
    private static void horned(PartDefinition root) {
        root.addOrReplaceChild("chest", cube(0, 0, -5.5f, 5, -6, 11, 11, 9), PartPose.ZERO);
        root.addOrReplaceChild("loins", cube(24, 20, -4, 8, 3, 8, 7, 7), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", cube(32, 0, -3.5f, -3, -6, 7, 7, 6)
                .texOffs(40, 14).addBox(-2.5f, 0, -9, 5, 4, 3)
                .texOffs(0, 34).addBox(-8.5f, -4, -4, 5, 2.5f, 2.5f).addBox(3.5f, -4, -4, 5, 2.5f, 2.5f)
                .texOffs(0, 52).addBox(-9.5f, -8, -5, 2, 5, 2).addBox(7.5f, -8, -5, 2, 5, 2)
                .texOffs(8, 52).addBox(-9, -10, -6.5f, 1, 3, 2).addBox(8, -10, -6.5f, 1, 3, 2), PartPose.offset(0, 9, -6));
        eyes(head, 2, -1, -6);
        root.addOrReplaceChild("tail", cube(40, 40, -1, 0, -1, 2, 6, 2), PartPose.offset(0, 9, 10));
        legs(root, 3, 15, -3, 8, 3);
    }
}
