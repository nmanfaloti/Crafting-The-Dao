package net.ctd.ctdmod.combat.foe.boss.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Where someone was before they were taken to the world of another. */
public record Origin(ResourceKey<Level> dimension, Vec3 at, float yaw) {
    public static final Codec<Origin> CODEC = RecordCodecBuilder.create(in -> in.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Origin::dimension),
            Vec3.CODEC.fieldOf("at").forGetter(Origin::at),
            Codec.FLOAT.fieldOf("yaw").forGetter(Origin::yaw)).apply(in, Origin::new));

    static Origin of(Entity body) {
        return new Origin(body.level().dimension(), body.position(), body.getYRot());
    }

    /** Nothing if that dimension is gone from the world. */
    @Nullable
    ServerLevel level(MinecraftServer server) {
        return server.getLevel(dimension);
    }

    @Nullable
    DimensionTransition back(MinecraftServer server) {
        ServerLevel level = level(server);
        return level == null ? null : new DimensionTransition(level, at, Vec3.ZERO, yaw, 0, DimensionTransition.DO_NOTHING);
    }
}
