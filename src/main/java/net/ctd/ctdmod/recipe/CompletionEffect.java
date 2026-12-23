package net.ctd.ctdmod.recipe;

import java.util.function.IntFunction;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

/**
 * Effect played when a timed craft completes. Declared in recipe JSON as {@code "on_complete"}.
 */
public enum CompletionEffect implements StringRepresentable {
    NONE("none"),
    /** Purely visual lightning: no damage and no fire. */
    LIGHTNING("lightning");

    public static final Codec<CompletionEffect> CODEC = StringRepresentable.fromEnum(CompletionEffect::values);
    private static final IntFunction<CompletionEffect> BY_ID =
            ByIdMap.continuous(CompletionEffect::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, CompletionEffect> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, CompletionEffect::ordinal);

    private final String name;

    CompletionEffect(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public void apply(ServerLevel level, BlockPos pos) {
        switch (this) {
            case LIGHTNING -> {
                LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
                if (lightning != null) {
                    lightning.moveTo(Vec3.atBottomCenterOf(pos));
                    lightning.setVisualOnly(true);
                    level.addFreshEntity(lightning);
                }
            }
            case NONE -> {
            }
        }
    }
}
