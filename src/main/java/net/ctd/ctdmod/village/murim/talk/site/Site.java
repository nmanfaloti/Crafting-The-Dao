package net.ctd.ctdmod.village.murim.talk.site;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.Structure;

/** A place worth a journey. @param chunk where the structure begins: a village is known by it */
public record Site(ResourceLocation structure, BlockPos at, long chunk) {
    public static final Codec<Site> CODEC = RecordCodecBuilder.create(in -> in.group(
            ResourceLocation.CODEC.fieldOf("structure").forGetter(Site::structure),
            BlockPos.CODEC.fieldOf("at").forGetter(Site::at),
            Codec.LONG.fieldOf("chunk").forGetter(Site::chunk)).apply(in, Site::new));

    /** Those people tell of. */
    public static final TagKey<Structure> TOLD = tag("told");
    /** Told by their size, whatever the land is. */
    private static final List<String> SIZES = List.of("small", "medium", "large");
    private static final String[] WAYS = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};
    private static final int CIRCLE = 360;

    /** How far it is, in the words of those who walk. @param until in blocks */
    private record Walk(int until, String word) {
    }

    private static final List<Walk> WALKS = List.of(new Walk(400, "near"), new Walk(900, "hour"), new Walk(1700, "half_day"), new Walk(Integer.MAX_VALUE, "day"));

    private static TagKey<Structure> tag(String name) {
        return TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }

    /** What it is called in the language files. */
    public String word(RegistryAccess registries) {
        Holder<Structure> holder = registries.registryOrThrow(Registries.STRUCTURE).getHolder(ResourceKey.create(Registries.STRUCTURE, structure)).orElse(null);
        return SIZES.stream().filter(size -> holder != null && holder.is(tag("murim_village/" + size))).map(size -> "ctdmod." + size + "_village").findFirst().orElse(structure.getNamespace() + "." + structure.getPath());
    }

    public static String way(BlockPos from, BlockPos to) {
        double angle = Math.toDegrees(Mth.atan2(from.getX() - to.getX(), to.getZ() - from.getZ()));
        return WAYS[Math.floorMod(Math.round((float) angle * WAYS.length / CIRCLE), WAYS.length)];
    }

    public static String walk(BlockPos from, BlockPos to) {
        double far = Math.sqrt(from.atY(0).distSqr(to.atY(0)));
        return WALKS.stream().filter(walk -> far < walk.until()).findFirst().orElseThrow().word();
    }
}
