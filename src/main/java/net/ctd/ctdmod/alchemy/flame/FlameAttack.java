package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/**
 * What a flame does to the enemies around its owner, written in the flame's JSON as {@code {"type": "ctdmod:wave", ...}}.
 * The kinds are registered in {@link FlameAttacks} (or by an addon). Numbers are those of a full charge at full power.
 */
public interface FlameAttack {
    /** Radius of the weakest attack, compared to its full radius. */
    float SMALLEST = 0.6f;

    Codec<FlameAttack> CODEC = Codec.lazyInitialized(() ->
            CTDRegistries.FLAME_ATTACK_TYPES.byNameCodec().dispatch(FlameAttack::codec, codec -> codec));

    MapCodec<? extends FlameAttack> codec();

    /** Share of all the Qi the player can hold that it takes at full power, see {@link net.ctd.ctdmod.data.SourceQi}. */
    float qiCost();

    /** How far from its centre it reaches, in blocks. */
    float radius();

    /** What each blow does. */
    FlameHit hit();

    /** Lets it go around the player, with this share of its strength, 0 to 1. */
    void launch(ServerPlayer player, Holder.Reference<AlchemyFlame> flame, float power);

    /** Size of an attack compared to its full one: from {@link #SMALLEST}, and over 1 with {@link FlameMastery#growth}. */
    static float size(float power, float growth) {
        return Mth.lerp(power, SMALLEST, 1) * growth;
    }

    /** Translated name, {@code flame_attack.<namespace>.<path>} in the lang files. */
    default Component displayName() {
        ResourceLocation id = CTDRegistries.FLAME_ATTACK_TYPES.getKey(codec());
        return Component.translatable(id == null ? "flame_attack.unknown" : id.toLanguageKey("flame_attack"));
    }
}
