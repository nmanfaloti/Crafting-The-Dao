package net.ctd.ctdmod.village.murim.talk.reply;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.talk.Dealings;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.ctd.ctdmod.village.murim.talk.Treasures;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** One of each {@link Treasures}, the same for all players. @param more besides @param days after which they are new @param sold said to who buys */
record Wares(int more, int days, String sold, String then) implements Reply {
    static final MapCodec<Wares> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("more").forGetter(Wares::more),
            ExtraCodecs.POSITIVE_INT.fieldOf("days").forGetter(Wares::days),
            Codec.STRING.fieldOf("sold").forGetter(Wares::sold),
            Codec.STRING.fieldOf("then").forGetter(Wares::then)).apply(in, Wares::new));

    @Override
    public MapCodec<Wares> codec() {
        return CODEC;
    }

    @Override
    public List<Choice> offer(Scene scene) {
        List<Dealings.Ware> wares = Treasures.stock(scene.level(), scene.village(), more, days).wares();
        List<Choice> choices = new ArrayList<>();
        for (int i = 0; i < wares.size(); i++) {
            Dealings.Ware ware = wares.get(i);
            int number = i;
            choices.add(new Choice(ware.stack().getHoverName(), ware.stack(), Optional.of(ware.price()), ware.isSold() ? Optional.of(Reply.text("talk.ctdmod.sold")) : Optional.empty(), () -> buy(scene, number, ware)));
        }
        return choices;
    }

    /** Someone else may have been faster. */
    private Choice.Outcome buy(Scene scene, int number, Dealings.Ware ware) {
        Dealings.Stock now = Treasures.stock(scene.level(), scene.village(), more, days);
        if (number >= now.wares().size() || now.wares().get(number).isSold() || !ItemStack.matches(now.wares().get(number).stack(), ware.stack())) {
            return Choice.Outcome.fail(Reply.text("talk.ctdmod.too_late"), then);
        }
        scene.village().dealings().stock(now.sell(number));
        Villages.of(scene.level()).setDirty();
        ItemHandlerHelper.giveItemToPlayer(scene.player(), ware.stack().copy());
        return Choice.Outcome.say(Reply.text(sold), then);
    }
}
