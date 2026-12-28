package net.ctd.ctdmod.orchard;

import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.garden.Garden;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/** A young peach tree of immortality. Bone meal does nothing to it; Qi in its soil does. */
public class PeachSaplingBlock extends SaplingBlock {
    static final int PINK = 0xFF9CC4;
    private static final TreeGrower TREE = new TreeGrower(CTDMod.MODID + ":immortal_peach", Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "immortal_peach_tree"))),
            Optional.empty());

    public PeachSaplingBlock(Properties properties) {
        super(TREE, properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isAreaLoaded(pos, 1) && level.getMaxLocalRawBrightness(pos.above()) >= 9
                && random.nextFloat() < OrchardSettings.TREE * Garden.speed(level, pos, ForgeElement.WOOD)) {
            grow(level, pos, state, random);
        }
    }

    /** At once, if there is room. */
    public void grow(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (TREE.growTree(level, level.getChunkSource().getGenerator(), pos, state, random)) {
            HerbEffects.show(level, Kind.TREE, pos, PINK);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return false;
    }
}
