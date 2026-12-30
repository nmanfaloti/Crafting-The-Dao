package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.PushPayload;
import net.ctd.ctdmod.network.StarDrainPayload;
import net.ctd.ctdmod.network.StarDrainPayload.State;
import net.ctd.ctdmod.skill.Resistance;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * An open hand that draws one enemy to it, as long as it is held, and drinks their Qi meanwhile. Too much of it hurts who drinks.
 *
 * @param range  in blocks
 * @param growth what each rank adds to it
 */
public record StarDrain(float range, float growth, Pull pull, Drink drink, Excess excess) implements SkillEffect {
    private static final ResourceKey<DamageType> DRUNK = InnerBlast.damage("star_drain");
    private static final ResourceKey<DamageType> TOO_MUCH = InnerBlast.damage("star_excess");
    private static final float HEART = 2;
    private static final int SECOND = 20;
    /** How far it is seen from, in blocks. */
    private static final double SEEN = 64;
    /** Ticks between two times the others are told how much was drunk. */
    private static final int TOLD = 5;

    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();

    /**
     * @param force   what it adds to a speed at each tick, in blocks per tick: someone who walks away stays where they are
     * @param fastest it adds nothing over this
     * @param stops   how near they come, in blocks
     * @param players ticks a player can be held
     * @param after   ticks a player resists the next one
     */
    public record Pull(float force, float fastest, float stops, int players, int after) {
        static final Codec<Pull> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("force").forGetter(Pull::force),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("fastest").forGetter(Pull::fastest),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("stops").forGetter(Pull::stops),
                ExtraCodecs.POSITIVE_INT.fieldOf("against_players").forGetter(Pull::players),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("resisted_after").forGetter(Pull::after)
        ).apply(in, Pull::new));
    }

    /**
     * A share of the Qi of the caster.
     *
     * @param first  at the first rank
     * @param growth what each rank adds to it
     */
    public record Share(float first, float growth) {
        static final Codec<Share> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.floatRange(0, 1).fieldOf("first").forGetter(Share::first),
                Codec.floatRange(0, 1).fieldOf("growth").forGetter(Share::growth)
        ).apply(in, Share::new));

        float at(int rank) {
            return first + growth * (rank - 1);
        }

        float percent(int rank) {
            return Math.round(at(rank) * 1000) / 10f;
        }
    }

    /**
     * Each second.
     *
     * @param qi       as a share of all that the caster can hold
     * @param damage   to someone who has none, in half hearts
     * @param monsters the most that those who have none give in one cast, as a share too
     * @param reserves how much Qi the creatures that cultivate hold, see {@link CultivatorQi}
     */
    public record Drink(Share qi, float damage, Share monsters, Map<DuelSkill, Float> reserves) {
        static final Codec<Drink> CODEC = RecordCodecBuilder.create(in -> in.group(
                Share.CODEC.fieldOf("qi").forGetter(Drink::qi),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("damage").forGetter(Drink::damage),
                Share.CODEC.fieldOf("from_monsters").forGetter(Drink::monsters),
                Codec.unboundedMap(DuelSkill.CODEC, ExtraCodecs.POSITIVE_FLOAT).fieldOf("reserves").forGetter(Drink::reserves)
        ).apply(in, Drink::new));
    }

    /** @param from more than this share of their Qi in one cast is too much */
    public record Excess(Share from, InnerBlast.Force blow) {
        static final Codec<Excess> CODEC = RecordCodecBuilder.create(in -> in.group(
                Share.CODEC.fieldOf("from").forGetter(Excess::from),
                InnerBlast.Force.CODEC.fieldOf("blow").forGetter(Excess::blow)
        ).apply(in, Excess::new));
    }

    public static final MapCodec<StarDrain> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(StarDrain::range),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(StarDrain::growth),
            Pull.CODEC.fieldOf("pull").forGetter(StarDrain::pull),
            Drink.CODEC.fieldOf("drink").forGetter(StarDrain::drink),
            Excess.CODEC.fieldOf("excess").forGetter(StarDrain::excess)
    ).apply(in, StarDrain::new));

    /** One cast of it. */
    private static final class Run {
        private final int rank;
        /** The share of their Qi over which it is too much. */
        private final float limit;
        @Nullable
        private LivingEntity target;
        /** Ticks since the target is held, and spent drinking. */
        private int age;
        private int drinking;
        /** Share of the Qi of the caster that they drank. */
        private float drunk;
        private boolean struck;

        private Run(int rank, float limit) {
            this.rank = rank;
            this.limit = limit;
        }
    }

    @Override
    public MapCodec<StarDrain> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("star_drain", "range", reach(rank)),
                Fact.of("star_drain", "drink", drink.qi().percent(rank), drink.monsters().percent(rank)),
                Fact.of("star_drain", "excess", excess.from().percent(rank), excess.blow().damage() / HEART, excess.blow().posture()));
    }

    private float reach(int rank) {
        return range + growth * (rank - 1);
    }

    // ------------------------------------------------------------------ while the hand is open

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        RUNS.put(caster, new Run(rank, excess.from().at(rank)));
        return false;
    }

    @Override
    public boolean hold(ServerPlayer caster, int rank, int held) {
        Run run = RUNS.get(caster);
        if (run == null || run.struck) {
            return over(caster, run, State.BROKEN);
        }
        if (run.target == null && !take(caster, run, rank)) {
            return true;
        }
        LivingEntity target = run.target;
        if (!target.isAlive() || target.level() != caster.level() || !target.closerThan(caster, reach(rank)) || LightningStep.isLeaping(target)
                || target instanceof Player && run.age >= pull.players()) {
            return over(caster, run, State.BROKEN);
        }
        if (!caster.hasLineOfSight(target)) {
            return over(caster, run, State.WALL);
        }
        run.age++;
        draw(caster, target);
        drink(caster, run, target);
        if (run.drunk > run.limit + 1e-4f) {
            over(caster, run, State.EXCESS);
            overflow(caster);
            return false;
        }
        if (run.drinking % TOLD == 0) {
            tell(caster, run, State.HELD);
        }
        return true;
    }

    /** Whom they look at, if nothing protects them. */
    private boolean take(ServerPlayer caster, Run run, int rank) {
        run.target = Sight.aimed(caster, reach(rank), other -> Blows.mayHit(caster, other))
                .filter(other -> !other.isPassenger() && !LightningStep.isLeaping(other) && Resistance.overcome(other, pull.players(), pull.after()))
                .orElse(null);
        if (run.target == null) {
            return false;
        }
        tell(caster, run, State.HELD);
        return true;
    }

    /** They can walk against it. */
    private void draw(ServerPlayer caster, LivingEntity target) {
        Vec3 way = caster.position().subtract(target.position());
        double far = way.length();
        if (far <= pull.stops() || target.getType().is(Tags.EntityTypes.BOSSES)) {
            return;
        }
        Vec3 to = way.scale(1 / far);
        double force = Math.min(pull.force(), pull.fastest() - target.getDeltaMovement().dot(to)) * (1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        // no formation is crossed so
        if (force <= 0 || Relocation.isBarred(target, target.position().add(to.scale(pull.fastest())))) {
            return;
        }
        Vec3 push = to.scale(force);
        if (target instanceof ServerPlayer player) {
            PushPayload.send(player, push);
        } else {
            target.addDeltaMovement(push);
            target.hasImpulse = true;
        }
    }

    private void drink(ServerPlayer caster, Run run, LivingEntity target) {
        run.drinking++;
        float whole = ReserveQi.max(caster);
        float share = drink.qi().at(run.rank) / SECOND;
        float sip = share * whole;
        if (target instanceof ServerPlayer || CultivatorQi.isIn(target)) {
            float taken = takeFrom(target, sip);
            if (taken > 0) {
                run.drunk += taken / whole;
                ReserveQi.rendre(caster, taken);
            }
            return;
        }
        if (run.drinking % SECOND == 0) {
            InnerBlast.hurt(caster, target, DRUNK, drink.damage());
        }
        // it goes on, but gives nothing more
        ReserveQi.rendre(caster, Math.min(sip, (drink.monsters().at(run.rank) - run.drunk) * whole));
        run.drunk += share;
    }

    /** What they had, up to this much. */
    private float takeFrom(LivingEntity target, float wanted) {
        if (target instanceof ServerPlayer player) {
            float taken = Math.min(wanted, ReserveQi.valeur(player));
            ReserveQi.prendre(player, taken);
            return taken;
        }
        return CultivatorQi.take(target, wanted, drink.reserves());
    }

    private void overflow(ServerPlayer caster) {
        caster.invulnerableTime = 0;
        caster.hurt(caster.damageSources().source(TOO_MUCH), excess.blow().damage());
        Fighter.of(caster).losePosture(excess.blow().posture());
    }

    // ------------------------------------------------------------------ the end

    /** Tells it once: what it did still counts when the hand closes. */
    private static boolean over(ServerPlayer caster, @Nullable Run run, State state) {
        if (run != null && run.target != null) {
            tell(caster, run, state);
            run.target = null;
        }
        return false;
    }

    /** It served if someone was held. */
    @Override
    public boolean release(ServerPlayer caster, int rank) {
        Run run = RUNS.remove(caster);
        over(caster, run, State.LET_GO);
        return run != null && run.age > 0;
    }

    @Override
    public void end(ServerPlayer caster) {
        over(caster, RUNS.remove(caster), State.BROKEN);
    }

    private static void tell(ServerPlayer caster, Run run, State state) {
        CTDNetworking.sendNear(caster.serverLevel(), caster.position(), SEEN, new StarDrainPayload(caster.getId(), run.target.getId(), state, run.drunk / run.limit));
    }

    /** Whether someone is drawn to a hand. */
    public static boolean holds(LivingEntity target) {
        return !RUNS.isEmpty() && RUNS.values().stream().anyMatch(run -> run.target == target);
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Blow {
        private Blow() {
        }

        /** A blow received closes the hand. */
        @SubscribeEvent
        static void onWounded(LivingDamageEvent.Post event) {
            if (!RUNS.isEmpty() && event.getNewDamage() > 0 && event.getSource().getEntity() != null && event.getEntity() instanceof ServerPlayer caster) {
                Run run = RUNS.get(caster);
                if (run != null) {
                    run.struck = true;
                }
            }
        }
    }
}
