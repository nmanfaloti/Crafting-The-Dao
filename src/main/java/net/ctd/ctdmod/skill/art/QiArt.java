package net.ctd.ctdmod.skill.art;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.network.ArtGatherPayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * A great attack of Qi, as the sects teach them. A player casts it as any skill, and their members do the same: it does not know who its author is.
 *
 * @param damage  in half hearts
 * @param posture what it takes from someone who has one
 * @param growth  what each rank adds to the damage, as a share of it
 * @param look    the name of its drawing
 * @param ail     what those it hurts suffer from after it
 * @param players share of the damage that a player takes
 */
public record QiArt(Ward ward, float damage, float posture, float growth, float players, ArtColor color, String look, Optional<MobEffectInstance> ail, ArtShape shape) implements SkillEffect {
    private static final String KIND = "qi_art";
    /** Half hearts in a heart. */
    private static final float HEART = 2;
    /** How far its Qi is seen gathering, in blocks. */
    private static final double SEEN = 64;

    public static final MapCodec<QiArt> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Ward.CODEC.fieldOf("ward").forGetter(QiArt::ward),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(QiArt::damage),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("posture").forGetter(QiArt::posture),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(QiArt::growth),
            Codec.floatRange(0, 1).fieldOf("against_players").forGetter(QiArt::players),
            ArtColor.CODEC.fieldOf("color").forGetter(QiArt::color),
            Codec.STRING.fieldOf("look").forGetter(QiArt::look),
            MobEffectInstance.CODEC.optionalFieldOf("ail").forGetter(QiArt::ail),
            ArtShape.CODEC.fieldOf("shape").forGetter(QiArt::shape)
    ).apply(in, QiArt::new));

    @Override
    public MapCodec<QiArt> codec() {
        return CODEC;
    }

    /** The Qi gathers before it leaves: that is what tells it is coming. */
    public void gather(LivingEntity author, SkillGesture gesture) {
        CTDNetworking.sendNear((ServerLevel) author.level(), author.position(), SEEN, new ArtGatherPayload(author.getId(), gesture.strike(), color));
    }

    /** @param served what is done the first time it reaches someone */
    public void unleash(LivingEntity author, int rank, Runnable served) {
        shape.unleash(new ArtCast(author, this, rank, served));
    }

    @Override
    public void begin(ServerPlayer caster, SkillGesture gesture, int rank) {
        gather(caster, gesture);
    }

    /** It serves later, when it reaches someone. */
    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        unleash(caster, rank, SkillCaster.of(caster).served());
        return false;
    }

    float damage(int rank) {
        return damage * (1 + growth * (rank - 1));
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        List<Fact> facts = new ArrayList<>();
        facts.add(Fact.of(KIND, "damage", damage(rank) / HEART, posture));
        facts.add(Fact.of(KIND, "range", shape.range()));
        facts.addAll(shape.facts());
        facts.add(Fact.of(KIND, "ward." + ward.getSerializedName()));
        return facts;
    }
}
