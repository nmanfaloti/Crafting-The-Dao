package net.ctd.ctdmod.client.combat.hud;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.combat.LockOn;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Whether the player is fighting, and whom: every blow given or received tells it, as the game shows them to this client. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class FightWatch {
    private static final double NEAR = 32;
    /** What a guarded blow wears at least; less is only the server putting the posture right as it comes back. */
    private static final float WORN = 3;

    /** Those the player fights, and until when. */
    private static final Map<Integer, Long> FOES = new HashMap<>();
    /** The blows already told: the game remembers each of them for two seconds. */
    private static final Set<DamageSource> TOLD = Collections.newSetFromMap(new WeakHashMap<>());
    private static ClientLevel level;
    private static long until;
    private static float posture;

    private FightWatch() {
    }

    static boolean isFighting() {
        return level != null && level.getGameTime() < until;
    }

    static boolean isFoe(Entity entity) {
        return FOES.containsKey(entity.getId());
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.isPaused()) {
            return;
        }
        if (player == null || minecraft.level != level || !player.isAlive()) {
            level = minecraft.level;
            until = 0;
            FOES.clear();
            return;
        }
        long now = level.getGameTime();
        FOES.values().removeIf(end -> end <= now);
        // A blow that was guarded only wears the posture
        float left = Fighter.of(player).posture().value();
        if (left < posture - WORN || LockOn.target() != null) {
            goOn(now);
        }
        posture = left;
        if (attacker(player) instanceof LivingEntity foe && foe != player) {
            meet(foe, now);
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (entity != player && entity instanceof LivingEntity body && body.distanceTo(player) < NEAR && attacker(body) == player) {
                meet(body, now);
            }
        }
    }

    /** Who just struck this one, if someone did. */
    @Nullable
    private static Entity attacker(LivingEntity body) {
        DamageSource last = body.getLastDamageSource();
        return last != null && TOLD.add(last) ? last.getEntity() : null;
    }

    private static void meet(LivingEntity foe, long now) {
        FOES.put(foe.getId(), now + stays());
        goOn(now);
    }

    private static void goOn(long now) {
        until = now + stays();
    }

    private static int stays() {
        return ClientConfig.COMBAT_HUD_SECONDS.get() * SharedConstants.TICKS_PER_SECOND;
    }
}
