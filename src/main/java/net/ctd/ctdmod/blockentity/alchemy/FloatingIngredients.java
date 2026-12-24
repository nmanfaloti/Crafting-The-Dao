package net.ctd.ctdmod.blockentity.alchemy;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.FusionOrder;
import net.ctd.ctdmod.alchemy.FusionOrder.Floating;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * The ingredients floating over a pot during the Fusion, as clients know them: those still there, and those falling
 * back in.
 *
 * @param places  how many ingredients there were at first; each keeps its place on the circle
 * @param since   game time when they came out
 * @param falling those sent back lately
 */
public record FloatingIngredients(int places, long since, List<Floating> items, List<Falling> falling) {
    /** An ingredient on its way back into the pot, since a game time. */
    public record Falling(Floating item, long since) {
    }

    /** Ticks an ingredient takes to fall back into the pot. */
    public static final int FALL_TIME = 10;

    static CompoundTag write(FusionOrder fusion, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Floating item : fusion.floating()) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("Place", item.place());
            entry.put("Item", item.stack().save(registries));
            list.add(entry);
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("Places", fusion.places());
        tag.put("Items", list);
        return tag;
    }

    /** @param before what was known until now: what is missing since then is falling */
    static FloatingIngredients read(CompoundTag tag, HolderLookup.Provider registries, @Nullable FloatingIngredients before,
            long now) {
        List<Floating> items = new ArrayList<>();
        for (Tag entry : tag.getList("Items", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) entry;
            items.add(new Floating(item.getInt("Place"), ItemStack.parseOptional(registries, item.getCompound("Item"))));
        }
        List<Falling> falling = new ArrayList<>();
        if (before != null) {
            before.falling().stream().filter(fall -> now - fall.since() < FALL_TIME).forEach(falling::add);
            before.items().stream()
                    .filter(old -> items.stream().noneMatch(item -> item.place() == old.place()))
                    .forEach(old -> falling.add(new Falling(old, now)));
        }
        return new FloatingIngredients(tag.getInt("Places"), before == null ? now : before.since(), items, falling);
    }
}
