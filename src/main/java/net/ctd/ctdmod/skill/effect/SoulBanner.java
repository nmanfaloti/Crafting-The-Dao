package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.ctd.ctdmod.skill.SoulBannerItem;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;

/**
 * A banner is planted, and the souls it keeps go through the enemies.
 *
 * @param released how many souls go out at once, at the first rank
 * @param more     how many more at each rank
 * @param range    how far from the caster they go, in blocks
 * @param damage   what each does, in half hearts, whatever is worn
 * @param together how many go for the same enemy at once
 * @param life     ticks they stay out
 * @param flight   how they move
 * @param keeper   what a banner keeps
 */
public record SoulBanner(int released, int more, float range, float damage, int together, int life, Flight flight, Keeper keeper) implements SkillEffect {
    /** Half hearts in a heart. */
    private static final float HEART = 2;
    private static final float SECOND = 20;

    /**
     * @param speed in blocks per tick
     * @param steer how much of their way they change in a tick, 0 to 1
     * @param rise  ticks they rise from the banner before they look for someone
     */
    public record Flight(float speed, float steer, int rise) {
        static final Codec<Flight> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(Flight::speed),
                Codec.floatRange(0.01f, 1).fieldOf("steer").forGetter(Flight::steer),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("rise").forGetter(Flight::rise)
        ).apply(in, Flight::new));
    }

    /**
     * @param capacity how many souls there is room for
     * @param boss     how many the one of a boss is worth
     * @param lost     the share that goes away when its bearer dies
     */
    public record Keeper(int capacity, int boss, float lost) {
        static final Codec<Keeper> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("capacity").forGetter(Keeper::capacity),
                ExtraCodecs.POSITIVE_INT.fieldOf("boss").forGetter(Keeper::boss),
                Codec.floatRange(0, 1).fieldOf("lost_on_death").forGetter(Keeper::lost)
        ).apply(in, Keeper::new));
    }

    public static final MapCodec<SoulBanner> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("released").forGetter(SoulBanner::released),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("more_each_rank").forGetter(SoulBanner::more),
            Codec.floatRange(1, 64).fieldOf("range").forGetter(SoulBanner::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(SoulBanner::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("together").forGetter(SoulBanner::together),
            ExtraCodecs.POSITIVE_INT.fieldOf("life").forGetter(SoulBanner::life),
            Flight.CODEC.fieldOf("flight").forGetter(SoulBanner::flight),
            Keeper.CODEC.fieldOf("banner").forGetter(SoulBanner::keeper)
    ).apply(in, SoulBanner::new));

    @Override
    public MapCodec<SoulBanner> codec() {
        return CODEC;
    }

    /** What the banners keep, as the skill that calls their souls tells it. */
    public static Optional<Keeper> keeper(HolderLookup<Skill> skills) {
        return skills.listElements().map(Holder::value).map(Skill::effect)
                .filter(SoulBanner.class::isInstance).map(effect -> ((SoulBanner) effect).keeper()).findFirst();
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("soul_banner", "souls", released(rank), life / SECOND),
                Fact.of("soul_banner", "damage", damage / HEART),
                Fact.of("soul_banner", "range", range),
                Fact.of("soul_banner", "keeps", keeper.capacity()));
    }

    int released(int rank) {
        return released + more * (rank - 1);
    }

    @Override
    public boolean isArmed(Player caster) {
        return SoulBannerItem.carried(caster, souls -> souls.count() > 0).isPresent();
    }

    @Override
    public Component lack(Player caster) {
        String what = SoulBannerItem.carried(caster, any -> true).isPresent() ? "empty" : "none";
        return Component.translatable("message.ctdmod.soul_banner." + what);
    }

    @Override
    public void begin(ServerPlayer caster, SkillGesture gesture, int rank) {
        SoulRelease.raise(caster);
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        SoulRelease.plant(caster, this, rank);
        // it serves once a soul touches someone
        return false;
    }

    @Override
    public void end(ServerPlayer caster) {
        SoulRelease.lower(caster);
    }
}
