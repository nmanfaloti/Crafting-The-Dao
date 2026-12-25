package net.ctd.ctdmod.client.render.formation;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.blockentity.formation.FormationCoreEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.formation.HiddenParts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws nothing of the blocks a formation hides from the player, see {@link HiddenParts}. */
public final class HiddenPartsView {
    private HiddenPartsView() {}

    /** Whether the player must not see a block of a formation. */
    static boolean isHidden(BlockEntity part) {
        return HiddenParts.isHiddenFrom(Minecraft.getInstance().player, part.getLevel(), part.getBlockPos());
    }

    /** Aiming at one does not show its outline. */
    public static void onHighlight(RenderHighlightEvent.Block event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (HiddenParts.isHiddenFrom(minecraft.player, minecraft.level, event.getTarget().getBlockPos())) {
            event.setCanceled(true);
        }
    }

    /** The core is drawn with the world, and not by a renderer. */
    public static void onModelsBaked(ModelEvent.ModifyBakingResult event) {
        for (BlockState state : CTDBlocks.FORMATION_CORE.block().getStateDefinition().getPossibleStates()) {
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (name, model) -> new HideableModel(model));
        }
    }

    private static final class HideableModel extends BakedModelWrapper<BakedModel> {
        HideableModel(BakedModel model) {
            super(model);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                ModelData data, @Nullable RenderType type) {
            return data.has(FormationCoreEntity.HIDDEN) ? List.of() : super.getQuads(state, side, random, data, type);
        }
    }
}
