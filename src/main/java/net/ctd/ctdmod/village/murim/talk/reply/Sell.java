package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.talk.Price;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Things that never run out, each land having its own. @param lands the first one that is right @param then the page after */
record Sell(List<Land> lands, String then) implements Reply {
    /** @param biomes any other if nothing is told */
    record Land(Optional<HolderSet<Biome>> biomes, List<Thing> things) {
        private static final Codec<Land> CODEC = RecordCodecBuilder.create(in -> in.group(
                RegistryCodecs.homogeneousList(Registries.BIOME).optionalFieldOf("biomes").forGetter(Land::biomes),
                ExtraCodecs.nonEmptyList(Thing.CODEC.listOf()).fieldOf("things").forGetter(Land::things)).apply(in, Land::new));
    }

    record Thing(ItemStack item, Price price) {
        private static final Codec<Thing> CODEC = RecordCodecBuilder.create(in -> in.group(
                ItemStack.CODEC.fieldOf("item").forGetter(Thing::item),
                Price.CODEC.fieldOf("price").forGetter(Thing::price)).apply(in, Thing::new));
    }

    static final MapCodec<Sell> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Land.CODEC.listOf().fieldOf("lands").forGetter(Sell::lands),
            Codec.STRING.fieldOf("then").forGetter(Sell::then)).apply(in, Sell::new));

    @Override
    public MapCodec<Sell> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        var biome = scene.level().getBiome(scene.other().blockPosition());
        return lands.stream().filter(land -> land.biomes().filter(biomes -> !biomes.contains(biome)).isEmpty()).findFirst().map(Land::things).orElse(List.of()).stream()
                .map(thing -> new Choice(thing.item().getHoverName(), thing.item(), Optional.of(thing.price()), Optional.empty(), () -> {
                    ItemHandlerHelper.giveItemToPlayer(scene.player(), thing.item().copy());
                    return Choice.Outcome.page(then);
                })).toList();
    }
}
