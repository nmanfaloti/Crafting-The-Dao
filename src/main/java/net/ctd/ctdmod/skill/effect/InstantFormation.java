package net.ctd.ctdmod.skill.effect;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationKnowledge;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.brief.BriefFormations;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Draws in the air one of the formations that the caster knows. It acts around them for a moment, at the lowest level it can have, with
 * neither core, rune nor flag.
 *
 * @param lasts  ticks it acts at the first rank
 * @param longer ticks that each rank adds
 * @param reach  for each rank, how many blocks it goes from its centre. The last one counts for all those after
 * @param costs  for each level of a formation, the share of all the Qi someone can hold
 */
public record InstantFormation(int lasts, int longer, List<Integer> reach, Map<FormationLevel, Float> costs) implements SkillEffect {
    /** How far under the caster the ground can be, in blocks. */
    private static final int FALL = 3;
    private static final String KIND = "instant_formation";

    public static final MapCodec<InstantFormation> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(InstantFormation::lasts),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("longer").forGetter(InstantFormation::longer),
            ExtraCodecs.nonEmptyList(Codec.intRange(3, 16).listOf()).fieldOf("reach").forGetter(InstantFormation::reach),
            FormationLevel.perLevelCodec(Codec.floatRange(0, 1)).fieldOf("costs").forGetter(InstantFormation::costs)
    ).apply(in, InstantFormation::new));

    @Override
    public MapCodec<InstantFormation> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(Fact.of(KIND, "lasts", timeAt(rank) / 20f), Fact.of(KIND, "reach", reachAt(rank)));
    }

    private int timeAt(int rank) {
        return lasts + longer * (rank - 1);
    }

    private int reachAt(int rank) {
        return reach.get(Math.min(rank, reach.size()) - 1);
    }

    // ------------------------------------------------------------------ which one

    private static Formation get(Player caster, ResourceLocation id) {
        return caster.registryAccess().registryOrThrow(CTDRegistries.FORMATION).get(id);
    }

    /** Those they know and that serve in a fight, the easiest ones first. */
    @Override
    public List<ResourceLocation> choices(Player caster) {
        return caster.registryAccess().registryOrThrow(CTDRegistries.FORMATION).entrySet().stream()
                .filter(entry -> entry.getValue().instant() && FormationKnowledge.masters(caster, entry.getKey()))
                .sorted(Comparator.<Map.Entry<ResourceKey<Formation>, Formation>, FormationLevel>comparing(entry -> entry.getValue().minLevel())
                        .thenComparing(entry -> entry.getKey().location()))
                .map(entry -> entry.getKey().location()).toList();
    }

    /** The one they chose, or the first one. */
    @Override
    public Optional<ResourceLocation> choice(Player caster) {
        List<ResourceLocation> all = choices(caster);
        return caster.getExistingData(CTDAttachments.INSTANT_FORMATION).filter(all::contains).or(() -> all.stream().findFirst());
    }

    @Override
    public void choose(ServerPlayer caster, ResourceLocation choice) {
        caster.setData(CTDAttachments.INSTANT_FORMATION, choice);
    }

    @Override
    public float cost(Player caster, float usual) {
        return choice(caster).map(id -> costs.get(get(caster, id).minLevel())).orElse(usual);
    }

    // ------------------------------------------------------------------ where

    /** The block over the ground, under the caster. */
    private static Optional<BlockPos> ground(Player caster) {
        Level level = caster.level();
        BlockPos feet = caster.blockPosition();
        for (int i = 0; i <= FALL; i++) {
            BlockPos under = feet.below(i + 1);
            if (!level.getBlockState(under).getCollisionShape(level, under).isEmpty()) {
                return Optional.of(feet.below(i));
            }
        }
        return Optional.empty();
    }

    private Optional<FormationShape> zone(Player caster, int rank) {
        return choice(caster).flatMap(id -> ground(caster).map(core -> BriefFormations.zone(core, get(caster, id), reachAt(rank))));
    }

    @Override
    public Optional<Component> obstacle(Player caster, int rank) {
        if (caster.level().dimensionTypeRegistration().is(FormationRunner.NO_FORMATIONS)) {
            return Optional.of(Component.translatable("message.ctdmod.formation.no_formations_here"));
        }
        if (choice(caster).isEmpty()) {
            return Optional.of(told("none"));
        }
        Optional<FormationShape> zone = zone(caster, rank);
        if (zone.isEmpty()) {
            return Optional.of(told("ground"));
        }
        // a client does not know the zones of the others
        return caster instanceof ServerPlayer player && !BriefFormations.isFree(player, zone.get()) ? Optional.of(told("taken")) : Optional.empty();
    }

    private static Component told(String name) {
        return Component.translatable("message.ctdmod." + KIND + "." + name);
    }

    // ------------------------------------------------------------------ the gesture

    @Override
    public void begin(ServerPlayer caster, SkillGesture gesture, int rank) {
        zone(caster, rank).ifPresent(zone -> BriefFormations.draw(caster, ResourceKey.create(CTDRegistries.FORMATION, choice(caster).orElseThrow()), zone, gesture.strike(), timeAt(rank)));
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        if (BriefFormations.act(caster)) {
            return true;
        }
        SkillCaster.of(caster).refund();
        return false;
    }

    @Override
    public void end(ServerPlayer caster) {
        BriefFormations.giveUp(caster);
    }
}
