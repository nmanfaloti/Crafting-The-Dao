package net.ctd.ctdmod.formation.rune;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Discoveries;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;

/**
 * Runes that have a name and an emblem when they are together. Only the runes of the same kind, rare or not, keep the
 * name away. Loaded from datapack JSON in
 * {@code data/<namespace>/ctdmod/rune_combination/<name>.json}. The name is
 * {@code rune_combination.<namespace>.<name>} and the picture {@code emblem_<name>}.
 *
 * @param effects what they do together, on top of what each of them does, whatever the strength of each
 */
public record RuneCombination(List<ResourceKey<FormationRune>> runes, List<RuneEffect> effects) {
    /** Of the effects. */
    static final float STRENGTH = 1;
    public static final Codec<RuneCombination> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FormationRune.KEY_CODEC.listOf(2, 4).fieldOf("runes").forGetter(RuneCombination::runes),
            RuneEffect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(RuneCombination::effects)
    ).apply(instance, RuneCombination::new));

    /** What they do together, one line for each effect. */
    public List<Component> describe() {
        return effects.stream().map(effect -> effect.describe(STRENGTH)).toList();
    }

    /** Those a player found. On the client, only of the one who plays there. */
    public static Discoveries<RuneCombination> foundBy(Player player) {
        return player.getData(CTDAttachments.DISCOVERIES);
    }

    /** Gives its owner the combination a running formation has now, if they are online and did not have it. */
    public static void discover(ActiveFormation formation) {
        formation.runes().combination().ifPresent(key -> formation.onlineOwner().ifPresent(
                owner -> Discoveries.find(owner, CTDAttachments.DISCOVERIES.get(), key, displayName(key),
                        "message.ctdmod.formation.combination_found")));
    }

    public static Component displayName(ResourceKey<RuneCombination> key) {
        return FormationRune.nameOf("rune_combination", key);
    }
}
