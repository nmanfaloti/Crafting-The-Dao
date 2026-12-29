package net.ctd.ctdmod.cuisine;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.EnumSet;
import java.util.Set;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** The recipes a player has found by cooking them, besides those everyone knows. */
public record KnownDishes(Set<Dish> found) {
    public static final KnownDishes NONE = new KnownDishes(Set.of());
    public static final Codec<KnownDishes> CODEC = Dish.CODEC.listOf().xmap(list -> new KnownDishes(Set.copyOf(list)), known -> known.found.stream().sorted().toList());
    public static final StreamCodec<ByteBuf, KnownDishes> STREAM_CODEC =
            Dish.STREAM_CODEC.apply(ByteBufCodecs.list()).map(list -> new KnownDishes(Set.copyOf(list)), known -> known.found.stream().sorted().toList());

    public static boolean has(Player player, Dish dish) {
        return Dish.STARTERS.contains(dish) || player.getData(CTDAttachments.KNOWN_DISHES).found.contains(dish);
    }

    /** Someone cooked it, and did not burn it. */
    static void learn(Player player, Dish dish) {
        if (player instanceof ServerPlayer cook && !dish.isDubious() && !has(cook, dish)) {
            Set<Dish> all = EnumSet.of(dish);
            all.addAll(cook.getData(CTDAttachments.KNOWN_DISHES).found);
            cook.setData(CTDAttachments.KNOWN_DISHES, new KnownDishes(Set.copyOf(all)));
            cook.displayClientMessage(Component.translatable("message.ctdmod.dish.learnt", dish.displayName()), true);
            cook.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.9f);
        }
    }
}
