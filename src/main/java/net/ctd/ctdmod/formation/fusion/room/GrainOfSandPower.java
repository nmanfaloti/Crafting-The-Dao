package net.ctd.ctdmod.formation.fusion.room;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ctd.ctdmod.formation.CenterAction;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.fusion.Fusion;
import net.ctd.ctdmod.formation.fusion.FusionPower;
import net.ctd.ctdmod.formation.fusion.FusionTicker;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * A gate opens between the two centres, to a secret room of the owner in another space. They can have as many as they
 * want.
 *
 * @param sizes         for each level, how large a room becomes
 * @param energyPerRoom part of the usual energy use that each open room adds, after the first one
 */
public record GrainOfSandPower(Map<FormationLevel, RoomSize> sizes, float energyPerRoom) implements FusionPower {
    public static final MapCodec<GrainOfSandPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(RoomSize.CODEC).fieldOf("sizes").forGetter(GrainOfSandPower::sizes),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("energy_per_room").forGetter(GrainOfSandPower::energyPerRoom)
    ).apply(instance, GrainOfSandPower::new));
    private static final String TAG_ROOM = "Room";
    /** How many rooms the owner keeps open: the client needs it for the energy. */
    private static final String TAG_OPEN = "Open";

    @Override
    public MapCodec<GrainOfSandPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new GrainPortal(fusion, this);
    }

    // WHAT IT SAVES

    /** Which room of the owner the gate should lead to, from 0. */
    static int roomIn(CompoundTag data) {
        return data.getInt(TAG_ROOM);
    }

    static CompoundTag withRoom(CompoundTag data, int room) {
        return with(data, TAG_ROOM, room);
    }

    static int openRoomsIn(CompoundTag data) {
        return data.getInt(TAG_OPEN);
    }

    static CompoundTag withOpenRooms(CompoundTag data, int count) {
        return with(data, TAG_OPEN, count);
    }

    private static CompoundTag with(CompoundTag data, String tag, int value) {
        CompoundTag changed = data.copy();
        changed.putInt(tag, value);
        return changed;
    }

    // BOTH SIDES

    @Override
    public float energyUse(CompoundTag data) {
        return 1 + energyPerRoom * Math.max(0, openRoomsIn(data) - 1);
    }

    @Override
    public Optional<CenterAction> action() {
        return Optional.of(new CenterAction(FusionPower.line("grain_of_sand.open"),
                FusionPower.line("grain_of_sand.open.tip")));
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("grain_of_sand"),
                FusionPower.line("grain_of_sand.sizes", Arrays.stream(FormationLevel.values())
                        .map(level -> (Object) sizes.get(level).width()).toArray()),
                FusionPower.line("grain_of_sand.rooms", FormationEffect.percent(energyPerRoom)),
                FusionPower.line("grain_of_sand.storage"), FusionPower.line("grain_of_sand.guests"));
    }
}
