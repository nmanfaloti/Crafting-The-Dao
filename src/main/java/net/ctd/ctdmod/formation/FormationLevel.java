package net.ctd.ctdmod.formation;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Mastery of formations. It limits the size and the power of the formations a player owns. */
public enum FormationLevel implements StringRepresentable {
    NOVICE("novice", 0),
    INTERMEDIATE("intermediate", 450),
    ADVANCED("advanced", 2_700),
    GRANDMASTER("grandmaster", 13_500);

    public static final Codec<FormationLevel> CODEC = StringRepresentable.fromEnum(FormationLevel::values);

    private static final List<FormationLevel> LEVELS = List.of(values());

    private final String name;
    private final int requiredXp;

    FormationLevel(String name, int requiredXp) {
        this.name = name;
        this.requiredXp = requiredXp;
    }

    /** Codec of a table giving one value to every level, e.g. {@code {"novice": 3, "intermediate": 5, ...}}. */
    public static <T> Codec<Map<FormationLevel, T>> perLevelCodec(Codec<T> valueCodec) {
        return Codec.unboundedMap(CODEC, valueCodec).validate(table -> table.keySet().containsAll(LEVELS)
                ? DataResult.success(table)
                : DataResult.error(() -> "A value is needed for each level: " + Arrays.toString(values())));
    }

    /** The highest level reached with this much XP. */
    public static FormationLevel fromXp(int xp) {
        FormationLevel reached = NOVICE;
        for (FormationLevel level : LEVELS) {
            if (xp >= level.requiredXp) {
                reached = level;
            }
        }
        return reached;
    }

    public int requiredXp() {
        return requiredXp;
    }

    public Component displayName() {
        return Component.translatable("formation_level.ctdmod." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
