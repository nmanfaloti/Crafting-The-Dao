package net.ctd.ctdmod.cultivation;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** How gains are written. */
public final class GainsText {
    private static final DecimalFormat NUMBER = new DecimalFormat("+0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private GainsText() {
    }

    /** As "+15 % blow damage". */
    public static Component of(CultivationGains.Gain gain, double amount) {
        boolean isShare = gain.operation() != AttributeModifier.Operation.ADD_VALUE;
        return Component.translatable(isShare ? "cultivation.ctdmod.gain.share" : "cultivation.ctdmod.gain", NUMBER.format(isShare ? amount * 100 : amount), gain.name());
    }

    public static Component reserve(float amount) {
        return Component.translatable("cultivation.ctdmod.gain", NUMBER.format(amount), Component.translatable("page.ctdmod.cultivation.reserve"));
    }
}
