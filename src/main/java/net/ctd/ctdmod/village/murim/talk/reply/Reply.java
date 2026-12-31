package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.minecraft.network.chat.Component;

/** Something a player can answer, or several of the same kind. {@link Replies} lists them. */
public interface Reply {
    Codec<Reply> CODEC = Codec.lazyInitialized(() -> CTDRegistries.REPLY_TYPES.byNameCodec().dispatch(Reply::codec, codec -> codec));

    MapCodec<? extends Reply> codec();

    /** What there is to choose from now. */
    List<Choice> offer(Scene scene);

    static Component text(String key) {
        return Component.translatable(key);
    }
}
