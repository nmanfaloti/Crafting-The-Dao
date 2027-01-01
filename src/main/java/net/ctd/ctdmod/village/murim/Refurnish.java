package net.ctd.ctdmod.village.murim;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.village.murim.block.SectBannerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** Gives a building the banners of its sect, and furniture that is not that of the next house. */
final class Refurnish extends StructureProcessor {
    private static Map<String, Block> banners;

    private final String sect;
    private final List<List<Block>> swaps;
    private final int seed;

    /** @param sect the path of its id */
    Refurnish(String sect, List<List<Block>> swaps, int seed) {
        this.sect = sect;
        this.swaps = swaps;
        this.seed = seed;
    }

    @Override
    @Nullable
    public StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pivot, StructureBlockInfo raw, StructureBlockInfo block, StructurePlaceSettings settings) {
        BlockState state = change(block.state());
        return state == block.state() ? block : new StructureBlockInfo(block.pos(), state, block.nbt());
    }

    private BlockState change(BlockState state) {
        if (state.getBlock() instanceof SectBannerBlock) {
            Block banner = banners().get(sect);
            return banner == null ? state : banner.withPropertiesOf(state);
        }
        for (int i = 0; i < swaps.size(); i++) {
            int at = swaps.get(i).indexOf(state.getBlock());
            if (at >= 0) {
                return swaps.get(i).get(Math.floorMod(at + seed / (i + 1), swaps.get(i).size())).withPropertiesOf(state);
            }
        }
        return state;
    }

    private static Map<String, Block> banners() {
        if (banners == null) {
            banners = BuiltInRegistries.BLOCK.stream().filter(SectBannerBlock.class::isInstance).collect(Collectors.toMap(block -> ((SectBannerBlock) block).sect(), block -> block));
        }
        return banners;
    }

    /** Never saved: the piece makes it again. */
    @Override
    protected StructureProcessorType<?> getType() {
        return StructureProcessorType.NOP;
    }
}
