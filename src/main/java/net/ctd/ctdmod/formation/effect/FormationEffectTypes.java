package net.ctd.ctdmod.formation.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.concealment.ConcealmentEffect;
import net.ctd.ctdmod.formation.extermination.ExterminationEffect;
import net.ctd.ctdmod.formation.phantom.PhantomWallEffect;
import net.ctd.ctdmod.formation.protection.GreatProtectionEffect;
import net.ctd.ctdmod.formation.puppet.PuppetArmyEffect;
import net.ctd.ctdmod.formation.source.SpiritSourceEffect;
import net.ctd.ctdmod.formation.trap.LabyrinthEffect;
import net.ctd.ctdmod.formation.trap.MistEffect;
import net.ctd.ctdmod.formation.trap.PrisonEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of formation effects of the mod. */
public final class FormationEffectTypes {
    public static final DeferredRegister<MapCodec<? extends FormationEffect>> DR =
            DeferredRegister.create(CTDRegistries.FORMATION_EFFECT_TYPE_KEY, CTDMod.MODID);

    static {
        DR.register("qi_gathering", () -> QiGatheringEffect.CODEC);
        DR.register("celestial_shield", () -> CelestialShieldEffect.CODEC);
        DR.register("storage", () -> StorageEffect.CODEC);
        DR.register("teleportation", () -> TeleportationEffect.CODEC);
        DR.register("sword_array", () -> SwordArrayEffect.CODEC);
        DR.register("gravity_field", () -> GravityFieldEffect.CODEC);
        DR.register("celestial_eye", () -> CelestialEyeEffect.CODEC);
        DR.register("eternal_spring", () -> EternalSpringEffect.CODEC);
        DR.register("serene_heart", () -> SereneHeartEffect.CODEC);
        DR.register("time_river", () -> TimeRiverEffect.CODEC);
        DR.register("nine_thunders", () -> NineThundersEffect.CODEC);
        DR.register("phoenix_nirvana", () -> PhoenixNirvanaEffect.CODEC);
        DR.register("blood_sacrifice", () -> BloodSacrificeEffect.CODEC);
        DR.register("concealment", () -> ConcealmentEffect.CODEC);
        DR.register("labyrinth", () -> LabyrinthEffect.CODEC);
        DR.register("mist", () -> MistEffect.CODEC);
        DR.register("prison", () -> PrisonEffect.CODEC);
        DR.register("extermination", () -> ExterminationEffect.CODEC);
        DR.register("great_protection", () -> GreatProtectionEffect.CODEC);
        DR.register("spirit_source", () -> SpiritSourceEffect.CODEC);
        DR.register("puppet_army", () -> PuppetArmyEffect.CODEC);
        DR.register("phantom_wall", () -> PhantomWallEffect.CODEC);
    }

    private FormationEffectTypes() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
