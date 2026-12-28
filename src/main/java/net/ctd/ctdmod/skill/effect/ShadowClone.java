package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.network.SkillLightPayload;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Leaves a double that stands there and draws the monsters around, again and again. It takes some blows, then bursts.
 *
 * @param life     ticks it stays
 * @param longer   ticks more for each rank
 * @param strength what it can take before it bursts, in half hearts
 * @param draws    how far it draws the monsters that want its author, in blocks
 * @param radius   of its burst, in blocks
 * @param damage   of its burst, in half hearts
 */
public record ShadowClone(int life, int longer, float strength, float draws, float radius, float damage) implements SkillEffect {
    private static final float SECOND = 20;
    private static final float HEART = 2;
    /** Ticks its smoke stays. */
    private static final int SMOKE = 16;

    public static final MapCodec<ShadowClone> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("life").forGetter(ShadowClone::life),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("longer").forGetter(ShadowClone::longer),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("strength").forGetter(ShadowClone::strength),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("draws").forGetter(ShadowClone::draws),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(ShadowClone::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(ShadowClone::damage)
    ).apply(in, ShadowClone::new));

    /** One each. */
    private static final Map<ServerPlayer, LightningImage> CLONES = new WeakHashMap<>();

    @Override
    public MapCodec<ShadowClone> codec() {
        return CODEC;
    }

    int lasts(int rank) {
        return life + longer * (rank - 1);
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("shadow_clone", "lasts", lasts(rank) / SECOND),
                Fact.of("shadow_clone", "strength", strength / HEART),
                Fact.of("shadow_clone", "draws", draws),
                Fact.of("shadow_clone", "burst", damage / HEART, radius));
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        LightningImage before = CLONES.remove(caster);
        if (before != null && !before.isRemoved()) {
            before.discard();
        }
        LightningImage clone = LightningImage.stand(caster, this, rank);
        CLONES.put(caster, clone);
        SkillLightPayload.show(SkillLightPayload.Kind.SHADOW, caster.serverLevel(), clone.position(), SMOKE);
        return clone.fools();
    }

    /** It goes, and hurts the enemies of its author who stood too near. */
    void burst(ServerPlayer caster, LightningImage clone) {
        Vec3 at = clone.position();
        // its number tells what it looked like
        SkillLightPayload.show(SkillLightPayload.Kind.BURST, clone, SMOKE);
        for (LivingEntity foe : clone.level().getEntitiesOfClass(LivingEntity.class, clone.getBoundingBox().inflate(radius),
                body -> body.distanceToSqr(at) <= radius * radius && clone.hasLineOfSight(body) && FlameTargets.isFoe(caster, body))) {
            InnerBlast.hurt(caster, foe, InnerBlast.damage("skill_strike"), damage);
        }
    }
}
