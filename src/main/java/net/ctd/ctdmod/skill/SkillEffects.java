package net.ctd.ctdmod.skill;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.effect.DiamondBody;
import net.ctd.ctdmod.skill.effect.GuidedSword;
import net.ctd.ctdmod.skill.effect.HealingPalm;
import net.ctd.ctdmod.skill.effect.InnerBlast;
import net.ctd.ctdmod.skill.effect.InsideOutside;
import net.ctd.ctdmod.skill.effect.LightningStep;
import net.ctd.ctdmod.skill.effect.ShadowClone;
import net.ctd.ctdmod.skill.effect.SoulBanner;
import net.ctd.ctdmod.skill.effect.SoulDeparture;
import net.ctd.ctdmod.skill.effect.StillnessSeal;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of {@link SkillEffect}. */
public final class SkillEffects {
    private static final DeferredRegister<MapCodec<? extends SkillEffect>> DR =
            DeferredRegister.create(CTDRegistries.SKILL_EFFECT_TYPE_KEY, CTDMod.MODID);

    static {
        DR.register("inner_blast", () -> InnerBlast.CODEC);
        DR.register("guided_sword", () -> GuidedSword.CODEC);
        DR.register("inside_outside", () -> InsideOutside.CODEC);
        DR.register("lightning_step", () -> LightningStep.CODEC);
        DR.register("qi_art", () -> QiArt.CODEC);
        DR.register("soul_banner", () -> SoulBanner.CODEC);
        DR.register("diamond_body", () -> DiamondBody.CODEC);
        DR.register("healing_palm", () -> HealingPalm.CODEC);
        DR.register("shadow_clone", () -> ShadowClone.CODEC);
        DR.register("stillness_seal", () -> StillnessSeal.CODEC);
        DR.register("soul_departure", () -> SoulDeparture.CODEC);
    }

    private SkillEffects() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
