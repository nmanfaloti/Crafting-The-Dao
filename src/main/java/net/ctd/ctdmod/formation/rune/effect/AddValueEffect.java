package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Like {@link ChangeValueEffect}, for a value that is a number of things and not a share.
 *
 * @param value  see {@link net.ctd.ctdmod.formation.rune.RuneValues}
 * @param amount added to it
 */
public record AddValueEffect(ResourceLocation value, float amount) implements RuneEffect {
    public static final MapCodec<AddValueEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("value").forGetter(AddValueEffect::value),
            Codec.FLOAT.fieldOf("amount").forGetter(AddValueEffect::amount)
    ).apply(instance, AddValueEffect::new));

    @Override
    public MapCodec<AddValueEffect> codec() {
        return CODEC;
    }

    @Override
    public float change(ResourceLocation changed, Level level) {
        return changed.equals(value) ? amount : 0;
    }

    @Override
    public Component describe(float strength) {
        float added = amount * strength;
        return RuneEffect.line("add_value", (added > 0 ? "+" : "") + RuneEffect.number(added),
                Component.translatable("rune_value." + value.getNamespace() + "." + value.getPath()));
    }
}
