package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.core.definition.CTDMobEffects;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.CenterAction;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.LetAnimalsEffect;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.formation.teleportation.SpatialLink;
import net.ctd.ctdmod.formation.teleportation.SpatialLinker;
import net.ctd.ctdmod.formation.teleportation.SpatialLinks;
import net.ctd.ctdmod.formation.teleportation.SpatialRifts;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.formation.VoidStoneItem;
import net.ctd.ctdmod.menu.DestinationMenu;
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
 * @param xpIntervalTicks time before the owner gets this XP again, from any rift
 * @param openTicks      how long a rift stays open
 * @param cooldownTicks  time before opening another one
 * @param maxSeenCreatures how many creatures and objects are seen through a rift, besides the players
 */
public record TeleportationEffect(Map<FormationLevel, Power> powers, Map<FormationLevel, Range> runeRanges,
        Map<ItemGrade, Range> fuelRanges, float backlashDamage, int xpPerOpening, int xpIntervalTicks, int openTicks,
        int cooldownTicks, int maxSeenCreatures)
        implements FormationEffect {
    private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

    /**
     * @param travelers      how many players a rift lets through, or empty for no limit
     * @param qiCost         share of their full Qi each player spends
     * @param backlashChance chance that a player gets hurt on arrival
     * @param animals        whether animals can go through too
     * @param destinations   how many formations it can be linked to at the same time, or empty for no limit
     */
    public record Power(Optional<Integer> travelers, float qiCost, float backlashChance, boolean animals,
            Optional<Integer> destinations) {
        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("travelers").forGetter(Power::travelers),
                SHARE.fieldOf("qi_cost").forGetter(Power::qiCost),
                SHARE.optionalFieldOf("backlash_chance", 0f).forGetter(Power::backlashChance),
                Codec.BOOL.optionalFieldOf("animals", false).forGetter(Power::animals),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("destinations").forGetter(Power::destinations)
        ).apply(instance, Power::new));

        /** The same as its destinations, to compare with a number of links. */
        public int places() {
            return destinations.orElse(Integer.MAX_VALUE);
        }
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

        /** @param reach what its distance is multiplied by */
        boolean covers(GlobalPos from, GlobalPos to, float reach) {
            return from.dimension().equals(to.dimension())
                    ? blocks.isEmpty() || Math.sqrt(from.pos().distSqr(to.pos())) <= blocks.get() * reach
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
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("xp_interval_ticks").forGetter(TeleportationEffect::xpIntervalTicks),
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
        lines.add(power.destinations().map(places -> FormationEffect.line("teleportation.destinations", places))
                .orElseGet(() -> FormationEffect.line("teleportation.destinations.no_limit")));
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

    /** How many links a formation with this effect can have at its level. */
    public static int placesOf(FormationRunner formation) {
        return ((TeleportationEffect) formation.effect()).powerOf(formation).places();
    }

    /** What its rifts allow now, with its runes. */
    public Power powerOf(ActiveFormation formation) {
        Power power = powers.get(formation.powerLevel());
        ActiveRunes runes = formation.runes();
        return new Power(power.travelers(), power.qiCost() * runes.change(RuneValues.QI_COST, 1, 1),
                power.backlashChance(),
                power.animals() || runes.effects(LetAnimalsEffect.class).findAny().isPresent(),
                power.destinations());
    }

    public float backlashDamageOf(ActiveFormation formation) {
        return backlashDamage * formation.runes().change(RuneValues.BACKLASH, 1, 1);
    }

    public int openTicksOf(ActiveFormation formation) {
        return openTicks + CTDMobEffects.ticks(formation.runes().change(RuneValues.RIFT_TIME, 0, 1));
    }

    private static float reachOf(ActiveFormation formation) {
        return formation.runes().change(RuneValues.RIFT_RANGE, 1, 1);
    }

    /** Whether the formation can open a rift between these two positions. */
    public boolean reaches(ActiveFormation formation, GlobalPos from, GlobalPos to) {
        return formation.fuelGrade().map(grade -> fuelRanges.getOrDefault(grade, Range.NONE))
                .orElseGet(() -> runeRanges.getOrDefault(formation.powerLevel(), Range.NONE))
                .covers(from, to, reachOf(formation));
    }

    /** The lowest grade of fuel with which the formation could open a rift between these two positions. */
    public Optional<ItemGrade> gradeFor(ActiveFormation formation, GlobalPos from, GlobalPos to) {
        return Arrays.stream(ItemGrade.values()).filter(grade -> fuelRanges.getOrDefault(grade, Range.NONE)
                .covers(from, to, reachOf(formation))).findFirst();
    }

    @Override
    public boolean opensScreenWhileSneaking(ActiveFormation formation) {
        return SpatialLinks.exist(formation);
    }

    /** The owner can also change the list from the screen, when a click would open the only rift. */
    @Override
    public Optional<CenterAction> centerAction(ActiveFormation formation) {
        return SpatialLinks.exist(formation)
                ? Optional.of(new CenterAction(Component.translatable("gui.ctdmod.destinations.button"),
                        Component.translatable("gui.ctdmod.destinations.button.tip")))
                : Optional.empty();
    }

    @Override
    public void act(ActiveFormation formation, ServerPlayer owner) {
        DestinationMenu.open(formation, this, owner);
    }

    /**
     * With a Void Stone: links the formation. With an empty hand: opens the rift, or the list when there are several,
     * but not while sneaking.
     */
    @Override
    public boolean useCenter(ActiveFormation formation, Player player) {
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof VoidStoneItem) {
            if (player instanceof ServerPlayer serverPlayer) {
                FormationCenter.runnerAt(player.level(), formation.core())
                        .ifPresent(runner -> SpatialLinker.use(runner, serverPlayer, held));
            }
            return true;
        }
        List<SpatialLink> links = SpatialLinks.of(formation).all();
        if (!held.isEmpty() || player.isShiftKeyDown() || links.isEmpty()) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer
                && FormationFriends.checkRight(formation, serverPlayer, GuestRight.TELEPORTATION)) {
            if (links.size() == 1) {
                SpatialRifts.open(formation, this, links.getFirst(), serverPlayer);
            } else {
                DestinationMenu.open(formation, this, serverPlayer);
            }
        }
        return true;
    }

    @Override
    public boolean isReady(ActiveFormation formation) {
        return SpatialLinks.exist(formation);
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        TeleportationInsight.fill(formation, this, tooltip);
    }
}
