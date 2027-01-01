package net.ctd.ctdmod.skill.art;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.art.shape.AvenueShape;
import net.ctd.ctdmod.skill.art.shape.ConstellationShape;
import net.ctd.ctdmod.skill.art.shape.HighTideShape;
import net.ctd.ctdmod.skill.art.shape.MoonCutShape;
import net.ctd.ctdmod.skill.art.shape.PartedSeaShape;
import net.ctd.ctdmod.skill.art.shape.RainCutsShape;
import net.ctd.ctdmod.skill.art.shape.ReflectionShape;
import net.ctd.ctdmod.skill.art.shape.SheatheShape;
import net.ctd.ctdmod.skill.art.shape.NorthStarShape;
import net.ctd.ctdmod.skill.art.shape.RelayShape;
import net.ctd.ctdmod.skill.art.shape.SealShape;
import net.ctd.ctdmod.skill.art.shape.YuStepsShape;
import net.ctd.ctdmod.skill.art.shape.FivePhasesShape;
import net.ctd.ctdmod.skill.art.shape.HuntingThunderShape;
import net.ctd.ctdmod.skill.art.shape.BandsShape;
import net.ctd.ctdmod.skill.art.shape.SootShape;
import net.ctd.ctdmod.skill.art.shape.BlackSunShape;
import net.ctd.ctdmod.skill.art.shape.ThroneShape;
import net.ctd.ctdmod.skill.art.shape.LastLightShape;
import net.ctd.ctdmod.skill.art.shape.DemonStepsShape;
import net.ctd.ctdmod.skill.art.shape.EclipseShape;
import net.ctd.ctdmod.skill.art.shape.NineHellsShape;
import net.ctd.ctdmod.skill.art.shape.BlackHeartShape;
import net.ctd.ctdmod.skill.art.shape.BlackTrailShape;
import net.ctd.ctdmod.skill.art.shape.BellShape;
import net.ctd.ctdmod.skill.art.shape.BlastShape;
import net.ctd.ctdmod.skill.art.shape.BoardShape;
import net.ctd.ctdmod.skill.art.shape.CageShape;
import net.ctd.ctdmod.skill.art.shape.ChainShape;
import net.ctd.ctdmod.skill.art.shape.ChargeShape;
import net.ctd.ctdmod.skill.art.shape.ClosingShape;
import net.ctd.ctdmod.skill.art.shape.CoilShape;
import net.ctd.ctdmod.skill.art.shape.CrescentShape;
import net.ctd.ctdmod.skill.art.shape.CrossingShape;
import net.ctd.ctdmod.skill.art.shape.EddyShape;
import net.ctd.ctdmod.skill.art.shape.EdictShape;
import net.ctd.ctdmod.skill.art.shape.FieldShape;
import net.ctd.ctdmod.skill.art.shape.GivenBackShape;
import net.ctd.ctdmod.skill.art.shape.GrateShape;
import net.ctd.ctdmod.skill.art.shape.HailShape;
import net.ctd.ctdmod.skill.art.shape.LanternsShape;
import net.ctd.ctdmod.skill.art.shape.LineShape;
import net.ctd.ctdmod.skill.art.shape.NeedleRingShape;
import net.ctd.ctdmod.skill.art.shape.NestShape;
import net.ctd.ctdmod.skill.art.shape.PalmsShape;
import net.ctd.ctdmod.skill.art.shape.PlantedShape;
import net.ctd.ctdmod.skill.art.shape.PrinciplesShape;
import net.ctd.ctdmod.skill.art.shape.PrintShape;
import net.ctd.ctdmod.skill.art.shape.RankShape;
import net.ctd.ctdmod.skill.art.shape.RollerShape;
import net.ctd.ctdmod.skill.art.shape.SkySpearShape;
import net.ctd.ctdmod.skill.art.shape.SparedShape;
import net.ctd.ctdmod.skill.art.shape.StationsShape;
import net.ctd.ctdmod.skill.art.shape.SpiderShape;
import net.ctd.ctdmod.skill.art.shape.SwoopShape;
import net.ctd.ctdmod.skill.art.shape.SwordsShape;
import net.ctd.ctdmod.skill.art.shape.TideShape;
import net.ctd.ctdmod.skill.art.shape.ThreadShape;
import net.ctd.ctdmod.skill.art.shape.WaveShape;
import net.ctd.ctdmod.skill.art.shape.WebShape;
import net.ctd.ctdmod.skill.art.shape.WeightShape;
import net.ctd.ctdmod.skill.art.shape.WheelShape;
import net.ctd.ctdmod.skill.art.shape.WhirlShape;

/** The form that the Qi of a {@link QiArt} takes in the world. It is told in the data of the art, and a new one only has to be added to {@link #KINDS}. */
public interface ArtShape {
    Map<String, MapCodec<? extends ArtShape>> KINDS = Map.ofEntries(
            Map.entry(CrescentShape.KIND, CrescentShape.CODEC),
            Map.entry(SootShape.KIND, SootShape.CODEC),
            Map.entry(BlackSunShape.KIND, BlackSunShape.CODEC),
            Map.entry(ThroneShape.KIND, ThroneShape.CODEC),
            Map.entry(LastLightShape.KIND, LastLightShape.CODEC),
            Map.entry(DemonStepsShape.KIND, DemonStepsShape.CODEC),
            Map.entry(EclipseShape.KIND, EclipseShape.CODEC),
            Map.entry(NineHellsShape.KIND, NineHellsShape.CODEC),
            Map.entry(BlackHeartShape.KIND, BlackHeartShape.CODEC),
            Map.entry(BlackTrailShape.KIND, BlackTrailShape.CODEC),
            Map.entry(BellShape.KIND, BellShape.CODEC),
            Map.entry(BlastShape.KIND, BlastShape.CODEC),
            Map.entry(LineShape.KIND, LineShape.CODEC),
            Map.entry(PalmsShape.KIND, PalmsShape.CODEC),
            Map.entry(PrintShape.KIND, PrintShape.CODEC),
            Map.entry(RollerShape.KIND, RollerShape.CODEC),
            Map.entry(WaveShape.KIND, WaveShape.CODEC),
            Map.entry(FieldShape.KIND, FieldShape.CODEC),
            Map.entry(CageShape.KIND, CageShape.CODEC),
            Map.entry(ChainShape.KIND, ChainShape.CODEC),
            Map.entry(CrossingShape.KIND, CrossingShape.CODEC),
            Map.entry(WheelShape.KIND, WheelShape.CODEC),
            Map.entry(GrateShape.KIND, GrateShape.CODEC),
            Map.entry(ClosingShape.KIND, ClosingShape.CODEC),
            Map.entry(ThreadShape.KIND, ThreadShape.CODEC),
            Map.entry(EddyShape.KIND, EddyShape.CODEC),
            Map.entry(PrinciplesShape.KIND, PrinciplesShape.CODEC),
            Map.entry(BoardShape.KIND, BoardShape.CODEC),
            Map.entry(SparedShape.KIND, SparedShape.CODEC),
            Map.entry(GivenBackShape.KIND, GivenBackShape.CODEC),
            Map.entry(PlantedShape.KIND, PlantedShape.CODEC),
            Map.entry(StationsShape.KIND, StationsShape.CODEC),
            Map.entry(RankShape.KIND, RankShape.CODEC),
            Map.entry(CoilShape.KIND, CoilShape.CODEC),
            Map.entry(BandsShape.KIND, BandsShape.CODEC),
            Map.entry(ChargeShape.KIND, ChargeShape.CODEC),
            Map.entry(NestShape.KIND, NestShape.CODEC),
            Map.entry(NeedleRingShape.KIND, NeedleRingShape.CODEC),
            Map.entry(WebShape.KIND, WebShape.CODEC),
            Map.entry(HailShape.KIND, HailShape.CODEC),
            Map.entry(LanternsShape.KIND, LanternsShape.CODEC),
            Map.entry(WhirlShape.KIND, WhirlShape.CODEC),
            Map.entry(SkySpearShape.KIND, SkySpearShape.CODEC),
            Map.entry(SwoopShape.KIND, SwoopShape.CODEC),
            Map.entry(TideShape.KIND, TideShape.CODEC),
            Map.entry(SpiderShape.KIND, SpiderShape.CODEC),
            Map.entry(RelayShape.KIND, RelayShape.CODEC),
            Map.entry(ConstellationShape.KIND, ConstellationShape.CODEC),
            Map.entry(SealShape.KIND, SealShape.CODEC),
            Map.entry(YuStepsShape.KIND, YuStepsShape.CODEC),
            Map.entry(FivePhasesShape.KIND, FivePhasesShape.CODEC),
            Map.entry(HuntingThunderShape.KIND, HuntingThunderShape.CODEC),
            Map.entry(NorthStarShape.KIND, NorthStarShape.CODEC),
            Map.entry(SwordsShape.KIND, SwordsShape.CODEC),
            Map.entry(WeightShape.KIND, WeightShape.CODEC),
            Map.entry(EdictShape.KIND, EdictShape.CODEC),
            Map.entry(AvenueShape.KIND, AvenueShape.CODEC),
            Map.entry(HighTideShape.KIND, HighTideShape.CODEC),
            Map.entry(MoonCutShape.KIND, MoonCutShape.CODEC),
            Map.entry(PartedSeaShape.KIND, PartedSeaShape.CODEC),
            Map.entry(RainCutsShape.KIND, RainCutsShape.CODEC),
            Map.entry(ReflectionShape.KIND, ReflectionShape.CODEC),
            Map.entry(SheatheShape.KIND, SheatheShape.CODEC));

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

    /** Whether it is meant for an enemy who is upon its author, rather than for one who is away. */
    default boolean isForNear() {
        return false;
    }
}
