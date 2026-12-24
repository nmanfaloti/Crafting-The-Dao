package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Changes a value of the formation.
 *
 * @param value  see {@link net.ctd.ctdmod.formation.rune.RuneValues}
 * @param amount share added to it
 */
public record ChangeValueEffect(ResourceLocation value, float amount) implements RuneEffect {
    public static final MapCodec<ChangeValueEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("value").forGetter(ChangeValueEffect::value),
            Codec.FLOAT.fieldOf("amount").forGetter(ChangeValueEffect::amount)
    ).apply(instance, ChangeValueEffect::new));

    @Override
    public MapCodec<ChangeValueEffect> codec() {
        return CODEC;
    }

    @Override
    public float change(ResourceLocation changed, Level level) {
        return changed.equals(value) ? amount : 0;
    }

    @Override
    public Component describe(float strength) {
        float percent = amount * strength * 100;
        return RuneEffect.line("change_value", (percent > 0 ? "+" : "") + RuneEffect.number(percent),
                Component.translatable("rune_value." + value.getNamespace() + "." + value.getPath()));
    }
}
