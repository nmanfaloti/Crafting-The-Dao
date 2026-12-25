package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.formation.teleportation.SpatialLink;
import net.ctd.ctdmod.formation.teleportation.SpatialLinker;
import net.ctd.ctdmod.formation.teleportation.SpatialRifts;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.formation.VoidStoneItem;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Opens a rift to another formation linked with a Void Stone, see {@code docs/specs/formations-teleportation.md}.
 *
 * @param powers         what a rift allows at each level
 * @param runeRanges     how far a formation without fuel reaches, for each level
 * @param fuelRanges     how far a formation reaches with a fuel of each grade
 * @param backlashDamage health lost by a backlash, which never kills
 * @param xpPerOpening   XP of the owner for each rift that was used
 * @param openTicks      how long a rift stays open
 * @param cooldownTicks  time before opening another one
 * @param maxSeenCreatures how many creatures and objects are seen through a rift, besides the players
 */
public record TeleportationEffect(Map<FormationLevel, Power> powers, Map<FormationLevel, Range> runeRanges,
        Map<ItemGrade, Range> fuelRanges, float backlashDamage, int xpPerOpening, int openTicks, int cooldownTicks,
        int maxSeenCreatures)
        implements FormationEffect {
    private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

    /**
     * @param travelers      how many players a rift lets through, or empty for no limit
     * @param qiCost         share of their full Qi each player spends
     * @param backlashChance chance that a player gets hurt on arrival
     * @param animals        whether animals can go through too
     */
    public record Power(Optional<Integer> travelers, float qiCost, float backlashChance, boolean animals) {
        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("travelers").forGetter(Power::travelers),
                SHARE.fieldOf("qi_cost").forGetter(Power::qiCost),
                SHARE.optionalFieldOf("backlash_chance", 0f).forGetter(Power::backlashChance),
                Codec.BOOL.optionalFieldOf("animals", false).forGetter(Power::animals)
        ).apply(instance, Power::new));
    }

    /**
     * How far a rift can lead.
     *
     * @param blocks          the largest distance, or empty for no limit
     * @param otherDimensions whether it can lead to another dimension
     */
    public record Range(Optional<Integer> blocks, boolean otherDimensions) {
        static final Range NONE = new Range(Optional.of(0), false);

        static final Codec<Range> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("blocks").forGetter(Range::blocks),
                Codec.BOOL.optionalFieldOf("other_dimensions", false).forGetter(Range::otherDimensions)
        ).apply(instance, Range::new));

        boolean covers(GlobalPos from, GlobalPos to) {
            return from.dimension().equals(to.dimension())
                    ? blocks.isEmpty() || from.pos().distSqr(to.pos()) <= (double) blocks.get() * blocks.get()
                    : otherDimensions;
        }

        private Component describe() {
            return blocks.map(distance -> FormationEffect.line("teleportation.range", distance))
                    .orElseGet(() -> FormationEffect.line(
                            otherDimensions ? "teleportation.range.anywhere" : "teleportation.range.world"));
        }
    }

    public static final MapCodec<TeleportationEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Power.CODEC).fieldOf("powers").forGetter(TeleportationEffect::powers),
            Codec.unboundedMap(FormationLevel.CODEC, Range.CODEC).fieldOf("rune_ranges")
                    .forGetter(TeleportationEffect::runeRanges),
            Codec.unboundedMap(FormationFuel.GRADE_CODEC, Range.CODEC).fieldOf("fuel_ranges")
                    .forGetter(TeleportationEffect::fuelRanges),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("backlash_damage").forGetter(TeleportationEffect::backlashDamage),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("xp_per_opening").forGetter(TeleportationEffect::xpPerOpening),
            ExtraCodecs.POSITIVE_INT.fieldOf("open_ticks").forGetter(TeleportationEffect::openTicks),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("cooldown_ticks").forGetter(TeleportationEffect::cooldownTicks),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_seen_creatures").forGetter(TeleportationEffect::maxSeenCreatures)
    ).apply(instance, TeleportationEffect::new));

    @Override
    public MapCodec<TeleportationEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        List<Component> lines = new ArrayList<>();
        lines.add(power.travelers().map(travelers -> FormationEffect.line("teleportation.travelers", travelers))
                .orElseGet(() -> FormationEffect.line("teleportation.no_limit")));
        lines.add(FormationEffect.line("teleportation.qi", FormationEffect.percent(power.qiCost())));
        if (power.backlashChance() > 0) {
            lines.add(FormationEffect.line("teleportation.backlash", FormationEffect.percent(power.backlashChance()),
                    RuneEffect.number(backlashDamage)));
        }
        if (power.animals()) {
            lines.add(FormationEffect.line("teleportation.animals"));
        }
        if (runeRanges.containsKey(level)) {
            lines.add(FormationEffect.line("teleportation.runes", runeRanges.get(level).describe()));
        }
        Arrays.stream(ItemGrade.values()).filter(fuelRanges::containsKey).forEach(grade -> lines.add(
                FormationEffect.line("teleportation.fuel", grade.displayName(), fuelRanges.get(grade).describe())));
        lines.add(FormationEffect.line("teleportation.open", FormationEffect.seconds(openTicks)));
        return lines;
    }

    public Power powerOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel());
    }

    /** Whether the formation can open a rift between these two positions. */
    public boolean reaches(ActiveFormation formation, GlobalPos from, GlobalPos to) {
        return formation.fuelGrade().map(grade -> fuelRanges.getOrDefault(grade, Range.NONE))
                .orElseGet(() -> runeRanges.getOrDefault(formation.powerLevel(), Range.NONE)).covers(from, to);
    }

    /** The lowest grade of fuel able to open a rift between these two positions. */
    public Optional<ItemGrade> gradeFor(GlobalPos from, GlobalPos to) {
        return Arrays.stream(ItemGrade.values())
                .filter(grade -> fuelRanges.getOrDefault(grade, Range.NONE).covers(from, to)).findFirst();
    }

    @Override
    public boolean opensScreenWhileSneaking(ActiveFormation formation) {
        return SpatialLink.exists(formation);
    }

    /** With a Void Stone: links the formation. With an empty hand: opens the rift, but not while sneaking. */
    @Override
    public boolean useCenter(ActiveFormation formation, Player player) {
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof VoidStoneItem) {
            if (player instanceof ServerPlayer serverPlayer) {
                FormationCenter.runnerAt(player.level(), formation.shape().core())
                        .ifPresent(runner -> SpatialLinker.use(runner, serverPlayer, held));
            }
            return true;
        }
        Optional<SpatialLink> link = SpatialLink.of(formation);
        if (!held.isEmpty() || player.isShiftKeyDown() || link.isEmpty()) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            SpatialRifts.open(formation, this, link.get(), serverPlayer);
        }
        return true;
    }

    @Override
    public boolean isReady(ActiveFormation formation) {
        return SpatialLink.exists(formation);
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        TeleportationInsight.fill(formation, this, tooltip);
    }
}
