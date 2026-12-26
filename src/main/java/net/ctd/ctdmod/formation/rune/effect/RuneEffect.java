package net.ctd.ctdmod.formation.rune.effect;

import java.text.DecimalFormat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Something a rune does to a formation. To add one: write a record implementing this interface, register its codec in
 * {@link RuneEffectTypes}, and name it in the {@code "runes"} of a formation. Its strength multiplies what it does.
 */
public interface RuneEffect {
    Codec<RuneEffect> CODEC = CTDRegistries.RUNE_EFFECT_TYPES.byNameCodec().dispatch(RuneEffect::codec, codec -> codec);

    MapCodec<? extends RuneEffect> codec();

    /** One line for the tooltip of the rune. */
    Component describe(float strength);

    /**
     * What it adds now to a value of the formation, see {@link net.ctd.ctdmod.formation.rune.RuneValues}. Also
     * called on the client.
     */
    default float change(ResourceLocation value, Level level) {
        return 0;
    }

    /** Called once per second while the formation runs. */
    default void tick(ActiveFormation formation, ServerLevel level, float strength) {
    }

    /** Whether something done again and again is to be done in this second, at the same time for all formations. */
    static boolean isMoment(ServerLevel level, int seconds) {
        return level.getGameTime() / SharedConstants.TICKS_PER_SECOND % seconds == 0;
    }

    /** A translated line of a tooltip. */
    static Component line(String name, Object... args) {
        return Component.translatable("rune_effect.ctdmod." + name, args);
    }

    /** A number for a tooltip, without useless digits. */
    static String number(float number) {
        return new DecimalFormat("0.##").format(number);
    }
}
