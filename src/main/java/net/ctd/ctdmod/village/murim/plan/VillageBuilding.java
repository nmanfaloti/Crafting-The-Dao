package net.ctd.ctdmod.village.murim.plan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;

/**
 * Something a village can be made of, written by tools/village/murim/make.py. The south of the template is its front.
 *
 * @param sunk  how many of its first layers go into the ground
 * @param door  where one comes in, along its front
 * @param homes how many can live there
 */
public record VillageBuilding(ResourceLocation template, int sunk, int door, int homes) {
    public static final Codec<VillageBuilding> CODEC = RecordCodecBuilder.create(in -> in.group(
            ResourceLocation.CODEC.fieldOf("template").forGetter(VillageBuilding::template),
            Codec.intRange(0, 16).optionalFieldOf("sunk", 0).forGetter(VillageBuilding::sunk),
            Codec.intRange(0, 64).optionalFieldOf("door", 0).forGetter(VillageBuilding::door),
            Codec.intRange(0, 16).optionalFieldOf("homes", 0).forGetter(VillageBuilding::homes)).apply(in, VillageBuilding::new));
}
