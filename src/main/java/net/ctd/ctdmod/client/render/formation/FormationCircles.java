package net.ctd.ctdmod.client.render.formation;

import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationLook;
import net.minecraft.resources.ResourceLocation;

/** The great circles, by the name formations give them in their {@link FormationLook}. */
final class FormationCircles {
    private static final FormationCircle DEFAULT = new QiGatheringCircle();
    private static final Map<ResourceLocation, FormationCircle> CIRCLES = Map.of(
            FormationLook.DEFAULT.circle(), DEFAULT,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "celestial_shield"), new CelestialShieldCircle(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "storage"), new StorageCircle(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "teleportation"), new TeleportationCircle());

    private FormationCircles() {}

    static FormationCircle of(FormationLook look) {
        return CIRCLES.getOrDefault(look.circle(), DEFAULT);
    }
}
