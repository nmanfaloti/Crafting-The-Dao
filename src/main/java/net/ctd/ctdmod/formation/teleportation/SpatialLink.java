package net.ctd.ctdmod.formation.teleportation;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;

/**
 * What ties a Teleportation formation to another one. Each of the two centres saves its own.
 *
 * @param frequency shared by the two formations. If the other one does not have it, it was linked again since
 * @param other     centre of the other formation
 * @param facing    side of this formation where its rift faces
 * @param name      given by the owner of this formation, or empty
 * @param isLost    whether the other formation is known to be gone, or linked to another one
 */
public record SpatialLink(UUID frequency, GlobalPos other, Direction facing, String name, boolean isLost) {
    public static final int MAX_NAME_LENGTH = 32;

    static final Codec<SpatialLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("frequency").forGetter(SpatialLink::frequency),
            GlobalPos.CODEC.fieldOf("other").forGetter(SpatialLink::other),
            Direction.CODEC.fieldOf("facing").forGetter(SpatialLink::facing),
            Codec.STRING.optionalFieldOf("name", "").forGetter(SpatialLink::name),
            Codec.BOOL.optionalFieldOf("lost", false).forGetter(SpatialLink::isLost)
    ).apply(instance, SpatialLink::new));

    /** A new link. */
    SpatialLink(UUID frequency, GlobalPos other, Direction facing) {
        this(frequency, other, facing, "", false);
    }

    SpatialLink named(String newName) {
        return new SpatialLink(frequency, other, facing, newName, isLost);
    }

    SpatialLink lost() {
        return new SpatialLink(frequency, other, facing, name, true);
    }
}
