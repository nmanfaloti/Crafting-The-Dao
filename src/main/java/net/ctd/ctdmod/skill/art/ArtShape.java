package net.ctd.ctdmod.skill.art;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.art.shape.BlastShape;
import net.ctd.ctdmod.skill.art.shape.CageShape;
import net.ctd.ctdmod.skill.art.shape.ChainShape;
import net.ctd.ctdmod.skill.art.shape.CrescentShape;
import net.ctd.ctdmod.skill.art.shape.FieldShape;
import net.ctd.ctdmod.skill.art.shape.LineShape;
import net.ctd.ctdmod.skill.art.shape.RollerShape;
import net.ctd.ctdmod.skill.art.shape.WaveShape;

/** The form that the Qi of a {@link QiArt} takes in the world. It is told in the data of the art, and a new one only has to be added to {@link #KINDS}. */
public interface ArtShape {
    Map<String, MapCodec<? extends ArtShape>> KINDS = Map.of(
            CrescentShape.KIND, CrescentShape.CODEC,
            BlastShape.KIND, BlastShape.CODEC,
            LineShape.KIND, LineShape.CODEC,
            RollerShape.KIND, RollerShape.CODEC,
            WaveShape.KIND, WaveShape.CODEC,
            FieldShape.KIND, FieldShape.CODEC,
            CageShape.KIND, CageShape.CODEC,
            ChainShape.KIND, ChainShape.CODEC);

    /** Lazy: one of them is made of others. */
    Codec<ArtShape> CODEC = Codec.lazyInitialized(() -> Codec.STRING.comapFlatMap(kind -> KINDS.containsKey(kind) ? DataResult.success(kind) : DataResult.error(() -> "Unknown shape: " + kind), kind -> kind)
            .dispatch("kind", ArtShape::kind, KINDS::get));

    String kind();

    /** How far it reaches, in blocks. */
    float range();

    /** On the server only: it leaves its author, and goes on by itself. */
    void unleash(ArtCast cast);

    /** What a player should know of it. */
    List<SkillEffect.Fact> facts();
}
