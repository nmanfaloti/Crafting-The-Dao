package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * The enemies of the zone hurt less, as {@link RuneValues#ENEMY_DAMAGE} says, and are seen to be weaker.
 *
 * @param share of their damage they lose
 */
public record WeakenEnemiesEffect(float share) implements RuneEffect {
    /** Seconds between two times the enemies are shown. */
    private static final int SHOW_INTERVAL = 3;
    public static final MapCodec<WeakenEnemiesEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(WeakenEnemiesEffect::share)
    ).apply(instance, WeakenEnemiesEffect::new));

    @Override
    public MapCodec<WeakenEnemiesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("weaken_enemies", RuneEffect.number(share * strength * 100));
    }

    @Override
    public float change(ResourceLocation changed, Level level) {
        return changed.equals(RuneValues.ENEMY_DAMAGE) ? -share : 0;
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (RuneEffect.isMoment(level, SHOW_INTERVAL)) {
            FormationFriends.enemiesIn(formation).forEach(enemy -> CombinationLight.show(formation, enemy, 2));
        }
    }
}
