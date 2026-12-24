package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Adds to a value of the formation at some moments only, see {@link ChangeValueEffect}. */
public record ChangeValueWhenEffect(RuneMoment moment, ResourceLocation value, float amount) implements RuneEffect {
    public static final MapCodec<ChangeValueWhenEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            RuneMoment.CODEC.fieldOf("moment").forGetter(ChangeValueWhenEffect::moment),
            ResourceLocation.CODEC.fieldOf("value").forGetter(ChangeValueWhenEffect::value),
            Codec.FLOAT.fieldOf("amount").forGetter(ChangeValueWhenEffect::amount)
    ).apply(instance, ChangeValueWhenEffect::new));

    @Override
    public MapCodec<ChangeValueWhenEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("change_value_when", new ChangeValueEffect(value, amount).describe(strength),
                moment.displayName());
    }

    @Override
    public float change(ResourceLocation changed, Level level) {
        return changed.equals(value) && moment.isNow(level) ? amount : 0;
    }
}
