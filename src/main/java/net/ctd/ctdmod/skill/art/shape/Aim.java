package net.ctd.ctdmod.skill.art.shape;

import net.ctd.ctdmod.skill.art.score.Score;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

/** Around what a shape is laid. */
public enum Aim implements StringRepresentable {
    AUTHOR("author"),
    TARGET("target");

    public static final EnumCodec<Aim> CODEC = StringRepresentable.fromEnum(Aim::values);

    private final String name;

    Aim(String name) {
        this.name = name;
    }

    Vec3 of(Score score) {
        return this == AUTHOR ? score.origin() : score.place();
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
