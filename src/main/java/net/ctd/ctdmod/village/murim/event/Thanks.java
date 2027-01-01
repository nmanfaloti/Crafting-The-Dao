package net.ctd.ctdmod.village.murim.event;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.item.ItemStack;

/** What a village owes to a player. @param until by the time of the day of the world @param gift empty once it was given */
public record Thanks(long until, List<ItemStack> gift) {
    static final Codec<Thanks> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.LONG.fieldOf("until").forGetter(Thanks::until),
            ItemStack.CODEC.listOf().fieldOf("gift").forGetter(Thanks::gift)).apply(in, Thanks::new));
}
