package net.ctd.ctdmod.formation.concealment;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LevelLightEngine;

/** The light of a dimension as a stranger sees it, for the messages of the game about light. It computes nothing. */
final class SeenLight extends LevelLightEngine {
    private final LevelLightEngine real;
    private final List<Concealment> hiding;

    SeenLight(ServerLevel level, List<Concealment> hiding) {
        super(level.getChunkSource(), false, false);
        this.real = level.getLightEngine();
        this.hiding = hiding;
    }

    @Override
    public LayerLightEventListener getLayerListener(LightLayer layer) {
        return new Layer(layer, real.getLayerListener(layer));
    }

    private final class Layer implements LayerLightEventListener {
        private final LightLayer layer;
        private final LayerLightEventListener listener;

        Layer(LightLayer layer, LayerLightEventListener listener) {
            this.layer = layer;
            this.listener = listener;
        }

        @Nullable
        @Override
        public DataLayer getDataLayerData(SectionPos section) {
            DataLayer data = listener.getDataLayerData(section);
            for (Concealment concealment : hiding) {
                data = concealment.light().seen(layer, section, data);
            }
            return data;
        }

        @Override
        public int getLightValue(BlockPos pos) {
            DataLayer data = getDataLayerData(SectionPos.of(pos));
            return data == null ? listener.getLightValue(pos)
                    : data.get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
        }

        @Override
        public void checkBlock(BlockPos pos) {
        }

        @Override
        public boolean hasLightWork() {
            return false;
        }

        @Override
        public int runLightUpdates() {
            return 0;
        }

        @Override
        public void updateSectionStatus(SectionPos section, boolean empty) {
        }

        @Override
        public void setLightEnabled(ChunkPos chunk, boolean enabled) {
        }

        @Override
        public void propagateLightSources(ChunkPos chunk) {
        }
    }
}
