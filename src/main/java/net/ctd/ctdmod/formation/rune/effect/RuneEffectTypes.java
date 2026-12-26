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
        DR.register("change_value_when", () -> ChangeValueWhenEffect.CODEC);
        DR.register("stun", () -> StunEffect.CODEC);
        DR.register("echo", () -> EchoEffect.CODEC);
        DR.register("strike_shooter", () -> StrikeShooterEffect.CODEC);
        DR.register("repel_visitors", () -> RepelVisitorsEffect.CODEC);
        DR.register("hide_circle", () -> HideCircleEffect.CODEC);
        DR.register("clear_minds", () -> ClearMindsEffect.CODEC);
        DR.register("repel_from_meditators", () -> RepelFromMeditatorsEffect.CODEC);
        DR.register("hide_meditators", () -> HideMeditatorsEffect.CODEC);
        DR.register("strike_enemy", () -> StrikeEnemyEffect.CODEC);
        DR.register("attract", () -> AttractEffect.CODEC);
        DR.register("sooner_per_kill", () -> SoonerPerKillEffect.CODEC);
        DR.register("hide_swords", () -> HideSwordsEffect.CODEC);
        DR.register("hide_puppets", () -> HidePuppetsEffect.CODEC);
        DR.register("strike_nearby", () -> StrikeNearbyEffect.CODEC);
        DR.register("keep_help", () -> KeepHelpEffect.CODEC);
        DR.register("strike_on_hit", () -> StrikeOnHitEffect.CODEC);
        DR.register("qi_on_kill", () -> QiOnKillEffect.CODEC);
        DR.register("hasten_owner", () -> HastenOwnerEffect.CODEC);
        DR.register("vanish", () -> VanishEffect.CODEC);
        DR.register("stun_around", () -> StunAroundEffect.CODEC);
        DR.register("repel_around", () -> RepelAroundEffect.CODEC);
        DR.register("save_pets", () -> SavePetsEffect.CODEC);
        DR.register("harvest_to_inventory", () -> HarvestToInventoryEffect.CODEC);
        DR.register("no_natural_monsters", () -> NoNaturalMonstersEffect.CODEC);
        DR.register("breed_sooner", () -> BreedSoonerEffect.CODEC);
        DR.register("hasten_calm", () -> HastenCalmEffect.CODEC);
        DR.register("hide_calm", () -> HideCalmEffect.CODEC);
        DR.register("calm_together", () -> CalmTogetherEffect.CODEC);
        DR.register("free_fuel", () -> FreeFuelEffect.CODEC);
        DR.register("strike_linked_visitors", () -> StrikeLinkedVisitorsEffect.CODEC);
        DR.register("hide_linked_circles", () -> HideLinkedCirclesEffect.CODEC);
        DR.register("outlast", () -> OutlastEffect.CODEC);
        DR.register("warn_linked_visitors", () -> WarnLinkedVisitorsEffect.CODEC);
        DR.register("short_sight", () -> ShortSightEffect.CODEC);
        DR.register("stun_returned", () -> StunReturnedEffect.CODEC);
        DR.register("blind_returned", () -> BlindReturnedEffect.CODEC);
        DR.register("block_escape", () -> BlockEscapeEffect.CODEC);
        DR.register("alert_visitors", () -> AlertVisitorsEffect.CODEC);
        DR.register("stun_destroyer", () -> StunDestroyerEffect.CODEC);
        DR.register("hurt_victims", () -> HurtVictimsEffect.CODEC);
        DR.register("hurt_at_wall", () -> HurtAtWallEffect.CODEC);
        DR.register("ground_prisoners", () -> GroundPrisonersEffect.CODEC);
        DR.register("fade_blessings", () -> FadeBlessingsEffect.CODEC);
        DR.register("reap_prisoners", () -> ReapPrisonersEffect.CODEC);
        DR.register("strike_visitors", () -> StrikeVisitorsEffect.CODEC);
        DR.register("alert_friends", () -> AlertFriendsEffect.CODEC);
        DR.register("tell_stay", () -> TellStayEffect.CODEC);
        DR.register("tell_place", () -> TellPlaceEffect.CODEC);
        DR.register("burst_when_low", () -> BurstWhenLowEffect.CODEC);
        DR.register("repair_gear", () -> RepairGearEffect.CODEC);
        DR.register("cleanse", () -> CleanseEffect.CODEC);
        DR.register("weaken_enemies", () -> WeakenEnemiesEffect.CODEC);
        DR.register("no_hunger", () -> NoHungerEffect.CODEC);
        DR.register("chain_lightning", () -> ChainLightningEffect.CODEC);
        DR.register("dodge", () -> DodgeEffect.CODEC);
        DR.register("release_spirit", () -> ReleaseSpiritEffect.CODEC);
        DR.register("save_from_death", () -> SaveFromDeathEffect.CODEC);
        DR.register("hold_nearest", () -> HoldNearestEffect.CODEC);
        DR.register("feed_furnaces", () -> FeedFurnacesEffect.CODEC);
        DR.register("gather_items", () -> GatherItemsEffect.CODEC);
        DR.register("strike_thieves", () -> StrikeThievesEffect.CODEC);
        DR.register("log_takings", () -> LogTakingsEffect.CODEC);
        DR.register("burn_at_arrival", () -> BurnAtArrivalEffect.CODEC);
        DR.register("stun_at_arrival", () -> StunAtArrivalEffect.CODEC);
        DR.register("hasten_arrival", () -> HastenArrivalEffect.CODEC);
        DR.register("harden_arrival", () -> HardenArrivalEffect.CODEC);
        DR.register("refresh_arrival", () -> RefreshArrivalEffect.CODEC);
        DR.register("let_animals", () -> LetAnimalsEffect.CODEC);
        DR.register("vanish_inside", () -> VanishInsideEffect.CODEC);
        DR.register("stop_projectiles", () -> StopProjectilesEffect.CODEC);
    }

    private RuneEffectTypes() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
