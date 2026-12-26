package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.CenterAction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;

/**
 * What two merged formations can do that none of them could alone. To add a kind: implement it, register its codec in
 * {@link FusionPowerTypes}, name it in the JSON of a {@link FormationFusion}, and draw it on the client with a
 * {@code FusionPainter}.
 */
public interface FusionPower {
    Codec<FusionPower> CODEC = CTDRegistries.FUSION_POWER_TYPES.byNameCodec()
            .dispatch(FusionPower::codec, codec -> codec);

    /** The codec registered for this kind of power. */
    MapCodec<? extends FusionPower> codec();

    /** Called on the server when two formations merge: what they then do at each tick. */
    FusionTicker start(Fusion fusion);

    /** What it does, for the guide and the insight tooltip. */
    List<Component> describe();

    /** What the owner can ask it from their screens, see {@link FusionTicker#act}. Works on both sides. */
    default Optional<CenterAction> action() {
        return Optional.empty();
    }

    /**
     * What the energy use of both formations is multiplied by, over the one of the {@link FormationFusion}. Works on both
     * sides.
     *
     * @param data what it saved
     */
    default float energyUse(CompoundTag data) {
        return 1;
    }

    static Component line(String name, Object... args) {
        return Component.translatable("fusion_power.ctdmod." + name, args);
    }
}
