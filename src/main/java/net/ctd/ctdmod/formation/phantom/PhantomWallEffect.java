package net.ctd.ctdmod.formation.phantom;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.CenterAction;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.VanishInsideEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shows blocks that are not there, chosen by the owner. They look real until a player comes close, and anything goes
 * through them. The world of the server never has them: each client puts them in its own copy of it.
 *
 * @param blocks       how many there can be at each level
 * @param distances    how close a player comes before a block vanishes, among which the owner chooses
 * @param placingRange how far from the zone the owner can go while they place blocks
 * @param noticeRange  how close to the zone a stranger comes to teach the owner
 * @param noticeTicks  time between two of these lessons
 */
public record PhantomWallEffect(Map<FormationLevel, Integer> blocks, List<Integer> distances, int placingRange,
        int noticeRange, int noticeTicks) implements FormationEffect {
    public static final MapCodec<PhantomWallEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_INT).fieldOf("blocks")
                    .forGetter(PhantomWallEffect::blocks),
            ExtraCodecs.nonEmptyList(ExtraCodecs.POSITIVE_INT.listOf()).fieldOf("distances")
                    .forGetter(PhantomWallEffect::distances),
            Codec.INT.fieldOf("placing_range").forGetter(PhantomWallEffect::placingRange),
            Codec.INT.fieldOf("notice_range").forGetter(PhantomWallEffect::noticeRange),
            ExtraCodecs.POSITIVE_INT.fieldOf("notice_ticks").forGetter(PhantomWallEffect::noticeTicks)
    ).apply(instance, PhantomWallEffect::new));

    /** The blocks of a wall that are in its zone, and what they were found from. */
    private record Shown(Map<BlockPos, BlockState> all, FormationShape shape, int most,
            Map<BlockPos, BlockState> blocks) {
    }

    /** Found again only when something changes, on both sides. */
    private static final Map<ActiveFormation, Shown> SHOWN = new MapMaker().weakKeys().makeMap();

    @Override
    public MapCodec<PhantomWallEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("phantom_wall", blocks.get(level)),
                FormationEffect.line("phantom_wall.vanish", distances.getFirst(), distances.getLast()),
                FormationEffect.line("phantom_wall.place"));
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new PhantomWall(formation, this);
    }

    // ITS BLOCKS, on both sides

    /** How many blocks it can have now. */
    public int mostOf(ActiveFormation formation) {
        return Math.round(blocks.get(formation.powerLevel())
                * formation.runes().change(RuneValues.PHANTOM_BLOCKS, 1, 1));
    }

    /** The phantom blocks of a running formation. Those out of its zone or over its limit are kept, but do not show. */
    public Map<BlockPos, BlockState> shownBy(ActiveFormation formation) {
        Map<BlockPos, BlockState> all = PhantomBlocks.of(formation).blocks();
        FormationShape shape = formation.shape();
        int most = mostOf(formation);
        Shown known = SHOWN.get(formation);
        if (known == null || known.all() != all || known.most() != most || !known.shape().equals(shape)) {
            Map<BlockPos, BlockState> shown = new LinkedHashMap<>();
            for (Map.Entry<BlockPos, BlockState> block : all.entrySet()) {
                if (shown.size() < most && shape.contains(block.getKey().getCenter())) {
                    shown.put(block.getKey(), block.getValue());
                }
            }
            known = new Shown(all, shape, most, Collections.unmodifiableMap(shown));
            SHOWN.put(formation, known);
        }
        return known.blocks();
    }

    /** How close a player comes before a block vanishes for them. 0 when they have to be in it. */
    public int distanceFor(ActiveFormation formation, Player player) {
        return FormationFriends.isStranger(formation, player)
                && formation.runes().effects(VanishInsideEffect.class).findAny().isPresent()
                        ? 0 : distanceOf(formation);
    }

    private int distanceOf(ActiveFormation formation) {
        int chosen = PhantomBlocks.of(formation).distance();
        return distances.contains(chosen) ? chosen : distances.getFirst();
    }

    // WHAT THE OWNER CAN ASK

    @Override
    public Optional<CenterAction> order(ActiveFormation formation) {
        String name = PhantomBlocks.of(formation).placer().isPresent() ? "phantom_wall.placing.on"
                : "phantom_wall.placing.off";
        return Optional.of(new CenterAction(FormationEffect.line(name),
                FormationEffect.line("phantom_wall.placing.tip", placingRange)));
    }

    @Override
    public Optional<Component> changeOrder(ActiveFormation formation, ServerPlayer owner) {
        return PhantomPlacing.toggle(formation, this, owner);
    }

    @Override
    public Optional<CenterAction> setting(ActiveFormation formation) {
        return Optional.of(new CenterAction(FormationEffect.line("phantom_wall.distance", distanceOf(formation)),
                FormationEffect.line("phantom_wall.distance.tip")));
    }

    @Override
    public void changeSetting(ActiveFormation formation) {
        int next = (distances.indexOf(distanceOf(formation)) + 1) % distances.size();
        PhantomBlocks.of(formation).withDistance(distances.get(next)).saveTo(formation);
    }

    @Override
    public Optional<CenterAction> centerAction(ActiveFormation formation) {
        PhantomBlocks data = PhantomBlocks.of(formation);
        return data.placer().isEmpty() || data.blocks().isEmpty() ? Optional.empty()
                : Optional.of(new CenterAction(
                        FormationEffect.line(data.clearing() ? "phantom_wall.clear.sure" : "phantom_wall.clear"),
                        FormationEffect.line("phantom_wall.clear.tip")));
    }

    @Override
    public void act(ActiveFormation formation, ServerPlayer owner) {
        PhantomPlacing.clear(formation);
    }

    // WHAT PLAYERS ARE TOLD

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        int all = PhantomBlocks.of(formation).blocks().size();
        int hidden = all - shownBy(formation).size();
        tooltip.detail(Component.translatable(FormationInsight.KEY + "phantom.blocks", all, mostOf(formation)));
        if (hidden > 0) {
            tooltip.problem(Component.translatable(FormationInsight.KEY + "phantom.hidden", hidden));
        }
    }
}
