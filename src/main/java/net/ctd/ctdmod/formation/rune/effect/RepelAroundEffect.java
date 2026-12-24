package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationPush;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** When someone is saved, pushes the enemies near them away. */
public record RepelAroundEffect(float blocks, float range) implements RebirthEffect {
    public static final MapCodec<RepelAroundEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(RepelAroundEffect::blocks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(RepelAroundEffect::range)
    ).apply(instance, RepelAroundEffect::new));

    @Override
    public MapCodec<RepelAroundEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("repel_around", RuneEffect.number(blocks * strength), RuneEffect.number(range));
    }

    @Override
    public void onRebirth(ActiveFormation formation, LivingEntity saved, float power) {
        FormationFriends.enemiesAround(formation, saved, range).forEach(enemy ->
                FormationPush.away(enemy, saved.position(), blocks * power));
    }
}
