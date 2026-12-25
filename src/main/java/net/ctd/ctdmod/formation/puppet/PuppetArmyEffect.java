package net.ctd.ctdmod.formation.puppet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Optional;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.CenterAction;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.QiPrice;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * Brings to life warriors of stone that guard the zone, see {@link PuppetArmy}.
 *
 * @param powers        what the puppets are at each level
 * @param mostPerSect   how many the formations linked together may have
 * @param guardRange    how far the other zones they defend may be, in blocks between the centres
 * @param followRange   how far from the centre they follow their owner, in blocks
 * @param chaseRange    how far out of the zones they follow an enemy, in blocks
 * @param repair        health they get back each second out of a fight
 * @param returnSeconds before a destroyed one is whole again
 * @param qiCost        for the owner to have it at once, as a share of the most Qi they can hold
 * @param sizes         heights the owner can choose, in blocks. The first one is the usual one
 * @param reach         how far from them they hit, in blocks for each block of their height
 */
public record PuppetArmyEffect(Map<FormationLevel, Power> powers, int mostPerSect, int guardRange, int followRange,
        int chaseRange, float repair, int returnSeconds, float qiCost, List<Float> sizes, float reach)
        implements FormationEffect {
    /** @param damage of each hit */
    public record Power(int puppets, float health, float damage) {
        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("puppets").forGetter(Power::puppets),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("health").forGetter(Power::health),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(Power::damage)
        ).apply(instance, Power::new));
    }

    public static final MapCodec<PuppetArmyEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Power.CODEC).fieldOf("powers").forGetter(PuppetArmyEffect::powers),
            ExtraCodecs.POSITIVE_INT.fieldOf("most_per_sect").forGetter(PuppetArmyEffect::mostPerSect),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("guard_range").forGetter(PuppetArmyEffect::guardRange),
            ExtraCodecs.POSITIVE_INT.fieldOf("follow_range").forGetter(PuppetArmyEffect::followRange),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("chase_range").forGetter(PuppetArmyEffect::chaseRange),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("repair").forGetter(PuppetArmyEffect::repair),
            ExtraCodecs.POSITIVE_INT.fieldOf("return_seconds").forGetter(PuppetArmyEffect::returnSeconds),
            Codec.floatRange(0, 1).fieldOf("qi_cost").forGetter(PuppetArmyEffect::qiCost),
            ExtraCodecs.nonEmptyList(ExtraCodecs.POSITIVE_FLOAT.listOf()).fieldOf("sizes")
                    .forGetter(PuppetArmyEffect::sizes),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(PuppetArmyEffect::reach)
    ).apply(instance, PuppetArmyEffect::new));

    @Override
    public MapCodec<PuppetArmyEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        return List.of(
                FormationEffect.line("puppet_army", power.puppets(), RuneEffect.number(power.health()),
                        RuneEffect.number(power.damage())),
                FormationEffect.line("puppet_army.repair", RuneEffect.number(repair)),
                FormationEffect.line("puppet_army.return", returnSeconds, FormationEffect.percent(qiCost)),
                FormationEffect.line("puppet_army.size", RuneEffect.number(sizes.getFirst()),
                        RuneEffect.number(sizes.getLast())),
                FormationEffect.line("puppet_army.orders", followRange),
                FormationEffect.line("puppet_army.sect", guardRange, mostPerSect));
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new PuppetArmy(formation, this);
    }

    // VALUES

    Power powerOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel());
    }

    float healthOf(ActiveFormation formation) {
        return powerOf(formation).health() * formation.runes().change(RuneValues.PUPPET_HEALTH, 1, 1);
    }

    int returnTicks(ActiveFormation formation) {
        return Math.round(returnSeconds * SharedConstants.TICKS_PER_SECOND
                * formation.runes().change(RuneValues.PUPPET_RETURN, 1, 1));
    }

    /** Height of the puppets, as chosen by the owner. */
    float sizeOf(ActiveFormation formation) {
        float chosen = PuppetData.of(formation).size();
        return sizes.contains(chosen) ? chosen : sizes.getFirst();
    }

    // WHAT THE OWNER CAN ASK

    /** The destroyed puppet that is the last to be whole again, if any. */
    private OptionalInt broken(ActiveFormation formation) {
        PuppetData data = PuppetData.of(formation);
        long time = formation.level().getGameTime();
        return IntStream.range(0, data.allowed()).filter(index -> data.puppet(index).isBroken(time)).boxed()
                .max(Comparator.comparingLong(index -> data.puppet(index).returnAt()))
                .map(OptionalInt::of).orElse(OptionalInt.empty());
    }

    @Override
    public Optional<CenterAction> centerAction(ActiveFormation formation) {
        return broken(formation).isEmpty() ? Optional.empty()
                : Optional.of(new CenterAction(FormationEffect.line("puppet_army.recall"),
                        FormationEffect.line("puppet_army.recall.tip", FormationEffect.percent(qiCost))));
    }

    @Override
    public void act(ActiveFormation formation, ServerPlayer owner) {
        int index = broken(formation).orElseThrow();
        QiPrice price = QiPrice.of(formation, owner, qiCost);
        if (!price.isPayable()) {
            price.refuse();
            return;
        }
        price.pay();
        PuppetData.of(formation).with(index, PuppetState.NEW).saveTo(formation);
        FormationRunner.tell(owner, Component.translatable("message.ctdmod.formation.puppet_recalled"));
    }

    @Override
    public Optional<CenterAction> setting(ActiveFormation formation) {
        return Optional.of(new CenterAction(
                FormationEffect.line("puppet_army.choose_size", RuneEffect.number(sizeOf(formation))),
                FormationEffect.line("puppet_army.choose_size.tip")));
    }

    /** The next size, then the first one again. */
    @Override
    public void changeSetting(ActiveFormation formation) {
        int next = (sizes.indexOf(sizeOf(formation)) + 1) % sizes.size();
        PuppetData.of(formation).withSize(sizes.get(next)).saveTo(formation);
    }

    @Override
    public Optional<CenterAction> order(ActiveFormation formation) {
        PuppetData data = PuppetData.of(formation);
        PuppetOrder order = data.order();
        return Optional.of(new CenterAction(order.label(), order.description(order == PuppetOrder.GUARD
                ? data.post().map(BlockPos::toShortString).orElse("") : followRange)));
    }

    /** The next order, then the first one again. One that cannot be given now is skipped. */
    @Override
    public Optional<Component> changeOrder(ActiveFormation formation, ServerPlayer owner) {
        PuppetData data = PuppetData.of(formation);
        PuppetOrder next = data.order().next();
        if (next != PuppetOrder.GUARD) {
            data.withOrder(next).saveTo(formation);
            return Optional.empty();
        }
        Optional<BlockPos> place = placeToGuard(formation, owner);
        place.map(data::guarding).orElseGet(() -> data.withOrder(next.next())).saveTo(formation);
        return place.isPresent() ? Optional.empty()
                : Optional.of(Component.translatable("message.ctdmod.formation.puppet_no_guard"));
    }

    /** The floor under the owner, if they are in a zone the puppets defend. */
    private Optional<BlockPos> placeToGuard(ActiveFormation formation, ServerPlayer owner) {
        if (owner.level() != formation.level()) {
            return Optional.empty();
        }
        return PuppetZones.of(formation, guardRange).stream().filter(zone -> zone.contains(owner.position()))
                .findFirst().map(zone -> PuppetPlaces.floorUnder(owner.serverLevel(), owner.blockPosition(), zone));
    }

    // WHAT PLAYERS ARE TOLD

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        PuppetData data = PuppetData.of(formation);
        long time = formation.level().getGameTime();
        float health = healthOf(formation);
        List<Component> problems = new ArrayList<>();
        for (int i = 0; i < data.allowed(); i++) {
            PuppetState puppet = data.puppet(i);
            if (puppet.isBroken(time)) {
                tooltip.detail(insight("broken", i + 1, Mth.positiveCeilDiv((int) (puppet.returnAt() - time),
                        SharedConstants.TICKS_PER_SECOND)));
            } else {
                tooltip.detail(insight("health", i + 1, Mth.ceil(puppet.health() * health), Math.round(health)));
            }
            if (puppet.waiting()) {
                problems.add(insight("waiting", i + 1));
            } else if (puppet.cramped()) {
                problems.add(insight("cramped", i + 1));
            }
        }
        if (data.allowed() < powerOf(formation).puppets()) {
            problems.add(insight("sect", mostPerSect));
        }
        problems.forEach(tooltip::problem);
    }

    private static Component insight(String name, Object... args) {
        return Component.translatable(FormationInsight.KEY + "puppet." + name, args);
    }
}
