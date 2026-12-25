package net.ctd.ctdmod.formation.rune;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.blockentity.formation.ElementalRuneEntity;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationLook;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.FormationSupport;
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
    private int rareSlotCount;
    /** Where the formation runs, once its runes are known. */
    @Nullable
    private Level level;
    private RuneSet set = RuneSet.EMPTY;
    private List<Applied<RuneEffect>> effects = List.of();
    @Nullable
    private ResourceKey<RuneCombination> combination;

    // LOOKING AT THE SLOTS

    /** Looks at the slots again. The formation must run. */
    public void refresh(Level world, FormationShape shape, RuneSupport newSupport, FormationLevel power,
            FormationLook look) {
        level = world;
        int newSlotCount = newSupport.slotsAt(power);
        int newRareSlotCount = newSupport.rareSlotsAt(power);
        List<BlockPos> places = shape.runeSlots();
        boolean changed = newSupport != support || newSlotCount != slotCount
                || newRareSlotCount != rareSlotCount;
        ElementalRuneEntity[] there = new ElementalRuneEntity[places.size()];
        for (int i = 0; i < places.size(); i++) {
            if (level.isLoaded(places.get(i))) {
                there[i] = level.getBlockEntity(places.get(i)) instanceof ElementalRuneEntity rune ? rune : null;
                ResourceKey<FormationRune> key = there[i] == null ? null : there[i].rune();
                changed |= !Objects.equals(found.set(i, key), key);
            }
        }
        if (changed) {
            support = newSupport;
            slotCount = newSlotCount;
            rareSlotCount = newRareSlotCount;
            combine();
        }
        for (int i = 0; i < places.size(); i++) {
            if (found.get(i) != null && there[i] != null) {
                show(level, there[i], useOf(i), look);
            }
        }
    }

    private void combine() {
        Registry<FormationRune> registry = level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_RUNE);
        Map<ResourceKey<FormationRune>, FormationRune> working = new LinkedHashMap<>();
        slots.clear();
        for (int i = 0; i < found.size(); i++) {
            ResourceKey<FormationRune> key = found.get(i);
            FormationRune rune = key == null ? null : registry.get(key);
            if (rune != null && support.effects().containsKey(key) && working.size() < slotCount
                    && (!rune.rare() || keysOf(working, true).size() < rareSlotCount)
                    && working.putIfAbsent(key, rune) == null) {
                slots.put(key, i);
            }
        }
        set = RuneSet.of(working, support);
        Optional<Holder.Reference<RuneCombination>> named = level.registryAccess()
                .registryOrThrow(CTDRegistries.RUNE_COMBINATION).holders()
                .filter(one -> isNamed(one.value(), working)).findFirst();
        combination = named.map(Holder.Reference::key).orElse(null);
        effects = Stream.concat(
                working.keySet().stream().flatMap(key -> support.effects().get(key).stream()
                        .map(effect -> new Applied<>(effect, set.strengths().get(key)))),
                named.stream().flatMap(one -> one.value().effects().stream())
                        .map(effect -> new Applied<>(effect, RuneCombination.STRENGTH))).toList();
    }

    private static Set<ResourceKey<FormationRune>> keysOf(Map<ResourceKey<FormationRune>, FormationRune> runes,
            boolean rare) {
        return runes.entrySet().stream().filter(entry -> entry.getValue().rare() == rare).map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    /** Whether the runes of one kind are those of a combination, all of them and no other. */
    private static boolean isNamed(RuneCombination combination, Map<ResourceKey<FormationRune>, FormationRune> runes) {
        Set<ResourceKey<FormationRune>> named = Set.copyOf(combination.runes());
        return keysOf(runes, true).equals(named) || keysOf(runes, false).equals(named);
    }

    /** The rune in a slot, working or not. */
    public Optional<ResourceKey<FormationRune>> runeIn(int slot) {
        return Optional.ofNullable(found.get(slot));
    }

    /** What the rune in a slot does. Only call it when there is one. */
    public RuneUse useOf(int slot) {
        ResourceKey<FormationRune> key = found.get(slot);
        if (!support.effects().containsKey(key)) {
            return RuneUse.refused(RuneUse.Status.USELESS);
        }
        Integer working = slots.get(key);
        if (working == null) {
            return RuneUse.refused(slots.size() < slotCount ? RuneUse.Status.TOO_MANY_RARE : RuneUse.Status.TOO_MANY);
        }
        return working != slot ? RuneUse.refused(RuneUse.Status.DUPLICATE)
                : new RuneUse(RuneUse.Status.ACTIVE, set.strengths().get(key), support.effects().get(key));
    }

    private static void show(Level level, ElementalRuneEntity rune, RuneUse use, FormationLook look) {
        boolean working = use.status() == RuneUse.Status.ACTIVE;
        if (level.isClientSide()) {
            rune.onUsed(use);
        } else if (rune.getBlockState().getValue(FormationRuneBlock.LIT) == working) {
            return; // Nearly always
        } else if (working) {
            setLit(level, rune.getBlockPos(), true, look);
        } else {
            putOut(level, rune.getBlockPos());
        }
    }

    private static void setLit(Level level, BlockPos pos, boolean lit, FormationLook look) {
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) instanceof ElementalRuneEntity && state.getValue(FormationRuneBlock.LIT) != lit) {
            level.setBlock(pos, FormationSupport.lit(state, lit, look), Block.UPDATE_CLIENTS);
        }
    }

    /** Puts a rune out, unless a running formation uses it. */
    private static void putOut(Level level, BlockPos pos) {
        if (FormationManager.onTheWay(level, pos.getCenter(), pos.getCenter()).stream()
                .noneMatch(formation -> formation.runes().lights(formation.shape(), pos))) {
            setLit(level, pos, false, FormationLook.DEFAULT);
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
        rareSlotCount = 0;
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

    /** What the runes add to a value counted in whole numbers: at least one if they add something. */
    public int addWhole(ResourceLocation value, float efficiency) {
        float added = change(value, 0, efficiency);
        return added > 0 ? Math.max(1, (int) added) : 0;
    }

    /**
     * What the runes make of a value of the formation, see {@link RuneValues}.
     *
     * @param efficiency share of their power the runes have now
     */
    public float change(ResourceLocation value, float normal, float efficiency) {
        float total = 0;
        for (Applied<RuneEffect> applied : effects) {
            total += applied.effect().change(value, level) * applied.strength();
        }
        return total == 0 ? normal : limit(value, normal + total * efficiency);
    }

    /** Keeps a value that the runes changed within its limits. */
    public float limit(ResourceLocation value, float amount) {
        return slots.isEmpty() ? amount : support.limit(value, amount);
    }

    /** The effects of a kind. */
    public <T extends RuneEffect> Stream<Applied<T>> effects(Class<T> kind) {
        if (effects.isEmpty()) {
            return Stream.empty();
        }
        return effects.stream().filter(applied -> kind.isInstance(applied.effect()))
                .map(applied -> new Applied<>(kind.cast(applied.effect()), applied.strength()));
    }

    /** What the effects of a kind do in all, 0 if there is none. */
    public <T extends RuneEffect> double total(Class<T> kind, ToDoubleFunction<T> amount) {
        return effects(kind).mapToDouble(applied -> amount.applyAsDouble(applied.effect()) * applied.strength()).sum();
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
