package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodConstants;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The friendly players of the zone do not get hungry. */
@EventBusSubscriber(modid = CTDMod.MODID)
public record NoHungerEffect() implements RuneEffect {
    /** Ticks between two times it is shown to the same player. */
    private static final int SHOW_INTERVAL = 100;
    public static final MapCodec<NoHungerEffect> CODEC = MapCodec.unit(new NoHungerEffect());

    @Override
    public MapCodec<NoHungerEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("no_hunger");
    }

    /** At once if the game is about to take food, or else once in a while: looking for a formation has a cost. */
    private static boolean needsHelp(ServerPlayer player) {
        float exhaustion = player.getFoodData().getExhaustionLevel();
        return exhaustion > FoodConstants.EXHAUSTION_DROP
                || exhaustion > 0 && player.tickCount % SharedConstants.TICKS_PER_SECOND == 0;
    }

    /** Before the game looks at how tired the player got in the last tick. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !needsHelp(player)) {
            return;
        }
        FormationManager.strongestAt(player.level(), player.position(), formation -> formation.runes()
                .effects(NoHungerEffect.class).findAny().isPresent()
                && FormationFriends.isFriend(formation, player) ? 1 : 0).ifPresent(formation -> {
                    player.getFoodData().setExhaustion(0);
                    if (Cooldowns.start(player, "no_hunger", SHOW_INTERVAL)) {
                        CombinationLight.show(formation, player, 3);
                    }
                });
    }
}
