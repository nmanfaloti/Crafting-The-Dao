package net.ctd.ctdmod.client.render.formation.rift;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

/** A {@link RiftView} as Minecraft wants it to draw blocks. */
final class RiftScene implements BlockAndTintGetter {
    private final RiftView view;
    /** Only there because the interface asks for it: the light comes from the view. */
    private final LevelLightEngine unusedLightEngine;
    private final boolean evenShade;

    RiftScene(RiftView view, ClientLevel level) {
        this.view = view;
        this.unusedLightEngine = level.getLightEngine();
        this.evenShade = DimensionSpecialEffects.forType(view.dimension().value()).constantAmbientLight();
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return view.blockAt(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return view.brightness(layer, pos);
    }

    @Override
    public int getRawBrightness(BlockPos pos, int skyDarkening) {
        return Math.max(getBrightness(LightLayer.BLOCK, pos), getBrightness(LightLayer.SKY, pos) - skyDarkening);
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver color) {
        return color.getColor(view.biomeAt(pos).value(), pos.getX(), pos.getZ());
    }

    /** Same values as {@link ClientLevel#getShade}, which only knows the dimension of the player. */
    @Override
    public float getShade(Direction side, boolean shaded) {
        if (!shaded) {
            return evenShade ? 0.9f : 1;
        }
        return switch (side) {
            case DOWN -> evenShade ? 0.9f : 0.5f;
            case UP -> evenShade ? 0.9f : 1;
            case NORTH, SOUTH -> 0.8f;
            case WEST, EAST -> 0.6f;
        };
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return unusedLightEngine;
    }

    @Override
    public int getHeight() {
        return view.dimension().value().height();
    }

    @Override
    public int getMinBuildHeight() {
        return view.dimension().value().minY();
    }
}
