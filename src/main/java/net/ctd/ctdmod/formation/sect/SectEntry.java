package net.ctd.ctdmod.formation.sect;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What the owner of a formation sees of it in their list.
 *
 * @param energy    how long it can still run, or what else feeds it
 * @param alerts    whether the owner is told about what happens to it
 * @param protector centre of the formation protecting it, in the same dimension
 */
public record SectEntry(Component name, FormationLevel level, SectState state, Component energy, boolean alerts,
        Optional<BlockPos> protector) {
    static final Codec<SectEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ComponentSerialization.CODEC.fieldOf("name").forGetter(SectEntry::name),
            FormationLevel.CODEC.fieldOf("level").forGetter(SectEntry::level),
            SectState.CODEC.fieldOf("state").forGetter(SectEntry::state),
            ComponentSerialization.CODEC.fieldOf("energy").forGetter(SectEntry::energy),
            Codec.BOOL.fieldOf("alerts").forGetter(SectEntry::alerts),
            BlockPos.CODEC.optionalFieldOf("protector").forGetter(SectEntry::protector)
    ).apply(instance, SectEntry::new));

    static final StreamCodec<RegistryFriendlyByteBuf, SectEntry> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, SectEntry::name,
            ByteBufCodecs.fromCodec(FormationLevel.CODEC), SectEntry::level,
            SectState.STREAM_CODEC, SectEntry::state,
            ComponentSerialization.STREAM_CODEC, SectEntry::energy,
            ByteBufCodecs.BOOL, SectEntry::alerts,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs::optional), SectEntry::protector,
            SectEntry::new);

    /** A formation as it is now. It must have a plan. */
    static SectEntry of(FormationRunner formation) {
        return new SectEntry(formation.displayName(), formation.powerLevel(), SectState.of(formation),
                energyOf(formation), formation.journal().hasAlerts(), formation.protector().center());
    }

    private static Component energyOf(FormationRunner formation) {
        if (!formation.needsFuel()) {
            return Component.translatable(FormationInsight.KEY + "no_fuel");
        }
        return formation.isFedBySource() ? Component.translatable(FormationInsight.KEY + "fed")
                : Component.translatable(FormationInsight.KEY + "time_left", formation.minutesLeft());
    }
}
