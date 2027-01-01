package net.ctd.ctdmod.network;

import net.ctd.ctdmod.herb.guardian.GuardianPowerPayload;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.SealedInputs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Enregistrement des paquets réseau personnalisés du mod.
 */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CTDNetworking {

    private CTDNetworking() {
        // Classe utilitaire : pas d'instanciation.
    }

    /**
     * Enregistre les handlers de {@link net.minecraft.network.protocol.common.custom.CustomPacketPayload}.
     *
     * @param event évènement d'enregistrement fourni par NeoForge
     */
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(CTDMod.MODID);

        registrar.playToClient(HerbEffectPayload.TYPE, HerbEffectPayload.STREAM_CODEC, HerbEffectPayload::handle);
        registrar.playToClient(net.ctd.ctdmod.cuisine.HeavenlyDishPayload.TYPE, net.ctd.ctdmod.cuisine.HeavenlyDishPayload.STREAM_CODEC, net.ctd.ctdmod.cuisine.HeavenlyDishPayload::handle);
        registrar.playToClient(net.ctd.ctdmod.season.CalendarPayload.TYPE, net.ctd.ctdmod.season.CalendarPayload.STREAM_CODEC, net.ctd.ctdmod.season.CalendarPayload::handle);
        registrar.playToClient(net.ctd.ctdmod.season.FallingStarPayload.TYPE, net.ctd.ctdmod.season.FallingStarPayload.STREAM_CODEC, net.ctd.ctdmod.season.FallingStarPayload::handle);
        registrar.playToClient(net.ctd.ctdmod.season.beast.BeastVisitPayload.TYPE, net.ctd.ctdmod.season.beast.BeastVisitPayload.STREAM_CODEC, net.ctd.ctdmod.season.beast.BeastVisitPayload::handle);
        registrar.playToClient(net.ctd.ctdmod.season.beast.BeastArtPayload.TYPE, net.ctd.ctdmod.season.beast.BeastArtPayload.STREAM_CODEC, net.ctd.ctdmod.season.beast.BeastArtPayload::handle);
        registrar.playToClient(net.ctd.ctdmod.season.seal.SealPayload.TYPE, net.ctd.ctdmod.season.seal.SealPayload.STREAM_CODEC, net.ctd.ctdmod.season.seal.SealPayload::handle);
        registrar.playToClient(GuardianPowerPayload.TYPE, GuardianPowerPayload.STREAM_CODEC, GuardianPowerPayload::handle);

        registrar.playToClient(
            SyncCultivationPayload.TYPE,
            SyncCultivationPayload.STREAM_CODEC,
            SyncCultivationPayload.Handler::handle
        );

        registrar.playToClient(
            SyncReservePayload.TYPE,
            SyncReservePayload.STREAM_CODEC,
            SyncReservePayload.Handler::handle
        );

        registrar.playToClient(
            TribulationPayload.TYPE,
            TribulationPayload.STREAM_CODEC,
            TribulationPayload.Handler::handle
        );

        registrar.playToClient(
            FinTribulationPayload.TYPE,
            FinTribulationPayload.STREAM_CODEC,
            FinTribulationPayload.Handler::handle
        );

        registrar.playToClient(
            PerceePayload.TYPE,
            PerceePayload.STREAM_CODEC,
            PerceePayload.Handler::handle
        );

        registrar.playToClient(
            SyncToxicityPayload.TYPE,
            SyncToxicityPayload.STREAM_CODEC,
            SyncToxicityPayload.Handler::handle
        );
        registrar.playToClient(
            RefiningPulsePayload.TYPE,
            RefiningPulsePayload.STREAM_CODEC,
            RefiningPulsePayload.Handler::handle
        );
        registrar.playToClient(
            PillBirthPayload.TYPE,
            PillBirthPayload.STREAM_CODEC,
            PillBirthPayload.Handler::handle
        );
        registrar.playToClient(
            RefiningFailurePayload.TYPE,
            RefiningFailurePayload.STREAM_CODEC,
            RefiningFailurePayload.Handler::handle
        );
        registrar.playToClient(
            SyncAlchemistPayload.TYPE,
            SyncAlchemistPayload.STREAM_CODEC,
            SyncAlchemistPayload.Handler::handle
        );
        registrar.playToClient(
            SyncFlamesPayload.TYPE,
            SyncFlamesPayload.STREAM_CODEC,
            SyncFlamesPayload.Handler::handle
        );
        registrar.playToClient(
            FlameChargePayload.TYPE,
            FlameChargePayload.STREAM_CODEC,
            FlameChargePayload.Handler::handle
        );
        registrar.playToClient(
            FlameBurstPayload.TYPE,
            FlameBurstPayload.STREAM_CODEC,
            FlameBurstPayload.Handler::handle
        );
        registrar.playToClient(
            FlameGeyserPayload.TYPE,
            FlameGeyserPayload.STREAM_CODEC,
            FlameGeyserPayload.Handler::handle
        );
        registrar.playToClient(
            FlameFallPayload.TYPE,
            FlameFallPayload.STREAM_CODEC,
            FlameFallPayload.Handler::handle
        );
        registrar.playToServer(
            FlameAttackPayload.TYPE,
            FlameAttackPayload.STREAM_CODEC,
            SealedInputs::flame
        );
        registrar.playToServer(CombatInputPayload.TYPE, CombatInputPayload.STREAM_CODEC, SealedInputs::combat);
        registrar.playToServer(DummySettingsPayload.TYPE, DummySettingsPayload.STREAM_CODEC, DummySettingsPayload.Handler::handle);
        registrar.playToClient(CombatCuePayload.TYPE, CombatCuePayload.STREAM_CODEC, CombatCuePayload.Handler::handle);
        registrar.playToClient(SlashMarkPayload.TYPE, SlashMarkPayload.STREAM_CODEC, SlashMarkPayload.Handler::handle);
        registrar.playToClient(SwordOnBackPayload.TYPE, SwordOnBackPayload.STREAM_CODEC, SwordOnBackPayload.Handler::handle);
        registrar.playToClient(SyncSkillsPayload.TYPE, SyncSkillsPayload.STREAM_CODEC, SyncSkillsPayload.Handler::handle);
        registrar.playToServer(CastSkillPayload.TYPE, CastSkillPayload.STREAM_CODEC, CastSkillPayload.Handler::handle);
        registrar.playToServer(PouvoirPayload.TYPE, PouvoirPayload.STREAM_CODEC, PouvoirPayload.Handler::handle);
        registrar.playToClient(PasEspacePayload.TYPE, PasEspacePayload.STREAM_CODEC, PasEspacePayload.Handler::handle);
        registrar.playBidirectional(LetGoSkillPayload.TYPE, LetGoSkillPayload.STREAM_CODEC, LetGoSkillPayload.Handler::handle);
        registrar.playToClient(LockedSlotPayload.TYPE, LockedSlotPayload.STREAM_CODEC, LockedSlotPayload.Handler::handle);
        registrar.playToClient(PalmPayload.TYPE, PalmPayload.STREAM_CODEC, PalmPayload.Handler::handle);
        registrar.playToClient(SealPayload.TYPE, SealPayload.STREAM_CODEC, SealPayload.Handler::handle);
        registrar.playToClient(StarDrainPayload.TYPE, StarDrainPayload.STREAM_CODEC, StarDrainPayload.Handler::handle);
        registrar.playToClient(StarSwapPayload.TYPE, StarSwapPayload.STREAM_CODEC, StarSwapPayload.Handler::handle);
        registrar.playToClient(SleevePayload.TYPE, SleevePayload.STREAM_CODEC, SleevePayload.Handler::handle);
        registrar.playToClient(BriefFormationPayload.TYPE, BriefFormationPayload.STREAM_CODEC, BriefFormationPayload.Handler::handle);
        registrar.playToClient(BriefEventPayload.TYPE, BriefEventPayload.STREAM_CODEC, BriefEventPayload.Handler::handle);
        registrar.playToServer(ChooseForSkillPayload.TYPE, ChooseForSkillPayload.STREAM_CODEC, ChooseForSkillPayload.Handler::handle);
        registrar.playToServer(CopyManuscriptPayload.TYPE, CopyManuscriptPayload.STREAM_CODEC, CopyManuscriptPayload.Handler::handle);
        registrar.playToServer(EquipSkillPayload.TYPE, EquipSkillPayload.STREAM_CODEC, EquipSkillPayload.Handler::handle);
        registrar.playToServer(UseSkillSetPayload.TYPE, UseSkillSetPayload.STREAM_CODEC, UseSkillSetPayload.Handler::handle);
        registrar.playToClient(InnerCorePayload.TYPE, InnerCorePayload.STREAM_CODEC, InnerCorePayload.Handler::handle);
        registrar.playToClient(LightningLeapPayload.TYPE, LightningLeapPayload.STREAM_CODEC, LightningLeapPayload.Handler::handle);
        registrar.playToClient(SkillLightPayload.TYPE, SkillLightPayload.STREAM_CODEC, SkillLightPayload.Handler::handle);
        registrar.playToClient(SoulDeparturePayload.TYPE, SoulDeparturePayload.STREAM_CODEC, SoulDeparturePayload.Handler::handle);
        registrar.playToClient(LightningImagePayload.TYPE, LightningImagePayload.STREAM_CODEC, LightningImagePayload.Handler::handle);
        registrar.playToClient(BellPayload.TYPE, BellPayload.STREAM_CODEC, BellPayload.Handler::handle);
        registrar.playToClient(MoultFilmPayload.TYPE, MoultFilmPayload.STREAM_CODEC, MoultFilmPayload.Handler::handle);
        registrar.playToClient(MoultBlowPayload.TYPE, MoultBlowPayload.STREAM_CODEC, MoultBlowPayload.Handler::handle);
        registrar.playToClient(MoultPayload.TYPE, MoultPayload.STREAM_CODEC, MoultPayload.Handler::handle);
        registrar.playToClient(SyncCombatStylesPayload.TYPE, SyncCombatStylesPayload.STREAM_CODEC, SyncCombatStylesPayload.Handler::handle);
        registrar.playToClient(MasteryNewsPayload.TYPE, MasteryNewsPayload.STREAM_CODEC, MasteryNewsPayload.Handler::handle);
        registrar.playToClient(DeflectFlashPayload.TYPE, DeflectFlashPayload.STREAM_CODEC, DeflectFlashPayload.Handler::handle);
        registrar.playToClient(TossedPayload.TYPE, TossedPayload.STREAM_CODEC, TossedPayload.Handler::handle);
        registrar.playToClient(OpeningPayload.TYPE, OpeningPayload.STREAM_CODEC, OpeningPayload.Handler::handle);
        registrar.playToClient(ClashPayload.TYPE, ClashPayload.STREAM_CODEC, ClashPayload.Handler::handle);
        registrar.playToClient(ImpactPayload.TYPE, ImpactPayload.STREAM_CODEC, ImpactPayload.Handler::handle);
        registrar.playToClient(PerfectDodgePayload.TYPE, PerfectDodgePayload.STREAM_CODEC, PerfectDodgePayload.Handler::handle);
        registrar.playToClient(BoonPayload.TYPE, BoonPayload.STREAM_CODEC, BoonPayload.Handler::handle);
        registrar.playToClient(SwallowPayload.TYPE, SwallowPayload.STREAM_CODEC, SwallowPayload.Handler::handle);
        registrar.playToClient(ThrownWeaponPayload.TYPE, ThrownWeaponPayload.STREAM_CODEC, ThrownWeaponPayload.Handler::handle);
        registrar.playToClient(ClawsPayload.TYPE, ClawsPayload.STREAM_CODEC, ClawsPayload.Handler::handle);
        registrar.playToClient(ShadowPayload.TYPE, ShadowPayload.STREAM_CODEC, ShadowPayload.Handler::handle);
        registrar.playToClient(ShadowsFallPayload.TYPE, ShadowsFallPayload.STREAM_CODEC, ShadowsFallPayload.Handler::handle);
        registrar.playToClient(ArrowPayload.TYPE, ArrowPayload.STREAM_CODEC, ArrowPayload.Handler::handle);
        registrar.playToClient(ArrowEndPayload.TYPE, ArrowEndPayload.STREAM_CODEC, ArrowEndPayload.Handler::handle);
        registrar.playToClient(ArtGatherPayload.TYPE, ArtGatherPayload.STREAM_CODEC, ArtGatherPayload.Handler::handle);
        registrar.playToClient(BlackFirePayload.TYPE, BlackFirePayload.STREAM_CODEC, BlackFirePayload.Handler::handle);
        registrar.playToClient(ArtPayload.TYPE, ArtPayload.STREAM_CODEC, ArtPayload.Handler::handle);
        registrar.playToClient(ArtAimPayload.TYPE, ArtAimPayload.STREAM_CODEC, ArtAimPayload.Handler::handle);
        registrar.playToClient(PetalVeilPayload.TYPE, PetalVeilPayload.STREAM_CODEC, PetalVeilPayload.Handler::handle);
        registrar.playToClient(BlossomPayload.TYPE, BlossomPayload.STREAM_CODEC, BlossomPayload.Handler::handle);
        registrar.playToClient(ArtHitPayload.TYPE, ArtHitPayload.STREAM_CODEC, ArtHitPayload.Handler::handle);
        registrar.playToClient(CrescentPayload.TYPE, CrescentPayload.STREAM_CODEC, CrescentPayload.Handler::handle);
        registrar.playToClient(CrescentNewsPayload.TYPE, CrescentNewsPayload.STREAM_CODEC, CrescentNewsPayload.Handler::handle);
        registrar.playToClient(SkyfallPayload.TYPE, SkyfallPayload.STREAM_CODEC, SkyfallPayload.Handler::handle);
        registrar.playToServer(ChooseStylePayload.TYPE, ChooseStylePayload.STREAM_CODEC, ChooseStylePayload.Handler::handle);
        registrar.playToClient(WeaponTemperPayload.TYPE, WeaponTemperPayload.STREAM_CODEC, WeaponTemperPayload.Handler::handle);
        registrar.playToClient(PosturePayload.TYPE, PosturePayload.STREAM_CODEC, PosturePayload.Handler::handle);
        registrar.playToServer(
            ChooseFlamePayload.TYPE,
            ChooseFlamePayload.STREAM_CODEC,
            ChooseFlamePayload.Handler::handle
        );
        registrar.playToClient(
            PushPayload.TYPE,
            PushPayload.STREAM_CODEC,
            PushPayload.Handler::handle
        );
        registrar.playToServer(
            InnerWorldPayload.TYPE,
            InnerWorldPayload.STREAM_CODEC,
            InnerWorldPayload.Handler::handle
        );
        registrar.playToServer(
            CycleVialPayload.TYPE,
            CycleVialPayload.STREAM_CODEC,
            CycleVialPayload.Handler::handle
        );
        registrar.playToClient(
            EtatMeditationPayload.TYPE,
            EtatMeditationPayload.STREAM_CODEC,
            EtatMeditationPayload.Handler::handle
        );

        registrar.playToServer(
            MeditatePayload.TYPE,
            MeditatePayload.STREAM_CODEC,
            MeditatePayload.Handler::handle
        );
        registrar.playToClient(VolleyPayload.TYPE, VolleyPayload.STREAM_CODEC, VolleyPayload.Handler::handle);
        registrar.playToClient(ArtLostPayload.TYPE, ArtLostPayload.STREAM_CODEC, ArtLostPayload.Handler::handle);
        registrar.playToClient(SnarePayload.TYPE, SnarePayload.STREAM_CODEC, SnarePayload.Handler::handle);
        registrar.playToClient(ThunderPayload.TYPE, ThunderPayload.STREAM_CODEC, ThunderPayload.Handler::handle);
        registrar.playToClient(SealedCutPayload.TYPE, SealedCutPayload.STREAM_CODEC, SealedCutPayload.Handler::handle);
        registrar.playToClient(TalismanPayload.TYPE, TalismanPayload.STREAM_CODEC, TalismanPayload.Handler::handle);
    }

    /** Envoie un effet aux joueurs proches qui peuvent le recevoir (un client sans le mod n'a pas le canal). */
    public static void sendNear(ServerLevel level, Vec3 center, double radius, CustomPacketPayload payload) {
        for (ServerPlayer player : level.players()) {
            if (player.position().closerThan(center, radius) && player.connection != null
                    && player.connection.hasChannel(payload.type())) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }
}
