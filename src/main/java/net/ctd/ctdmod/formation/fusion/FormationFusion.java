package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.Discoveries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Two kinds of formations that merge when their zones touch. Loaded from datapack JSON in
 * {@code data/<namespace>/ctdmod/formation_fusion/<name>.json}. The name is {@code formation_fusion.<namespace>.<name>}
 * and the picture of its seal {@code fusion_<name>}.
 *
 * @param formations the two kinds
 * @param power      what they do together
 * @param strength   of the power, for the level of the weakest formation
 * @param energyUse  how much more energy each of them uses, 1 for no more
 * @param color      of the seal
 */
public record FormationFusion(List<Member> formations, FusionPower power, Map<FormationLevel, Float> strength,
        float energyUse, TextColor color) {
    /**
     * One of the two formations.
     *
     * @param color of its strand of the ribbon
     */
    public record Member(ResourceKey<Formation> formation, TextColor color) {
        private static final Codec<Member> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(CTDRegistries.FORMATION).fieldOf("formation").forGetter(Member::formation),
                TextColor.CODEC.fieldOf("color").forGetter(Member::color)
        ).apply(instance, Member::new));
    }

    public static final Codec<FormationFusion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Member.CODEC.listOf(2, 2).fieldOf("formations").forGetter(FormationFusion::formations),
            FusionPower.CODEC.fieldOf("power").forGetter(FormationFusion::power),
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_FLOAT).fieldOf("strength")
                    .forGetter(FormationFusion::strength),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("energy_use").forGetter(FormationFusion::energyUse),
            TextColor.CODEC.fieldOf("color").forGetter(FormationFusion::color)
    ).apply(instance, FormationFusion::new));

    /** Those a kind of formation can be in. Also works on the client. */
    static Stream<Holder.Reference<FormationFusion>> with(RegistryAccess registries, ResourceKey<Formation> kind) {
        return registries.registryOrThrow(CTDRegistries.FORMATION_FUSION).holders()
                .filter(fusion -> fusion.value().other(kind).isPresent());
    }

    /** The kind that merges with this one, or empty if this one is not in it. */
    Optional<ResourceKey<Formation>> other(ResourceKey<Formation> kind) {
        ResourceKey<Formation> first = formations.getFirst().formation();
        ResourceKey<Formation> second = formations.getLast().formation();
        return kind.equals(first) ? Optional.of(second) : kind.equals(second) ? Optional.of(first) : Optional.empty();
    }

    /** Colour of the strand of a kind that is in it. */
    public int colorOf(ResourceKey<Formation> kind) {
        return formations.stream().filter(member -> member.formation().equals(kind)).findFirst()
                .map(member -> member.color().getValue()).orElse(color.getValue());
    }

    public static MutableComponent displayName(ResourceKey<FormationFusion> key) {
        return Component.translatable(key.location().toLanguageKey("formation_fusion"));
    }

    /** Those a player found. On the client, only of the one who plays there. */
    public static Discoveries<FormationFusion> foundBy(Player player) {
        return player.getData(CTDAttachments.FUSIONS);
    }

    /** Gives it to the owner of a formation that is in it, if they are online and did not have it. */
    static void discover(ResourceKey<FormationFusion> key, FormationRunner formation) {
        formation.onlineOwner().ifPresent(owner -> Discoveries.find(owner, CTDAttachments.FUSIONS.get(), key,
                displayName(key), "message.ctdmod.formation.fusion_found"));
    }
}
