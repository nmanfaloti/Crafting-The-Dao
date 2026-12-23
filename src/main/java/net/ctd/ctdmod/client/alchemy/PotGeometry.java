package net.ctd.ctdmod.client.alchemy;

import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Sizes of a cauldron that the effects need, measured on its model.
 *
 * @param mouth  height of its opening, from the bottom of the core block
 * @param top    height of its highest point without the lid, handles included
 * @param radius half its width
 */
public record PotGeometry(double mouth, double top, double radius) {
    private static final PotGeometry CLAY = new PotGeometry(0.875, 0.875, 0.45);

    public static PotGeometry of(AlchemyCauldronEntity cauldron) {
        CauldronTier tier = cauldron.tier();
        if (tier.collision().body().isEmpty()) {
            return CLAY;
        }
        // the lid closes the mouth; models stand one block under the core
        double mouth = tier.formedModel().flatMap(CauldronTier.FormedModel::lid).map(lid -> lid.closed().y - 1).orElse(CLAY.mouth);
        double top = tier.collision().body().stream().mapToDouble(box -> box.maxY).max().orElse(CLAY.top);
        double radius = tier.collision().body().stream().mapToDouble(box -> box.maxZ - 0.5).max().orElse(CLAY.radius);
        return new PotGeometry(mouth, top, Mth.clamp(radius, CLAY.radius, 2));
    }

    /** The geometry of the cauldron at this place, or of a clay one if there is none (any more). */
    public static PotGeometry at(BlockPos pos) {
        return Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(pos) instanceof AlchemyCauldronEntity cauldron ? of(cauldron) : CLAY;
    }

    /** Middle of the opening of the cauldron at {@code pos}. */
    public Vec3 mouthAt(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + mouth, pos.getZ() + 0.5);
    }

    /** Foot of the cauldron at {@code pos}, on the ground. */
    public Vec3 footAt(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() - (this == CLAY ? 0 : 1) + 0.06, pos.getZ() + 0.5);
    }
}
