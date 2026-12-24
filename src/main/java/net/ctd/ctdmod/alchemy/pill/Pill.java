package net.ctd.ctdmod.alchemy.pill;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * What a pill does, read from datapack JSON ({@code data/<namespace>/ctdmod/pill/<name>.json}).
 * The pill item is linked to its definition by {@code item}; adding a pill means adding an item,
 * a JSON and an alchemy recipe, not code.
 *
 * @param item            the pill item
 * @param color           colour of the pill (RGB)
 * @param toxicityFactor  how toxic it is, times the grade's toxicity (0 = not toxic)
 * @param effects         what it does when swallowed
 * @param realms          the cultivation realms it is meant for, if it is limited to some
 */
public record Pill(Item item, int color, float toxicityFactor, List<PillEffect> effects, Optional<RealmRange> realms) {
    public static final Codec<Pill> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Pill::item),
            Codec.INT.fieldOf("color").forGetter(Pill::color),
            Codec.floatRange(0f, 10f).optionalFieldOf("toxicity_factor", 1f).forGetter(Pill::toxicityFactor),
            PillEffect.CODEC.listOf().fieldOf("effects").forGetter(Pill::effects),
            RealmRange.CODEC.optionalFieldOf("realms").forGetter(Pill::realms)
    ).apply(instance, Pill::new));

    /** Realms {@code min} to {@code max} (1-14), both included. */
    public record RealmRange(int min, int max) {
        public static final Codec<RealmRange> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(1, 14).fieldOf("min").forGetter(RealmRange::min),
                Codec.intRange(1, 14).fieldOf("max").forGetter(RealmRange::max)
        ).apply(instance, RealmRange::new));

        public boolean contains(int realm) {
            return realm >= min && realm <= max;
        }
    }

    /** The definition of a pill item, if it has one. */
    /** Colour of Qi that no pill has tinted. */
    public static final int PLAIN_QI = 0x66E0FF;

    public static Optional<Pill> of(HolderLookup.Provider registries, Item item) {
        return registries.lookup(CTDRegistries.PILL)
                .flatMap(lookup -> lookup.listElements()
                        .map(Holder::value)
                        .filter(pill -> pill.item() == item)
                        .findFirst());
    }
}
