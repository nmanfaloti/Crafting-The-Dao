package net.ctd.ctdmod.client.skill;

import java.util.HashMap;
import java.util.Map;

import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.BellPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What the server tells of the bells around the players. */
public final class BellsOfQi {
    private static final Map<Integer, BellOfQi> BELLS = new HashMap<>();

    private BellsOfQi() {
    }

    public static void show(BellPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        BELLS.values().removeIf(BellOfQi::isOver);
        if (level == null || !(level.getEntity(told.caster()) instanceof LivingEntity body)) {
            return;
        }
        Vec3 at = body.position().add(0, body.getBbHeight() / 2, 0);
        if (told.state() == BellPayload.State.OPEN) {
            BellOfQi bell = new BellOfQi(body);
            BellOfQi before = BELLS.put(told.caster(), bell);
            if (before != null) {
                before.goes(true);
            }
            WorldEffects.add(bell);
            WorldEffects.sound(at, SoundEvents.BELL_BLOCK, 0.5f, 0.5f);
            return;
        }
        BellOfQi bell = BELLS.get(told.caster());
        if (told.state() == BellPayload.State.RUNG) {
            WorldEffects.add(new BellWave(body, told.reach(), told.filled()));
            WorldEffects.sound(at, SoundEvents.BELL_BLOCK, 1 + 1.5f * told.filled(), 0.6f);
            WorldEffects.sound(at, SoundEvents.BELL_RESONATE, 0.3f + told.filled(), 0.8f);
        }
        if (bell == null) {
            return;
        }
        switch (told.state()) {
            case STRUCK -> {
                bell.struck(told.way(), told.filled());
                WorldEffects.sound(at, SoundEvents.BELL_BLOCK, 0.9f, 0.75f + 0.35f * told.filled());
            }
            case CRACKED -> {
                bell.struck(new Vec3(0, 1, 0), told.filled());
                bell.breaks(told.way());
                BELLS.remove(told.caster());
                WorldEffects.sound(at, SoundEvents.BELL_BLOCK, 1, 0.4f);
                WorldEffects.sound(at, SoundEvents.GLASS_BREAK, 1, 0.6f);
            }
            default -> {
                bell.goes(told.state() == BellPayload.State.RUNG);
                BELLS.remove(told.caster());
            }
        }
    }
}
