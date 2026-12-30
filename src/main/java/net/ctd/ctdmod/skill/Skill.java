package net.ctd.ctdmod.skill;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;

/**
 * An art of Qi, that needs no weapon: {@code data/<namespace>/ctdmod/skill/<name>.json}.
 *
 * @param realm   the lowest one that can learn it and cast it
 * @param qi      what it costs at the first rank, as a share of all the Qi someone can hold
 * @param gesture what the body does
 * @param again   what the body does to end it before its time, for one that lasts
 * @param effect  what comes of it
 * @param sect    the one that keeps it to itself: only its members leave its manual
 */
public record Skill(int realm, float qi, SkillGesture gesture, Optional<SkillGesture> again, SkillMastery mastery, SkillEffect effect, Optional<ResourceLocation> sect) {
    public static final Codec<Skill> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("realm").forGetter(Skill::realm),
            Codec.floatRange(0, 1).fieldOf("qi").forGetter(Skill::qi),
            SkillGesture.CODEC.fieldOf("gesture").forGetter(Skill::gesture),
            SkillGesture.CODEC.optionalFieldOf("again").forGetter(Skill::again),
            SkillMastery.CODEC.fieldOf("mastery").forGetter(Skill::mastery),
            SkillEffect.CODEC.fieldOf("effect").forGetter(Skill::effect),
            ResourceLocation.CODEC.optionalFieldOf("sect").forGetter(Skill::sect)
    ).apply(in, Skill::new));

    /** What it costs at this rank. */
    public float cost(int rank) {
        return qi * mastery.costAt(rank);
    }

    /** The same for this caster, when it depends on what they chose. */
    public float cost(Player caster, int rank) {
        return effect.cost(caster, qi) * mastery.costAt(rank);
    }

    public Component realmName() {
        return Component.literal(CultivationTier.getFromLevel(realm).getName());
    }
}
