package net.ctd.ctdmod.formation.rune.effect;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneCombination;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Short lights in the colours of the runes of a combination, for when its power acts. */
final class CombinationLight {
    private static final float SIZE = 1;
    /** Blocks between two lights of a line. */
    private static final double STEP = 0.4;

    private CombinationLight() {
    }

    /** @param count of lights around someone, for each colour */
    static void show(ActiveFormation formation, LivingEntity entity, int count) {
        ServerLevel level = (ServerLevel) entity.level();
        double width = entity.getBbWidth() / 2;
        colorsOf(formation).forEach(color -> level.sendParticles(color, entity.getX(), entity.getY(0.5), entity.getZ(),
                count, width, entity.getBbHeight() / 4, width, 0));
    }

    /** A line from someone to someone else. */
    static void trace(ActiveFormation formation, LivingEntity from, LivingEntity to) {
        List<DustParticleOptions> colors = colorsOf(formation);
        if (colors.isEmpty()) {
            return;
        }
        Vec3 start = from.position().add(0, from.getBbHeight() / 2, 0);
        Vec3 way = to.position().add(0, to.getBbHeight() / 2, 0).subtract(start);
        int lights = (int) (way.length() / STEP);
        for (int i = 1; i <= lights; i++) {
            Vec3 place = start.add(way.scale((double) i / lights));
            ((ServerLevel) from.level()).sendParticles(colors.get(i % colors.size()), place.x, place.y, place.z,
                    1, 0, 0, 0, 0);
        }
    }

    /** Empty if the effect does not come from a combination. */
    private static List<DustParticleOptions> colorsOf(ActiveFormation formation) {
        RegistryAccess registries = formation.level().registryAccess();
        return formation.runes().combination()
                .map(registries.registryOrThrow(CTDRegistries.RUNE_COMBINATION)::get).map(RuneCombination::runes)
                .orElse(List.of()).stream().map(registries.registryOrThrow(CTDRegistries.FORMATION_RUNE)::get)
                .map(CombinationLight::lightOf).toList();
    }

    private static DustParticleOptions lightOf(FormationRune rune) {
        return new DustParticleOptions(Vec3.fromRGB24(rune.color().getValue()).toVector3f(), SIZE);
    }
}
