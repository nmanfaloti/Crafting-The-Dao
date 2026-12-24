package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A giant tree of fire grows behind the owner. Its roots seize the enemies and burn them, its petals heal the owner and
 * their friends.
 *
 * @param grow     ticks it takes to grow
 * @param duration ticks in all
 * @param interval ticks between two blows of the roots
 * @param heal     half hearts given at each of them
 */
public record LifeTree(float meditationCost, float radius, int grow, int duration, int interval, float heal, FlameHit hit) implements FlameField.Attack {
    /** How far behind the owner it stands, in blocks. */
    private static final double BEHIND = 5;
    /** Ticks it takes to fade. */
    public static final int FADE = 26;
    /** Plants that grow at each blow. */
    private static final int PLANTS = 14;
    /** Height of its branches, compared to its reach. */
    private static final float CROWN = 0.5f;

    static final MapCodec<LifeTree> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FlameAttacks.COST.fieldOf("meditation_cost").forGetter(LifeTree::meditationCost),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(LifeTree::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("grow").forGetter(LifeTree::grow),
            ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(LifeTree::duration),
            ExtraCodecs.POSITIVE_INT.fieldOf("interval").forGetter(LifeTree::interval),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("heal").forGetter(LifeTree::heal),
            FlameHit.CODEC.fieldOf("hit").forGetter(LifeTree::hit)
    ).apply(instance, LifeTree::new));

    @Override
    public MapCodec<LifeTree> codec() {
        return CODEC;
    }

    @Override
    public float violence(float age) {
        return 0.5f * FlameField.blow(age, 0, grow);
    }

    @Override
    public Vec3 origin(ServerPlayer player, FlameField field) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        return FlameField.ground(player.serverLevel(), player.position().subtract(look.scale(BEHIND)).add(0, 2, 0), field);
    }

    @Override
    public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
        int age = field.tickCount;
        float reach = radius * field.size();
        if (age == 1) {
            field.sound(SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5f);
            field.sound(SoundEvents.BEACON_ACTIVATE, 1.5f, 0.6f);
        }
        if (age < grow || age > duration - Rooted.HOLD) {
            return;
        }
        boolean beat = age % interval == 0 && age <= duration - FADE;
        for (LivingEntity foe : FlameTargets.aroundTall(field, owner, field.position(), reach, reach * CROWN)) {
            seize(field, foe);
            if (beat) {
                field.strikeInPlace(foe, hit, field.position());
            }
        }
        if (beat) {
            for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, field.getBoundingBox().inflate(reach),
                    other -> other == owner || owner.isAlliedTo(other) && !FlameTargets.isFoe(owner, other))) {
                friend.heal(heal * field.power());
            }
            FlameScars.grow(level, field.position(), reach, PLANTS);
        }
    }

    /** It cannot move by itself any more, but what throws it still does. */
    private static void seize(FlameField field, LivingEntity foe) {
        if (foe.getType().is(CTDMobEffects.IGNORES_SPEED)) {
            field.drag(foe, Vec3.ZERO);
        } else {
            Rooted.hold(foe);
        }
    }
}
