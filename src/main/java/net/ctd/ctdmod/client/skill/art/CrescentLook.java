package net.ctd.ctdmod.client.skill.art;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.network.CrescentPayload;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * What tells the crescents of a sect from those of another.
 *
 * @param dark whether ink fills it: light alone cannot be black
 */
record CrescentLook(int edge, int body, boolean dark, Light motes, SoundEvent sound) {
    static CrescentLook of(CrescentPayload told) {
        int deep = told.color().deep();
        int bright = told.color().bright();
        boolean odd = told.index() % 2 == 1;
        return switch (told.look()) {
            // the night first, then the day
            case "yin_yang" -> new CrescentLook(bright, deep, !odd, Light.SHARD, SoundEvents.BREEZE_IDLE_AIR);
            case "claw" -> new CrescentLook(bright, deep, true, Light.SHARD, SoundEvents.RAVAGER_ATTACK);
            // soot, then the fire that was under it
            case "soot" -> new CrescentLook(odd ? bright : deep, deep, !odd, Light.SHARD, SoundEvents.BLAZE_SHOOT);
            default -> new CrescentLook(bright, deep, false, Light.PETAL, SoundEvents.CHERRY_LEAVES_BREAK);
        };
    }
}
