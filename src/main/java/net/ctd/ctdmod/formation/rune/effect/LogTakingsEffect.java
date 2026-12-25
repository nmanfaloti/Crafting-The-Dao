package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.journal.FormationEvent;
import net.ctd.ctdmod.formation.journal.FormationEventKind;
import net.ctd.ctdmod.formation.journal.Taking;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The journal of a Storage tells who took what in its chests, the owner aside.
 *
 * @param times how many of the last ones it keeps
 */
public record LogTakingsEffect(int times) implements RuneEffect {
    public static final MapCodec<LogTakingsEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("times").forGetter(LogTakingsEffect::times)
    ).apply(instance, LogTakingsEffect::new));

    @Override
    public MapCodec<LogTakingsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("log_takings", times);
    }

    /** Writes that a player took something, if the runes of a formation ask for it. */
    public static void write(ActiveFormation formation, Player player, ItemStack taken) {
        if (!taken.isEmpty() && !formation.canBeUsedBy(player)) {
            formation.runes().effects(LogTakingsEffect.class).findFirst().ifPresent(applied -> formation.journal()
                    .add(new FormationEvent(FormationEventKind.TAKEN, Taking.of(player, taken).toDetail(),
                            formation.level().getGameTime()), applied.effect().times()));
        }
    }
}
