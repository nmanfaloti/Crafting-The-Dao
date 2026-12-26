package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.ctd.ctdmod.formation.rune.effect.HideLinkedCirclesEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * What a formation gets from the one protecting it, if any: energy when it has none left, the presence of the owner and
 * the runes. Works on both sides.
 */
public final class FormationProtector {
    private static final String TAG = "Protector";
    private static final String TAG_HIDES_CIRCLE = "ProtectorHidesCircle";

    private final FormationRunner runner;
    /** Centre of the formation it is linked to, running or not. */
    @Nullable
    private BlockPos center;
    /** That formation, while it helps. */
    @Nullable
    private FormationRunner active;
    /** Whether that formation is not in the world now, so that nobody knows if it still runs. */
    private boolean away;
    /** Whether that formation is breached: it will help again. */
    private boolean breached;
    /** Whether the other formation hides the circle of this one. Sent to the clients, which may not see the other. */
    private boolean hidesCircle;

    FormationProtector(FormationRunner runner) {
        this.runner = runner;
    }

    public void linkTo(@Nullable BlockPos protector) {
        center = protector;
        refresh();
        runner.sync();
    }

    /** Centre of the formation it is linked to, running or not. */
    public Optional<BlockPos> center() {
        return Optional.ofNullable(center);
    }

    public boolean isLinkedTo(BlockPos protector) {
        return protector.equals(center);
    }

    /** Looks at the other formation again. */
    void refresh() {
        find();
        if (runner.level().isClientSide() || away) {
            return;
        }
        boolean hides = active != null && active.runes().effects(HideLinkedCirclesEffect.class).findAny().isPresent();
        if (hides != hidesCircle) {
            hidesCircle = hides;
            runner.sync();
        }
    }

    private void find() {
        active = null;
        away = false;
        breached = false;
        if (center == null) {
            return;
        }
        Level level = runner.level();
        away = !level.isLoaded(center);
        if (away) {
            return;
        }
        FormationRunner other = FormationCenter.runnerAt(level, center).orElse(null);
        if (other == null || !(other.effect() instanceof ProtectorEffect effect)
                || !effect.linkedTo(other).contains(runner.core())) {
            if (!level.isClientSide()) {
                center = null; // It was broken, or linked to others
                runner.sync();
            }
            return;
        }
        breached = other.isBreached();
        if (!other.isActive() || !Objects.equals(other.owner(), runner.owner())
                || !effect.protectedBy(other).contains(runner.core())) {
            return;
        }
        // Its chunk is there but the game did not start it yet
        away = !level.isClientSide() && other.formation() == null;
        active = away ? null : other;
    }

    /** Whether it gets some help now. */
    public boolean isActive() {
        return active != null && active.isActive();
    }

    boolean hidesCircle() {
        return hidesCircle;
    }

    /** Whether it does not help now, but may help again later. */
    boolean isAway() {
        return away || breached;
    }

    /** The formation helping this one now. */
    public Optional<FormationRunner> active() {
        return isActive() ? Optional.of(active) : Optional.empty();
    }

    /** Takes energy from the other formation. Returns whether there was enough. */
    boolean useEnergy(int ticks) {
        refresh(); // Only takes from a formation that is really there
        return isActive() && active.giveEnergy(ticks);
    }

    /** What the runes of the other formation make of a value of this one. */
    float change(ResourceLocation value, float normal) {
        return isActive() ? active.runes().change(value, normal, 1) : normal;
    }

    /** The centres near which the owner gives its full power to this formation. */
    List<BlockPos> bondPlaces() {
        if (!isActive() || !(active.effect() instanceof ProtectorEffect effect)) {
            return List.of(runner.core());
        }
        return Stream.concat(Stream.of(center), effect.protectedBy(active).stream()).toList();
    }

    void save(CompoundTag tag) {
        if (center != null) {
            tag.put(TAG, NbtUtils.writeBlockPos(center));
            tag.putBoolean(TAG_HIDES_CIRCLE, hidesCircle);
        }
    }

    void load(CompoundTag tag) {
        center = NbtUtils.readBlockPos(tag, TAG).orElse(null);
        hidesCircle = tag.getBoolean(TAG_HIDES_CIRCLE);
    }
}
