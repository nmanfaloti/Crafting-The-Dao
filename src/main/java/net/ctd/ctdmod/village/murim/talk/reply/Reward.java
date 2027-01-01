package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.sect.SectMember;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** What a village owes to who helped it: the one of this rank gives it, or anyone while there is none. @param given said with it */
record Reward(String text, String rank, String given, String then) implements Reply {
    static final MapCodec<Reward> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.STRING.fieldOf("text").forGetter(Reward::text),
            Codec.STRING.fieldOf("rank").forGetter(Reward::rank),
            Codec.STRING.fieldOf("given").forGetter(Reward::given),
            Codec.STRING.fieldOf("then").forGetter(Reward::then)).apply(in, Reward::new));

    @Override
    public MapCodec<Reward> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        List<ItemStack> gift = scene.village().chronicle().gift(scene.player());
        if (gift.isEmpty() || !isTheirs(scene)) {
            return List.of();
        }
        return List.of(new Choice(Reply.text(text), gift.getFirst(), Optional.empty(), Optional.empty(), () -> {
            scene.village().chronicle().give(scene.player()).forEach(stack -> ItemHandlerHelper.giveItemToPlayer(scene.player(), stack));
            Villages.of(scene.level()).setDirty();
            return Choice.Outcome.say(Reply.text(given), then);
        }));
    }

    private boolean isTheirs(Scene scene) {
        return scene.rank().filter(rank::equals).isPresent()
                || scene.village().members(scene.level()).stream().noneMatch(one -> one.member().map(SectMember::rank).filter(rank::equals).isPresent());
    }
}
