package net.ctd.ctdmod.forge;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A weapon on its way from the hearth to the water: liquid metal, then a blade still red. It carries what every trial was worth.
 *
 * @param weapon code of the weapon it becomes
 * @param scores of each trial by the order of its {@link ForgingGame.Stage}; 1 until it is played
 * @param reds   mistakes that still weigh on it, when the elements fight
 * @param flame  the one that melted it, empty for an ordinary fire
 * @param power  share of that flame its owner drew, 0 to 1
 * @param shaped whether the hammer has made a blade of it
 */
public record Billet(int weapon, Optional<ForgeElement> element, List<Float> scores, int folds, int reds, Optional<ResourceLocation> flame, float power, boolean shaped) {
    private static final int TRIALS = ForgingGame.Stage.QUENCHING.ordinal() + 1;
    public static final Codec<Billet> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, WeaponKind.values().length * 6 - 1).fieldOf("weapon").forGetter(Billet::weapon),
            ForgeElement.CODEC.optionalFieldOf("element").forGetter(Billet::element),
            Codec.floatRange(0, 1).listOf(TRIALS, TRIALS).fieldOf("scores").forGetter(Billet::scores),
            Codec.intRange(0, 2).optionalFieldOf("folds", 0).forGetter(Billet::folds),
            Codec.intRange(0, 100).optionalFieldOf("reds", 0).forGetter(Billet::reds),
            ResourceLocation.CODEC.optionalFieldOf("flame").forGetter(Billet::flame),
            Codec.floatRange(0, 1).optionalFieldOf("power", 1f).forGetter(Billet::power),
            Codec.BOOL.optionalFieldOf("shaped", false).forGetter(Billet::shaped)).apply(i, Billet::new));

    /** Nothing done yet. */
    public static Billet raw(SpiritWeaponItem weapon, Optional<ForgeElement> element, Optional<ForgeFlame.Burning> fire) {
        return new Billet(weapon.code(), element, Collections.nCopies(TRIALS, 1f), 0, 0, fire.map(burning -> burning.flame().key().location()),
                fire.map(ForgeFlame.Burning::power).orElse(1f), false);
    }

    public SpiritWeaponItem result() {
        return ForgeWeapons.of(WeaponKind.values()[weapon / 6], WeaponRank.values()[weapon % 6]);
    }

    /** What it is worth at the hearth. */
    public float melted() {
        return scores.getFirst();
    }

    public Optional<ForgeFlame.Burning> fire(HolderLookup.Provider registries) {
        return flame.flatMap(id -> registries.lookupOrThrow(CTDRegistries.ALCHEMY_FLAME).get(ResourceKey.create(CTDRegistries.ALCHEMY_FLAME, id)))
                .map(holder -> new ForgeFlame.Burning(holder, power));
    }

    public ItemStack stack() {
        ItemStack stack = new ItemStack(Forge.MOLTEN_METAL.get());
        stack.set(Forge.BILLET.get(), this);
        return stack;
    }
}
