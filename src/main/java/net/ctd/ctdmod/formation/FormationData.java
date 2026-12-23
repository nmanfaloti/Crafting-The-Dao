package net.ctd.ctdmod.formation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** What a player has learnt about formations, saved with the player. */
public record FormationData(int xp) {
    public static final FormationData DEFAULT = new FormationData(0);

    public static final Codec<FormationData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("xp").forGetter(FormationData::xp)
    ).apply(instance, FormationData::new));

    public FormationLevel level() {
        return FormationLevel.fromXp(xp);
    }
}
