package net.ctd.ctdmod.client.village;

import java.util.List;
import javax.annotation.Nullable;
import net.ctd.ctdmod.village.murim.block.SwayingEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** The block as it is seen from afar: nothing, once {@link SwayingRenderer} draws it. */
final class StillModel extends BakedModelWrapper<BakedModel> {
    StillModel(BakedModel model) {
        super(model);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        return data.has(SwayingEntity.SWINGS) ? List.of() : super.getQuads(state, side, random, data, type);
    }
}
