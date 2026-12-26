package net.ctd.ctdmod.formation.teleportation;

import java.util.List;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Says where a Teleportation formation leads, and what keeps it from going there. */
public final class TeleportationInsight {
    private static final String KEY = FormationInsight.KEY + "teleportation.";

    private TeleportationInsight() {
    }

    public static void fill(ActiveFormation formation, TeleportationEffect effect, InsightTooltip tooltip) {
        List<SpatialLink> links = SpatialLinks.of(formation).all();
        if (links.isEmpty()) {
            tooltip.nextStep(Component.translatable(KEY + "link"));
            return;
        }
        if (links.size() > 1) {
            tooltip.status(effect.powerOf(formation).destinations()
                    .map(places -> Component.translatable(KEY + "destinations", links.size(), places))
                    .orElseGet(() -> Component.translatable(KEY + "destinations.no_limit", links.size())));
            tooltip.nextStep(Component.translatable(KEY + "choose"));
            return;
        }
        GlobalPos here = GlobalPos.of(formation.level().dimension(), formation.shape().core());
        GlobalPos other = links.getFirst().other();
        tooltip.status(Component.translatable(KEY + "destination", placeName(other)));
        if (here.dimension().equals(other.dimension())) {
            tooltip.status(Component.translatable(KEY + "distance",
                    Mth.ceil(Math.sqrt(here.pos().distSqr(other.pos())))));
        }
        if (effect.reaches(formation, here, other)) {
            tooltip.nextStep(Component.translatable(KEY + "open"));
        } else {
            tooltip.problem(tooFar(formation, effect, here, other));
        }
    }

    static Component tooFar(ActiveFormation formation, TeleportationEffect effect, GlobalPos from, GlobalPos to) {
        return effect.gradeFor(formation, from, to).map(ItemGrade::displayName)
                .map(grade -> SpatialLinker.message("too_far", grade))
                .orElseGet(() -> SpatialLinker.message("unreachable"));
    }

    /** A place as the players read it, e.g. "120, 64, -30 (Nether)". */
    public static Component placeName(GlobalPos place) {
        BlockPos pos = place.pos();
        ResourceLocation dimension = place.dimension().location();
        return Component.translatable(KEY + "place", pos.getX(), pos.getY(), pos.getZ(),
                Component.translatableWithFallback(dimension.toLanguageKey("dimension"), dimension.toString()));
    }
}
