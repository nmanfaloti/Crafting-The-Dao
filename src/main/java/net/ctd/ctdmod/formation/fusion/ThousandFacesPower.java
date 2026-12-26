package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * The enemies do not know who is who any more: enemy players see the others as the same shape of mist, and monsters
 * fight each other. Each return of the labyrinth leaves a false double of the enemy.
 *
 * @param doubles       how many there can be at once
 * @param doubleSeconds how long one runs
 */
public record ThousandFacesPower(int doubles, int doubleSeconds) implements FusionPower {
    public static final MapCodec<ThousandFacesPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("doubles").forGetter(ThousandFacesPower::doubles),
            ExtraCodecs.POSITIVE_INT.fieldOf("double_seconds").forGetter(ThousandFacesPower::doubleSeconds)
    ).apply(instance, ThousandFacesPower::new));
    public static final int ACT_DOUBLE = 2;

    @Override
    public MapCodec<ThousandFacesPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new ThousandFaces(fusion, this);
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("thousand_faces"),
                FusionPower.line("thousand_faces.monsters"),
                FusionPower.line("thousand_faces.double", doubleSeconds),
                FusionPower.line("thousand_faces.boss"));
    }
}
