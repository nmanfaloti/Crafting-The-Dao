package net.ctd.ctdmod.client.combat;

import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.Impact;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The weight of a great blow: both bodies stop for an instant, the view shakes a little, and it sounds deep. */
public final class ImpactFelt implements WorldEffect {
    /** @param stop ticks both bodies stop for @param shake how much the view shakes, 0 to 1 @param length ticks it does for */
    private record Weight(int stop, float shake, int length, SoundEvent sound, float volume, float pitch) {
        static Weight of(Impact impact) {
            return switch (impact) {
                case GREAT_BLOW -> new Weight(2, 0.35f, 5, SoundEvents.MACE_SMASH_AIR, 0.7f, 0.75f);
                case BREAK -> new Weight(3, 0.55f, 7, SoundEvents.MACE_SMASH_GROUND, 0.8f, 0.7f);
                case EXECUTION -> new Weight(3, 0.7f, 9, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.7f, 0.6f);
            };
        }
    }

    private static final double REACH = 10;

    private final Vec3 at;
    private final Weight weight;
    private int age;

    private ImpactFelt(Vec3 at, Weight weight) {
        this.at = at;
        this.weight = weight;
    }

    public static void feel(@Nullable Entity striker, @Nullable Entity target, Impact impact) {
        if (target == null || !ClientConfig.IMPACTS.get()) {
            return;
        }
        Weight weight = Weight.of(impact);
        CombatAnimator.stop(striker, weight.stop);
        CombatAnimator.stop(target, weight.stop);
        Vec3 at = target.position().add(0, target.getBbHeight() / 2, 0);
        WorldEffects.sound(at, weight.sound, weight.volume, weight.pitch);
        WorldEffects.add(new ImpactFelt(at, weight));
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= weight.length;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        // only felt: the mark of the weapon is what is seen
    }

    @Override
    public float shake(float partialTick) {
        float left = Math.max(0, 1 - (age + partialTick) / weight.length);
        return weight.shake * left * left;
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return REACH;
    }
}
