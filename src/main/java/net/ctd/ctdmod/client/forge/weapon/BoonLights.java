package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.boon.Blossoms;
import net.ctd.ctdmod.combat.boon.Circle;
import net.ctd.ctdmod.combat.boon.Cling;
import net.ctd.ctdmod.combat.boon.Hoard;
import net.ctd.ctdmod.combat.boon.Mountain;
import net.ctd.ctdmod.combat.boon.Reply;
import net.ctd.ctdmod.combat.boon.Shadows;
import net.ctd.ctdmod.combat.boon.Smoked;
import net.ctd.ctdmod.combat.boon.Swallows;
import net.ctd.ctdmod.combat.boon.Lurking;
import net.ctd.ctdmod.combat.boon.Tolling;
import net.ctd.ctdmod.combat.boon.Vanished;
import net.ctd.ctdmod.combat.boon.Rushing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Finds how each kind of boon looks. A new one only has to be added to {@link #LOOKS}. */
public final class BoonLights {
    private static final Map<String, Function<LivingEntity, BoonLight>> LOOKS = Map.ofEntries(
            Map.entry(Swallows.KEY, SwallowFlock::new),
            Map.entry(Mountain.KEY, MountainAura::new),
            Map.entry(Shadows.KEY, ShadowGloom::new),
            Map.entry(Blossoms.KEY, BlossomVeil::new),
            Map.entry(Vanished.KEY, BlossomVeil::new),
            Map.entry(Lurking.KEY, LeafVeil::new),
            Map.entry(Reply.KEY, ReplySeal::new),
            Map.entry(Tolling.KEY, BellAura::new),
            Map.entry(Cling.KEY, ClingLight::new),
            Map.entry(Circle.KEY, CircleLight::new),
            Map.entry(Hoard.KEY, HoardLight::new),
            Map.entry(Rushing.KEY, RushVeil::new),
            Map.entry(Smoked.KEY, SmokeVeil::new));
    private static final List<BoonLight> LIT = new ArrayList<>();

    private BoonLights() {
    }

    /** Whether someone is not to be seen for now. */
    static boolean hides(Entity entity) {
        return !LIT.isEmpty() && LIT.stream().anyMatch(light -> light.body == entity && light.hides());
    }

    public static void show(@Nullable Entity entity, String boon, int ticks, int charge) {
        if (!(entity instanceof LivingEntity body) || !LOOKS.containsKey(boon)) {
            return;
        }
        LIT.removeIf(light -> light.isOver() || light.body.level() != body.level());
        BoonLight light = LIT.stream().filter(one -> one.isOn(body)).findFirst().orElse(null);
        if (light == null && ticks > 0) {
            light = LOOKS.get(boon).apply(body);
            LIT.add(light);
            WorldEffects.add(light);
        }
        if (light != null) {
            light.tell(ticks, charge);
        }
    }
}
