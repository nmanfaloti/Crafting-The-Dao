package net.ctd.ctdmod.blockentity.formation;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The places of a formation where something is about to hit. Ticked on the client. */
public final class WarningAnimation {
    /** How long a circle stays after the hit. */
    private static final int FADING_TICKS = 5;

    /** A circle on the ground. */
    public static final class Warning {
        private final Vec3 place;
        private final int ticks;
        private int age;

        private Warning(Vec3 place, int ticks) {
            this.place = place;
            this.ticks = ticks;
        }

        /** Position in the world. */
        public Vec3 place() {
            return place;
        }

        /** Share of the time before the hit that is over, from 0 to 1. */
        public float progress(float partialTick) {
            return Mth.clamp((age + partialTick) / ticks, 0, 1);
        }

        /** How visible it still is after the hit, from 1 to 0. */
        public float strength(float partialTick) {
            return Mth.clamp(1 - (age + partialTick - ticks) / FADING_TICKS, 0, 1);
        }
    }

    private final List<Warning> warnings = new ArrayList<>();

    void tick() {
        warnings.forEach(warning -> warning.age++);
        warnings.removeIf(warning -> warning.age >= warning.ticks + FADING_TICKS);
    }

    public void add(Vec3 place, int ticks) {
        warnings.add(new Warning(place, ticks));
    }

    public List<Warning> all() {
        return warnings;
    }
}
