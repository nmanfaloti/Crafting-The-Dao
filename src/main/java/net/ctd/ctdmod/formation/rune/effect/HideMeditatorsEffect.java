package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.MonsterAttention;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** The monsters do not notice the players who meditate in the zone. */
@EventBusSubscriber(modid = CTDMod.MODID)
public record HideMeditatorsEffect() implements RuneEffect {
    public static final MapCodec<HideMeditatorsEffect> CODEC = MapCodec.unit(new HideMeditatorsEffect());

    @Override
    public MapCodec<HideMeditatorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hide_meditators");
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        level.players().stream().filter(player -> hides(formation, player))
                .forEach(player -> MonsterAttention.loseSightOf(player, mob -> true));
    }

    private static boolean hides(ActiveFormation formation, Player player) {
        return MeditationServerHandler.estEnMeditation(player) && formation.shape().contains(player.position());
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                && MeditationServerHandler.estEnMeditation(player)
                && FormationManager.at(player.level(), player.position()).stream().anyMatch(formation ->
                        formation.runes().effects(HideMeditatorsEffect.class).findAny().isPresent())) {
            event.setCanceled(true);
        }
    }
}
