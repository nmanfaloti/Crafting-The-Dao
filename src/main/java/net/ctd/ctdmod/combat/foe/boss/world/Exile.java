package net.ctd.ctdmod.combat.foe.boss.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** The head of a sect who is in their own world. @param origin where they were @param place the number of theirs, see {@link Places} */
public record Exile(Origin origin, int place) {
    public static final Codec<Exile> CODEC = RecordCodecBuilder.create(in -> in.group(
            Origin.CODEC.fieldOf("origin").forGetter(Exile::origin),
            Codec.INT.fieldOf("place").forGetter(Exile::place)).apply(in, Exile::new));

    /** They are gone for good: their place is for another fight, once nobody is there any more. */
    public void free(ServerLevel level) {
        Places.free(level, place);
    }

    public Vec3 middle() {
        return Places.middle(place);
    }
}
