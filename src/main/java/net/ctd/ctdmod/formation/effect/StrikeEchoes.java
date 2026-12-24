package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.rune.effect.EchoEffect;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The hits of formations that come again a little later, see {@link EchoEffect}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class StrikeEchoes {
    private record Echo(ActiveFormation formation, LivingEntity target, float damage, long time) {
    }

    private static final Map<ResourceKey<Level>, List<Echo>> COMING = new HashMap<>();

    private StrikeEchoes() {
    }

    public static void add(ActiveFormation formation, LivingEntity target, float damage, int ticks) {
        COMING.computeIfAbsent(target.level().dimension(), dimension -> new ArrayList<>())
                .add(new Echo(formation, target, damage, target.level().getGameTime() + ticks));
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        List<Echo> echoes = COMING.get(event.getLevel().dimension());
        if (event.getLevel().isClientSide() || echoes == null || echoes.isEmpty()) {
            return;
        }
        long time = event.getLevel().getGameTime();
        List<Echo> due = echoes.stream().filter(echo -> time >= echo.time()).toList();
        echoes.removeAll(due);
        due.forEach(echo -> strike(event.getLevel(), echo));
    }

    /** The runes do not act again, and the formation must still be there. */
    private static void strike(Level level, Echo echo) {
        LivingEntity target = echo.target();
        if (echo.formation().isActive() && target.level() == level
                && FormationFriends.isEnemy(echo.formation(), target)) {
            target.hurt(target.damageSources().source(FormationStrike.ECHO), echo.damage());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        COMING.clear();
    }
}
