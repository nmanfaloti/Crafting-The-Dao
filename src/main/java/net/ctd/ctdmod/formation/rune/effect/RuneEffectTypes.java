package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of rune effects of the mod. */
public final class RuneEffectTypes {
    public static final DeferredRegister<MapCodec<? extends RuneEffect>> DR =
            DeferredRegister.create(CTDRegistries.RUNE_EFFECT_TYPE_KEY, CTDMod.MODID);

    static {
        DR.register("change_value", () -> ChangeValueEffect.CODEC);
        DR.register("heal", () -> HealEffect.CODEC);
        DR.register("grow_plants", () -> GrowPlantsEffect.CODEC);
        DR.register("burn_shooter", () -> BurnShooterEffect.CODEC);
        DR.register("return_to_shooter", () -> ReturnToShooterEffect.CODEC);
        DR.register("ignite", () -> IgniteEffect.CODEC);
        DR.register("slow", () -> SlowEffect.CODEC);
        DR.register("repel", () -> RepelEffect.CODEC);
        DR.register("drain", () -> DrainEffect.CODEC);
        DR.register("root", () -> RootEffect.CODEC);
        DR.register("hurt_enemies", () -> HurtEnemiesEffect.CODEC);
        DR.register("slow_projectiles", () -> SlowProjectilesEffect.CODEC);
        DR.register("hasten_friends", () -> HastenFriendsEffect.CODEC);
        DR.register("watch_monsters", () -> WatchMonstersEffect.CODEC);
        DR.register("highlight_visitors", () -> HighlightVisitorsEffect.CODEC);
        DR.register("show_held_item", () -> ShowHeldItemEffect.CODEC);
        DR.register("remember_visits", () -> RememberVisitsEffect.CODEC);
        DR.register("light_plants", () -> LightPlantsEffect.CODEC);
        DR.register("grow_babies", () -> GrowBabiesEffect.CODEC);
        DR.register("add_machines", () -> AddMachinesEffect.CODEC);
        DR.register("hurt_wet", () -> HurtWetEffect.CODEC);
        DR.register("jump", () -> JumpEffect.CODEC);
        DR.register("burst", () -> BurstEffect.CODEC);
        DR.register("regenerate", () -> RegenerateEffect.CODEC);
        DR.register("heal_on_kill", () -> HealOnKillEffect.CODEC);
        DR.register("grow_illusion", () -> GrowIllusionEffect.CODEC);
        DR.register("hide_friends", () -> HideFriendsEffect.CODEC);
        DR.register("add_value", () -> AddValueEffect.CODEC);
        DR.register("hurt_returned", () -> HurtReturnedEffect.CODEC);
        DR.register("burn_destroyer", () -> BurnDestroyerEffect.CODEC);
        DR.register("highlight_enemies", () -> HighlightEnemiesEffect.CODEC);
        DR.register("hurt_prisoners", () -> HurtPrisonersEffect.CODEC);
    }

    private RuneEffectTypes() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
