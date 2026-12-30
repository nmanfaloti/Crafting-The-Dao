package net.ctd.ctdmod.client.season;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.Seasons;
import net.ctd.ctdmod.season.SkyCalendar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Follows the seasons: new colours spread over the land from where the player stands, and each season has something in its air. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SeasonClient {
    /** Columns of chunks that take their new colours in a tick. */
    private static final int COLUMNS = 6;
    /** How far under the highest blocks there may still be grass, under trees. */
    private static final int UNDER_TREES = 32;
    /** Places looked at in a chunk to know where its ground is. */
    private static final int LOOKED_AT = 5;

    private static final Deque<ChunkPos> TO_COLOR = new ArrayDeque<>();
    private static ClientLevel here;

    private SeasonClient() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            here = null;
            TO_COLOR.clear();
            SeasonColors.show(SeasonColors.Look.NONE);
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        SkyCalendar calendar = Seasons.calendar(level);
        long age = level.getGameTime();
        SeasonColors.Look now = new SeasonColors.Look(calendar.season(age), calendar.turning(age), level.dimension() == Level.OVERWORLD);
        SeasonColors.Look before = SeasonColors.look();
        if (!now.equals(before)) {
            SeasonColors.show(now);
            boolean isSame = here == level;
            spread(minecraft, level);
            if (isSame && now.isFelt() && now.season() != before.season()) {
                comes(minecraft.player, now.season());
            }
        }
        here = level;
        color(minecraft, level);
        if (now.isFelt()) {
            SeasonAir.tick(level, minecraft.gameRenderer.getMainCamera().getPosition(), now);
        }
    }

    private static void comes(LocalPlayer player, Season season) {
        SeasonAir.gust();
        player.displayClientMessage(season.displayName(), true);
        player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 0.7f);
    }

    /** From the closest to the farthest. */
    private static void spread(Minecraft minecraft, ClientLevel level) {
        TO_COLOR.clear();
        ChunkPos middle = minecraft.player.chunkPosition();
        ChunkPos.rangeClosed(middle, minecraft.options.getEffectiveRenderDistance())
                .filter(chunk -> level.getChunkSource().hasChunk(chunk.x, chunk.z))
                .sorted(Comparator.comparingInt(middle::distanceSquared)).forEach(TO_COLOR::add);
    }

    private static void color(Minecraft minecraft, ClientLevel level) {
        for (int i = 0; i < COLUMNS && !TO_COLOR.isEmpty(); i++) {
            ChunkPos at = TO_COLOR.poll();
            if (!level.getChunkSource().hasChunk(at.x, at.z)) {
                continue;
            }
            LevelChunk chunk = level.getChunk(at.x, at.z);
            int lowest = Integer.MAX_VALUE;
            int highest = Integer.MIN_VALUE;
            for (int x = 0; x < 16; x += LOOKED_AT) {
                for (int z = 0; z < 16; z += LOOKED_AT) {
                    lowest = Math.min(lowest, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                }
            }
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    highest = Math.max(highest, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                }
            }
            int from = SectionPos.blockToSectionCoord(Math.max(level.getMinBuildHeight(), lowest - UNDER_TREES));
            for (int y = from; y <= SectionPos.blockToSectionCoord(highest); y++) {
                minecraft.levelRenderer.setSectionDirty(at.x, y, at.z);
            }
        }
    }

    /** In winter, what falls on mild lands is snow. It does not lie. */
    public static Biome.Precipitation falls(Biome biome, Biome.Precipitation usual) {
        SeasonColors.Look now = SeasonColors.look();
        return usual == Biome.Precipitation.RAIN && now.isFelt() && now.season() == Season.WINTER && SeasonColors.isMild(biome) ? Biome.Precipitation.SNOW : usual;
    }
}
