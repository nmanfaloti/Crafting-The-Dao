package net.ctd.ctdmod.cultivation.flight;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;

/**
 * The flying artifact that someone has put in the world. The item is kept here, with its owner: the {@link FlyingMount} is only its
 * likeness, so that it can be called back from anywhere, neither lost nor doubled.
 *
 * @param mount which likeness is the true one: any other goes away
 */
public record PlacedArtifact(UUID mount, ItemStack stack) {
    public static final Codec<PlacedArtifact> CODEC = RecordCodecBuilder.create(in -> in.group(
            UUIDUtil.CODEC.fieldOf("mount").forGetter(PlacedArtifact::mount),
            ItemStack.SINGLE_ITEM_CODEC.fieldOf("stack").forGetter(PlacedArtifact::stack)
    ).apply(in, PlacedArtifact::new));
}
