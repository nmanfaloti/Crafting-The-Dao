package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.skill.LockedSlot;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;

/**
 * The weapon in hand flies where its owner looks, through those it is after and their enemies, until it is called back. How it does is told by its {@link FlyingWeapon}.
 *
 * @param drain  what it costs each second, as a share of all the Qi the caster can hold
 * @param range  how far from its owner it goes, in blocks
 * @param back   its speed when it comes back, in blocks per tick
 * @param fallen ticks it stays down once deflected
 * @param aim    how it is given someone to follow
 * @param ofQi   the ranks that each add a likeness of Qi
 * @param share  how much of the damage these do
 */
public record GuidedSword(float drain, float range, float back, int fallen, Aim aim, List<Integer> ofQi, float share) implements SkillEffect {
    /**
     * @param near   how far from the middle of the view an enemy is still chosen, in degrees
     * @param lost   farther than this from it, the target is not looked at any more
     * @param away   ticks without being looked at after which it is let go
     * @param hidden ticks behind a wall after which it is let go
     * @param passer ticks a peaceful creature must stay under the eyes to take the place of the target
     * @param search ticks between two searches of an enemy
     * @param sight  ticks between two looks at whether the target is hidden
     */
    public record Aim(float near, float lost, int away, int hidden, int passer, int search, int sight) {
        static final Codec<Aim> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.floatRange(0, 90).fieldOf("near").forGetter(Aim::near),
                Codec.floatRange(0, 180).fieldOf("lost").forGetter(Aim::lost),
                ExtraCodecs.POSITIVE_INT.fieldOf("away").forGetter(Aim::away),
                ExtraCodecs.POSITIVE_INT.fieldOf("hidden").forGetter(Aim::hidden),
                ExtraCodecs.POSITIVE_INT.fieldOf("passer").forGetter(Aim::passer),
                ExtraCodecs.POSITIVE_INT.fieldOf("search").forGetter(Aim::search),
                ExtraCodecs.POSITIVE_INT.fieldOf("sight").forGetter(Aim::sight)
        ).apply(in, Aim::new));
    }

    public static final MapCodec<GuidedSword> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.floatRange(0, 1).fieldOf("drain").forGetter(GuidedSword::drain),
            Codec.floatRange(4, 64).fieldOf("range").forGetter(GuidedSword::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("back").forGetter(GuidedSword::back),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("fallen").forGetter(GuidedSword::fallen),
            Aim.CODEC.fieldOf("aim").forGetter(GuidedSword::aim),
            ExtraCodecs.POSITIVE_INT.listOf().fieldOf("of_qi_at_ranks").forGetter(GuidedSword::ofQi),
            Codec.floatRange(0, 1).fieldOf("of_qi_share").forGetter(GuidedSword::share)
    ).apply(in, GuidedSword::new));

    @Override
    public MapCodec<GuidedSword> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        List<Fact> facts = new ArrayList<>(List.of(
                Fact.of("guided_sword", "drain", drain * paid * 100),
                Fact.of("guided_sword", "range", range)));
        weapon(reader).or(() -> FlyingWeapon.named(reader.registryAccess(), CombatStyles.SWORD)).map(FlyingWeapon::pass)
                .ifPresent(pass -> facts.add(Fact.of("guided_sword", "pass", pass.force() * 100, pass.posture())));
        facts.add(Fact.of("guided_sword", "swords", 1 + swordsOfQi(rank)));
        return facts;
    }

    /** How what they hold flies. */
    private static Optional<FlyingWeapon> weapon(Player holder) {
        return FlyingWeapon.of(holder.registryAccess(), holder.getMainHandItem());
    }

    int swordsOfQi(int rank) {
        return (int) ofQi.stream().filter(needed -> rank >= needed).count();
    }

    @Override
    public boolean isArmed(Player caster) {
        return weapon(caster).isPresent();
    }

    /** A weapon that does not fly is told from no weapon at all. */
    @Override
    public Component lack(Player caster) {
        return CombatStyles.of(caster.getMainHandItem()).isPresent() ? Component.translatable("message.ctdmod.skill.no_flight") : SkillEffect.super.lack(caster);
    }

    @Override
    public SkillGesture gesture(Player caster, SkillGesture usual) {
        return weapon(caster).map(weapon -> usual.as(weapon.launch().movement())).orElse(usual);
    }

    @Override
    public boolean isUnderWay(Player caster) {
        return LockedSlot.of(caster) != LockedSlot.NONE;
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        weapon(caster).ifPresent(weapon -> SwordFlight.begin(caster, this, weapon, rank));
        // it serves once it touches someone
        return false;
    }

    @Override
    public void callBack(ServerPlayer caster) {
        SwordFlight.call(caster);
    }
}
