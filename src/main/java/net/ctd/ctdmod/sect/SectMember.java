package net.ctd.ctdmod.sect;

import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The place of someone in a sect. */
public record SectMember(ResourceLocation sect, String rank) {
    private static final char BETWEEN = ' ';
    private static final String SECT = "Sect";
    private static final String RANK = "SectRank";
    /** Only in eggs: whoever comes out of it is made a member, instead of being someone who is one already. */
    private static final String BORN = "BornInSect";

    /** As one word, to be sent. */
    public String told() {
        return sect.toString() + BETWEEN + rank;
    }

    public static Optional<SectMember> heard(String told) {
        int at = told.indexOf(BETWEEN);
        ResourceLocation sect = at < 0 ? null : ResourceLocation.tryParse(told.substring(0, at));
        return sect == null ? Optional.empty() : Optional.of(new SectMember(sect, told.substring(at + 1)));
    }

    public void save(CompoundTag tag) {
        tag.putString(SECT, sect.toString());
        tag.putString(RANK, rank);
    }

    public static Optional<SectMember> load(CompoundTag tag) {
        ResourceLocation sect = tag.contains(SECT) ? ResourceLocation.tryParse(tag.getString(SECT)) : null;
        return sect == null ? Optional.empty() : Optional.of(new SectMember(sect, tag.getString(RANK)));
    }

    public static boolean isBorn(CompoundTag tag) {
        return tag.getBoolean(BORN);
    }

    /** Nothing if the sect or the rank is gone from the data of the world. */
    public Optional<Sect.Member> rules(HolderLookup.Provider registries) {
        return registries.lookupOrThrow(CTDRegistries.SECT).get(Sect.key(sect)).map(found -> found.value().members().get(rank));
    }

    public static ItemStack egg(ResourceLocation sect, String rank) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", CTDEntities.WANDERING_CULTIVATOR.getId().toString());
        tag.putBoolean(BORN, true);
        new SectMember(sect, rank).save(tag);
        ItemStack egg = CTDItems.WANDERING_CULTIVATOR_EGG.stack(1);
        egg.set(DataComponents.ENTITY_DATA, CustomData.of(tag));
        egg.set(DataComponents.ITEM_NAME, Component.translatable("item.ctdmod.sect_member_egg", Sect.title(sect, rank)));
        return egg;
    }
}
