package net.ctd.ctdmod.formation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceLocation;

/**
 * How a running formation looks, as the {@code "look"} of its JSON.
 *
 * @param circle          name of the great circle on the ground, listed in {@code FormationCircles} on the client
 * @param dome            whether a dome covers it
 * @param circleWithFlags whether the great circle also shows around a core, instead of its ring of trigrams
 */
public record FormationLook(ResourceLocation circle, boolean dome, boolean circleWithFlags) {
    public static final FormationLook DEFAULT = new FormationLook(
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "qi_gathering"), false, false);

    public static final Codec<FormationLook> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("circle", DEFAULT.circle()).forGetter(FormationLook::circle),
            Codec.BOOL.optionalFieldOf("dome", DEFAULT.dome()).forGetter(FormationLook::dome),
            Codec.BOOL.optionalFieldOf("circle_with_flags", DEFAULT.circleWithFlags())
                    .forGetter(FormationLook::circleWithFlags)
    ).apply(instance, FormationLook::new));
}
