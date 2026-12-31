package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.duel.Duels;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.minecraft.world.item.ItemStack;

/** To a friendly duel. */
record Challenge(String text) implements Reply {
    static final MapCodec<Challenge> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(Codec.STRING.fieldOf("text").forGetter(Challenge::text)).apply(in, Challenge::new));

    @Override
    public MapCodec<Challenge> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        return scene.other() instanceof WanderingCultivator rival ? List.of(new Choice(Reply.text(text), ItemStack.EMPTY, Optional.empty(), Duels.refusal(scene.level(), scene.village(), rival, scene.player()), () -> {
            Duels.begin(scene.level(), scene.village(), rival, scene.player());
            return Choice.Outcome.end();
        })) : List.of();
    }
}
