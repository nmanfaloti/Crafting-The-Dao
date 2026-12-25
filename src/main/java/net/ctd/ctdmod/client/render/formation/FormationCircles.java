package net.ctd.ctdmod.client.render.formation;

import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationLook;
import net.minecraft.resources.ResourceLocation;

/** The great circles, by the name formations give them in their {@link FormationLook}. */
final class FormationCircles {
    private static final FormationCircle DEFAULT = new QiGatheringCircle();
    private static final Map<ResourceLocation, FormationCircle> CIRCLES = Map.ofEntries(
            Map.entry(FormationLook.DEFAULT.circle(), DEFAULT),
            circle("celestial_shield", new CelestialShieldCircle()),
            circle("storage", new StorageCircle()),
            circle("teleportation", new TeleportationCircle()),
            circle("ten_thousand_swords", new SwordCircle()),
            circle("gravity_domain", new GravityCircle()),
            circle("celestial_eye", new EyeCircle()),
            circle("eternal_spring", new SpringCircle()),
            circle("serene_heart", new LotusCircle()),
            circle("time_river", new RiverCircle()),
            circle("nine_thunders", new ThunderCircle()),
            circle("phoenix_nirvana", new PhoenixCircle()),
            circle("blood_sacrifice", new BloodCircle()),
            circle("labyrinth", new LabyrinthCircle()),
            circle("illusion_mist", new MistCircle()),
            circle("five_elements_prison", new PrisonCircle()),
            circle("concealment", new VeilCircle()),
            circle("immortal_extermination", new ExterminationCircle()),
            circle("great_protection", new ProtectionCircle()),
            circle("spirit_source", new SourceCircle()),
            circle("puppet_army", new PuppetCircle()),
            circle("phantom_wall", new PhantomWallCircle()));

    private FormationCircles() {}

    private static Map.Entry<ResourceLocation, FormationCircle> circle(String name, FormationCircle circle) {
        return Map.entry(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name), circle);
    }

    static FormationCircle of(FormationLook look) {
        return CIRCLES.getOrDefault(look.circle(), DEFAULT);
    }
}
