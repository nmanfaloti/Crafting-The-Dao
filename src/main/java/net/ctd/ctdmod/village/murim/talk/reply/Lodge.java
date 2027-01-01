package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.talk.Lodging;
import net.ctd.ctdmod.village.murim.talk.Price;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;

/** A bed for the night, in the nearest of these buildings. @param given said when it is theirs @param full when there is none */
record Lodge(String text, ItemStack icon, Price price, List<String> inns, String given, String full, String then) implements Reply {
    static final MapCodec<Lodge> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.STRING.fieldOf("text").forGetter(Lodge::text),
            ItemStack.CODEC.fieldOf("icon").forGetter(Lodge::icon),
            Price.CODEC.fieldOf("price").forGetter(Lodge::price),
            Codec.STRING.listOf().fieldOf("inns").forGetter(Lodge::inns),
            Codec.STRING.fieldOf("given").forGetter(Lodge::given),
            Codec.STRING.fieldOf("full").forGetter(Lodge::full),
            Codec.STRING.fieldOf("then").forGetter(Lodge::then)).apply(in, Lodge::new));

    @Override
    public MapCodec<Lodge> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        Optional<Component> refusal = Lodging.bed(scene.village(), scene.player()).isPresent() ? Optional.of(Reply.text("talk.ctdmod.lodged")) : Optional.empty();
        return List.of(new Choice(Reply.text(text), icon, Optional.of(price), refusal, () -> {
            Optional<House> inn = scene.village().houses(inns).min(Comparator.comparingDouble(house -> house.distance(scene.other().blockPosition())));
            Optional<BlockPos> bed = scene.other() instanceof Villager host ? inn.flatMap(house -> Lodging.free(scene.level(), scene.village(), house, host)) : Optional.empty();
            if (bed.isEmpty()) {
                return Choice.Outcome.fail(Reply.text(full), then);
            }
            Lodging.let(scene.level(), scene.village(), bed.get(), scene.player());
            return Choice.Outcome.say(Reply.text(given), then);
        }));
    }
}
