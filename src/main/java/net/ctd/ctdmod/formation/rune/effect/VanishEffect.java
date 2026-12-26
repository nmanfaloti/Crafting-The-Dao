package net.ctd.ctdmod.formation.rune.effect;

import java.util.Locale;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.RuneInvisibility;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;

/** A friend becomes invisible for a moment. */
public record VanishEffect(Occasion occasion, float seconds)
        implements RebirthEffect, ArrivalEffect {
    public enum Occasion implements StringRepresentable {
        /** The owner of a Blood Sacrifice kills an enemy. */
        KILL,
        /** The formation saves someone. */
        REBIRTH,
        /** A friend enters the zone. */
        ENTRY,
        /** Someone went through a rift. */
        ARRIVAL;

        private static final Codec<Occasion> CODEC = StringRepresentable.fromEnum(Occasion::values);

        private Component displayName() {
            return Component.translatable("rune_effect.ctdmod.vanish." + getSerializedName());
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final MapCodec<VanishEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Occasion.CODEC.fieldOf("occasion").forGetter(VanishEffect::occasion),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(VanishEffect::seconds)
    ).apply(instance, VanishEffect::new));

    @Override
    public MapCodec<VanishEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("vanish", occasion.displayName(), RuneEffect.number(seconds * strength));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (occasion == Occasion.ENTRY) {
            level.players().stream().filter(player -> formation.shape().contains(player.position())
                            && FormationFriends.isFriend(formation, player)
                            && Cooldowns.startOnEntry(formation, player, "vanished", 0))
                    .forEach(player -> hide(player, strength * formation.efficiency()));
        }
    }

    @Override
    public void onRebirth(ActiveFormation formation, LivingEntity saved, float power) {
        if (occasion == Occasion.REBIRTH) {
            hide(saved, power);
        }
    }

    @Override
    public void onArrival(LivingEntity traveler, float strength) {
        if (occasion == Occasion.ARRIVAL) {
            hide(traveler, strength);
        }
    }

    /** Hides someone if the runes of a formation do it on this occasion. */
    public static void apply(ActiveFormation formation, Occasion occasion, LivingEntity friend) {
        formation.runes().effects(VanishEffect.class).filter(applied -> applied.effect().occasion() == occasion)
                .forEach(applied -> applied.effect().hide(friend, applied.strength() * formation.efficiency()));
    }

    private void hide(LivingEntity friend, float power) {
        RuneInvisibility.hide(friend, CTDMobEffects.ticks(seconds * power));
    }
}
