package net.ctd.ctdmod.formation.protection;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.formation.VoidStoneItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Links other formations of its owner: they share its energy, its runes and the presence of the owner.
 *
 * @param links how many formations it can link at each level
 * @param range how far they can be, in blocks
 */
public record GreatProtectionEffect(Map<FormationLevel, Integer> links, int range) implements ProtectorEffect {
    /** How many links its tooltip names, so that it stays on the screen. */
    private static final int MAX_NAMED_LINKS = 8;

    public static final MapCodec<GreatProtectionEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.NON_NEGATIVE_INT).fieldOf("links")
                    .forGetter(GreatProtectionEffect::links),
            ExtraCodecs.POSITIVE_INT.fieldOf("range").forGetter(GreatProtectionEffect::range)
    ).apply(instance, GreatProtectionEffect::new));

    @Override
    public MapCodec<GreatProtectionEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        return List.of(FormationEffect.line("great_protection", links.get(level)),
                FormationEffect.line("great_protection.range", range));
    }

    int maxLinksOf(ActiveFormation formation) {
        return (int) formation.runes().change(RuneValues.LINKS, links.get(formation.powerLevel()), 1);
    }

    int rangeOf(ActiveFormation formation) {
        return Math.round(range * formation.runes().change(RuneValues.LINK_RANGE, 1, 1));
    }

    boolean reaches(ActiveFormation formation, BlockPos from, BlockPos to) {
        int blocks = rangeOf(formation);
        return from.distSqr(to) <= (double) blocks * blocks;
    }

    @Override
    public List<BlockPos> linkedTo(ActiveFormation formation) {
        return ProtectionLinks.of(formation);
    }

    /** Losing a rune may leave some links without effect, until it is back. */
    @Override
    public List<BlockPos> protectedBy(ActiveFormation formation) {
        BlockPos core = formation.shape().core();
        return ProtectionLinks.of(formation).stream().filter(link -> reaches(formation, core, link))
                .limit(maxLinksOf(formation)).toList();
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return level -> ProtectionLinks.checkLost(formation, level);
    }

    /** With a Void Stone engraved on another formation: links it, or takes the link away. */
    @Override
    public boolean useCenter(ActiveFormation formation, Player player) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof VoidStoneItem)) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            FormationCenter.runnerAt(player.level(), formation.core()).ifPresent(
                    runner -> ProtectionLinker.use(runner, this, serverPlayer, held));
        }
        return true;
    }

    @Override
    public boolean isReady(ActiveFormation formation) {
        return !ProtectionLinks.of(formation).isEmpty();
    }

    @Override
    public void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
        List<BlockPos> links = ProtectionLinks.of(formation);
        tooltip.detail(Component.translatable(FormationInsight.KEY + "links", links.size(), maxLinksOf(formation),
                rangeOf(formation)));
        List<BlockPos> active = protectedBy(formation);
        List<BlockPos> named = links.stream().sorted(Comparator.comparing(active::contains)) // Problems first
                .limit(MAX_NAMED_LINKS).toList();
        for (BlockPos link : named) {
            Optional<FormationRunner> linked = FormationCenter.runnerAt(formation.level(), link)
                    .filter(runner -> runner.effect() != null);
            Component place = Component.translatable(FormationInsight.KEY + "link_place", link.getX(), link.getY(),
                    link.getZ());
            tooltip.detail(Component.translatable(FormationInsight.KEY
                            + (active.contains(link) ? "link" : "link_too_far"),
                    linked.map(FormationRunner::displayName).orElse(place)));
        }
        if (links.size() > named.size()) {
            tooltip.detail(Component.translatable(FormationInsight.KEY + "links_more", links.size() - named.size()));
        }
        if (links.isEmpty()) {
            tooltip.nextStep(Component.translatable(FormationInsight.KEY + "link_first"));
        }
    }
}
