package net.ctd.ctdmod.formation.rune;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.blockentity.formation.ElementalRuneEntity;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The runes added to a running formation: finds them in its slots, lights them and knows what they do. Both sides look
 * at the same blocks, so nothing has to be sent.
 */
public final class ActiveRunes {
    /** An effect of a rune, with the strength of this rune. */
    public record Applied<T>(T effect, float strength) {
    }

    /** What was in each slot. A slot in an unloaded chunk keeps what it had. */
    private final List<ResourceKey<FormationRune>> found =
            new ArrayList<>(Collections.nCopies(FormationShape.RUNE_SLOTS, null));
    /** Slot of each rune that works. */
    private final Map<ResourceKey<FormationRune>, Integer> slots = new LinkedHashMap<>();
    private RuneSupport support = RuneSupport.NONE;
    private int slotCount;
    private RuneSet set = RuneSet.EMPTY;
    private List<Applied<RuneEffect>> effects = List.of();
    @Nullable
    private ResourceKey<RuneCombination> combination;

    // LOOKING AT THE SLOTS

    /** Looks at the slots again. The formation must run. */
    public void refresh(Level level, FormationShape shape, RuneSupport newSupport, FormationLevel power) {
        int newSlotCount = newSupport.slotsAt(power);
        List<BlockPos> places = shape.runeSlots();
        boolean changed = newSupport != support || newSlotCount != slotCount;
        for (int i = 0; i < places.size(); i++) {
            if (level.isLoaded(places.get(i))) {
                ResourceKey<FormationRune> rune = runeAt(level, places.get(i));
                changed |= !Objects.equals(found.set(i, rune), rune);
            }
        }
        if (changed) {
            support = newSupport;
            slotCount = newSlotCount;
            combine(level);
        }
        for (int i = 0; i < places.size(); i++) {
            if (found.get(i) != null && level.isLoaded(places.get(i))) {
                show(level, places.get(i), useOf(i));
            }
        }
    }

    @Nullable
    private static ResourceKey<FormationRune> runeAt(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ElementalRuneEntity rune ? rune.rune() : null;
    }

    private void combine(Level level) {
        Registry<FormationRune> registry = level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_RUNE);
        Map<ResourceKey<FormationRune>, FormationRune> working = new LinkedHashMap<>();
        slots.clear();
        for (int i = 0; i < found.size(); i++) {
            ResourceKey<FormationRune> key = found.get(i);
            FormationRune rune = key == null ? null : registry.get(key);
            if (rune != null && support.effects().containsKey(key) && working.size() < slotCount
                    && working.putIfAbsent(key, rune) == null) {
                slots.put(key, i);
            }
        }
        set = RuneSet.of(working, support);
        effects = working.keySet().stream().flatMap(key -> support.effects().get(key).stream()
                .map(effect -> new Applied<>(effect, set.strengths().get(key)))).toList();
        combination = level.registryAccess().registryOrThrow(CTDRegistries.RUNE_COMBINATION).holders()
                .filter(one -> set.isExactly(one.value().runes())).map(Holder.Reference::key)
                .findFirst().orElse(null);
    }

    private RuneUse useOf(int slot) {
        ResourceKey<FormationRune> key = found.get(slot);
        if (!support.effects().containsKey(key)) {
            return RuneUse.refused(RuneUse.Status.USELESS);
        }
        Integer working = slots.get(key);
        if (working == null) {
            return RuneUse.refused(RuneUse.Status.TOO_MANY);
        }
        return working != slot ? RuneUse.refused(RuneUse.Status.DUPLICATE)
                : new RuneUse(RuneUse.Status.ACTIVE, set.strengths().get(key), support.effects().get(key));
    }

    private static void show(Level level, BlockPos pos, RuneUse use) {
        if (level.isClientSide()) {
            if (level.getBlockEntity(pos) instanceof ElementalRuneEntity rune) {
                rune.onUsed(use);
            }
        } else if (use.status() == RuneUse.Status.ACTIVE) {
            setLit(level, pos, true);
        } else {
            putOut(level, pos);
        }
    }

    private static void setLit(Level level, BlockPos pos, boolean lit) {
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) instanceof ElementalRuneEntity && state.getValue(FormationRuneBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(FormationRuneBlock.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    /** Puts a rune out, unless a running formation uses it. */
    private static void putOut(Level level, BlockPos pos) {
        if (FormationManager.onTheWay(level, pos.getCenter(), pos.getCenter()).stream()
                .noneMatch(formation -> formation.runes().lights(formation.shape(), pos))) {
            setLit(level, pos, false);
        }
    }

    private boolean lights(FormationShape shape, BlockPos pos) {
        int slot = shape.runeSlots().indexOf(pos);
        return slot >= 0 && slots.containsValue(slot);
    }

    /** The formation stopped, and is not among the running ones any more. */
    public void stop(Level level, FormationShape shape) {
        List<BlockPos> used = shape.runeSlots().stream().filter(pos -> lights(shape, pos)).toList();
        clear();
        if (!level.isClientSide()) {
            used.forEach(pos -> putOut(level, pos));
        }
    }

    public void clear() {
        found.replaceAll(rune -> null);
        slots.clear();
        support = RuneSupport.NONE;
        slotCount = 0;
        set = RuneSet.EMPTY;
        effects = List.of();
        combination = null;
    }

    // WHAT THEY DO

    /** Called once per second. */
    public void tick(ActiveFormation formation, ServerLevel level) {
        for (Applied<RuneEffect> applied : effects) {
            applied.effect().tick(formation, level, applied.strength());
        }
    }

    /**
     * What the runes make of a value of the formation, see {@link RuneValues}.
     *
     * @param efficiency share of their power the runes have now
     */
    public float change(ResourceLocation value, float normal, float efficiency) {
        float total = 0;
        for (Applied<RuneEffect> applied : effects) {
            total += applied.effect().change(value) * applied.strength();
        }
        return total == 0 ? normal : limit(value, normal + total * efficiency);
    }

    /** Keeps a value that the runes changed within its limits. */
    public float limit(ResourceLocation value, float amount) {
        return slots.isEmpty() ? amount : support.limit(value, amount);
    }

    /** The effects of a kind. */
    public <T extends RuneEffect> Stream<Applied<T>> effects(Class<T> kind) {
        return effects.stream().filter(applied -> kind.isInstance(applied.effect()))
                .map(applied -> new Applied<>(kind.cast(applied.effect()), applied.strength()));
    }

    /** How fast the formation uses its energy, compared to one without runes. */
    public float energyRate() {
        return Math.max(0, change(RuneValues.ENERGY_USE, 1, 1) + support.energyUse() * slots.size());
    }

    // WHAT THEY ARE

    public RuneSet set() {
        return set;
    }

    /** Slot of a rune of the {@link #set()}, in the order of {@link FormationShape#runeSlots()}. */
    public int slotOf(ResourceKey<FormationRune> rune) {
        return slots.get(rune);
    }

    /** How many more runes would work. */
    public int freeSlots() {
        return Math.min(slotCount, found.size()) - slots.size();
    }

    public Optional<ResourceKey<RuneCombination>> combination() {
        return Optional.ofNullable(combination);
    }
}
