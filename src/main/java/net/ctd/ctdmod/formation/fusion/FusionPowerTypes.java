package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.fusion.room.GrainOfSandPower;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of powers of merged formations of the mod. */
public final class FusionPowerTypes {
    private static final DeferredRegister<MapCodec<? extends FusionPower>> DR =
            DeferredRegister.create(CTDRegistries.FUSION_POWER_TYPE_KEY, CTDMod.MODID);

    static {
        DR.register("judgement_sword", () -> JudgementSwordPower.CODEC);
        DR.register("black_star", () -> BlackStarPower.CODEC);
        DR.register("sword_storm", () -> SwordStormPower.CODEC);
        DR.register("guardian_phoenix", () -> GuardianPhoenixPower.CODEC);
        DR.register("colossus", () -> ColossusPower.CODEC);
        DR.register("thousand_faces", () -> ThousandFacesPower.CODEC);
        DR.register("blood_army", () -> BloodArmyPower.CODEC);
        DR.register("dao_lotus", () -> DaoLotusPower.CODEC);
        DR.register("four_seasons", () -> FourSeasonsPower.CODEC);
        DR.register("grain_of_sand", () -> GrainOfSandPower.CODEC);
    }

    private FusionPowerTypes() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
