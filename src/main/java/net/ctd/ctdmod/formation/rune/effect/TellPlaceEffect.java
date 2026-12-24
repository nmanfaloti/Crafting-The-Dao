package net.ctd.ctdmod.formation.rune.effect;

import java.util.List;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * A formation that watches its zone tells again and again where the intruders are.
 *
 * @param seconds between two times
 */
public record TellPlaceEffect(int seconds) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;
    private static final String MESSAGE = "message.ctdmod.celestial_eye.";
    public static final MapCodec<TellPlaceEffect> CODEC = ExtraCodecs.POSITIVE_INT.fieldOf("seconds")
            .xmap(TellPlaceEffect::new, TellPlaceEffect::seconds);

    @Override
    public MapCodec<TellPlaceEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("tell_place", seconds);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (level.getGameTime() / TICKS_PER_SECOND % seconds != 0) {
            return;
        }
        List<LivingEntity> intruders = formation.formation().effect().targetsOf(formation).stream()
                .filter(visitor -> FormationFriends.isIntruder(formation, visitor)).toList();
        if (!intruders.isEmpty()) {
            Component message = Component.translatable(MESSAGE + "places", ComponentUtils.formatList(intruders,
                    intruder -> Component.translatable(MESSAGE + "place", intruder.getName(),
                            OwnerAlert.placeOf(intruder))));
            OwnerAlert.listenersOf(formation).forEach(listener -> FormationRunner.tell(listener, message));
        }
    }
}
