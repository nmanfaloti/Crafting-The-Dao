package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.talk.Scene;

/** That is all. */
record Leave(String text) implements Reply {
    static final MapCodec<Leave> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(Codec.STRING.fieldOf("text").forGetter(Leave::text)).apply(in, Leave::new));

    @Override
    public MapCodec<Leave> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        return List.of(Choice.free(Reply.text(text), Choice.Outcome::end));
    }
}
