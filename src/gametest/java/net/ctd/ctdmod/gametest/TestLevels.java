package net.ctd.ctdmod.gametest;

import java.io.Reader;
import java.util.List;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;

/** The server of the tests only has the overworld: this adds a dimension of the mod to it, from its own file. */
final class TestLevels {
    private TestLevels() {
    }

    static ServerLevel open(MinecraftServer server, ResourceKey<Level> key) {
        ServerLevel there = server.getLevel(key);
        if (there != null) {
            return there;
        }
        ResourceLocation file = key.location().withPath(path -> "dimension/" + path + ".json");
        try (Reader reader = server.getResourceManager().openAsReader(file)) {
            LevelStem stem = LevelStem.CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseReader(reader)).getOrThrow();
            var storage = MinecraftServer.class.getDeclaredField("storageSource");
            storage.setAccessible(true);
            ServerLevelData data = server.getWorldData().overworldData();
            there = new ServerLevel(server, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) storage.get(server), new DerivedLevelData(server.getWorldData(), data),
                    ResourceKey.create(Registries.DIMENSION, key.location()), stem, LoggerChunkProgressListener.create(0), false, 0, List.of(), false, null);
            server.forgeGetWorldMap().put(key, there);
            server.markWorldsDirty();
            return there;
        } catch (java.io.IOException | ReflectiveOperationException e) {
            throw new IllegalStateException("No dimension " + key.location(), e);
        }
    }
}
