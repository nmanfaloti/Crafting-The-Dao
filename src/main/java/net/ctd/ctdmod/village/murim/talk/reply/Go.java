package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.ctd.ctdmod.village.murim.talk.When;

/** To another page. */
record Go(String text, String to, When when) implements Reply {
    static final MapCodec<Go> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.STRING.fieldOf("text").forGetter(Go::text),
            Codec.STRING.fieldOf("to").forGetter(Go::to),
            When.CODEC.optionalFieldOf("when", When.ALWAYS).forGetter(Go::when)).apply(in, Go::new));

    @Override
    public MapCodec<Go> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        return when.isNow(scene) ? List.of(Choice.free(Reply.text(text), () -> Choice.Outcome.page(to))) : List.of();
    }
}
