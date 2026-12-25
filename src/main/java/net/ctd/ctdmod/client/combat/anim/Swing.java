package net.ctd.ctdmod.client.combat.anim;

import com.google.gson.JsonObject;

import net.minecraft.util.GsonHelper;

/** One more blow, of the weapon or of the fists if any is told, within the same movement, from an instant to another in seconds. See {@link CombatAnimation#fists}. */
public record Swing(float from, float to, int[] fists) {
    static Swing read(JsonObject json) {
        return new Swing(GsonHelper.getAsFloat(json, "from"), GsonHelper.getAsFloat(json, "to"), CombatAnimation.fists(GsonHelper.getAsString(json, "fists", "")));
    }
}
