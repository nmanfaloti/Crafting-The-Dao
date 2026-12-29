package net.ctd.ctdmod.gametest;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.season.beast.BeastFight.Step;
import net.ctd.ctdmod.season.beast.DivineBeast.Mode;
import net.ctd.ctdmod.season.beast.TigerBlade;
import net.ctd.ctdmod.season.beast.TigerFight;
import net.ctd.ctdmod.season.beast.WhiteTiger;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The White Tiger: what is its own; what all the divine beasts share is in {@link AzureDragonGameTests}. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class WhiteTigerGameTests {
    private static final int LONG = 500;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static WhiteTiger tiger(FormationScene s) {
        return s.mob(CTDDivineBeasts.WHITE_TIGER.get(), new BlockPos(4, 6, -4));
    }

    private static float struck(WhiteTiger tiger, ServerPlayer p) {
        float before = tiger.getHealth();
        tiger.invulnerableTime = 0;
        tiger.hurt(p.damageSources().playerAttack(p), 40);
        return before - tiger.getHealth();
    }

    @GameTest(template = "empty")
    public static void itsSteelBlesses(GameTestHelper h) {
        FormationScene.play(h, "wtbless", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 6));
            WhiteTiger tiger = tiger(s);
            int before = p.getArmorValue();
            p.setItemInHand(InteractionHand.MAIN_HAND, CTDHerbs.MOON_DATURA.item().get().ofYears(HerbStage.ANCESTRAL.years()));
            tiger.interact(p, InteractionHand.MAIN_HAND);
            check(h, tiger.mode() == Mode.BLESSES && p.hasEffect(CTDMobEffects.WHITE_BLESSING), "it takes an ancestral herb of Metal");
            check(h, p.getArmorValue() == before + 8, "and gives a hide of steel");
            List<ItemEntity> left = s.level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), item -> item.getItem().is(CTDDivineBeasts.WHITE_ESSENCE.get()));
            check(h, left.size() == 1, "and its essence");
            left.forEach(ItemEntity::discard);
            tiger.discard();
        });
    }

    @GameTest(template = "empty")
    public static void itsOwnBladeBreaksItsArmour(GameTestHelper h) {
        FormationScene.play(h, "wtblade", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 9));
            WhiteTiger tiger = tiger(s);
            tiger.fight(p);
            float armoured = struck(tiger, p);
            check(h, armoured > 0, "it can be hurt");
            TigerFight fight = (TigerFight) tiger.fight();
            for (int i = 0; i < 6; i++) {
                fight.tick();
            }
            TigerBlade far = fight.plant(p.position().add(9, 0, 0));
            TigerBlade near = fight.plant(p.position().lerp(tiger.position(), 0.3).multiply(1, 0, 1).add(0, p.getY(), 0));
            fight.begin(Step.POUNCE, p);
            float health = p.getHealth();
            boolean wasLit = false;
            for (int i = 0; i < LONG && fight.step() == Step.POUNCE; i++) {
                fight.tick();
                wasLit |= near.isLit() && !far.isLit();
            }
            check(h, wasLit, "the blade in its way lights up, and no other");
            check(h, fight.step() == Step.STUNNED && !tiger.isArmoured(), "it breaks its armour on it");
            check(h, near.isRemoved() && !far.isRemoved() && p.getHealth() == health, "the blade shatters, and stops it before them");
            check(h, struck(tiger, p) > armoured * 3, "blows go through now");
            for (int i = 0; i < LONG && fight.step() == Step.STUNNED; i++) {
                fight.tick();
            }
            check(h, fight.step() == Step.WANDER && !tiger.isArmoured(), "it stands up without it");
            for (int i = 0; i < LONG && !tiger.isArmoured(); i++) {
                fight.tick();
                p.setHealth(p.getMaxHealth());
            }
            check(h, tiger.isArmoured(), "then it has it again");
            tiger.goAway();
            check(h, far.isRemoved(), "its blades go with it");
            tiger.discard();
        });
    }

    /** Plays an art against someone who stands still, or who steps aside when they see where it goes. */
    private static float artAgainst(FormationScene s, Step art, String who, boolean isQuick) {
        ServerPlayer p = s.player(who, FormationLevel.NOVICE, new BlockPos(4, 2, 7));
        WhiteTiger tiger = tiger(s);
        tiger.fight(p);
        TigerFight fight = (TigerFight) tiger.fight();
        fight.begin(art, p);
        float hurt = 0;
        boolean isAside = false;
        for (int i = 0; i < LONG && fight.step() == art; i++) {
            if (isQuick && !isAside && i > 25 && tiger.act() != WhiteTiger.Act.NONE) {
                p.setPos(p.position().add(5, 0, 0));
                isAside = true;
            }
            fight.tick();
            hurt += p.getMaxHealth() - p.getHealth();
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
        }
        hurt = isQuick && !isAside ? Float.NaN : hurt;
        tiger.goAway();
        tiger.discard();
        p.setPos(p.position().add(0, 60, 0));
        return hurt;
    }

    @GameTest(template = "empty")
    public static void itsClawsAndBladesHit(GameTestHelper h) {
        FormationScene.play(h, "wtart", s -> {
            for (Step art : List.of(Step.POUNCE, Step.CLAWS, Step.BLADES)) {
                check(h, artAgainst(s, art, art.name().toLowerCase(), false) > 0, art + " hits who does not move");
            }
            check(h, artAgainst(s, Step.POUNCE, "aside", true) == 0, "one can step out of the way of its leap");
        });
    }

    @GameTest(template = "empty")
    public static void itWalksAndLetsFruitRipen(GameTestHelper h) {
        FormationScene.play(h, "wtwalk", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 7));
            WhiteTiger tiger = tiger(s);
            BlockPos under = tiger.blockPosition();
            BlockPos bush = under.offset(3, -4, 1);
            BlockPos stem = under.offset(-3, -4, 1);
            s.level.setBlockAndUpdate(bush.below(), Blocks.GRASS_BLOCK.defaultBlockState());
            s.level.setBlockAndUpdate(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState());
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    s.level.setBlockAndUpdate(stem.offset(dx, -1, dz), Blocks.FARMLAND.defaultBlockState());
                }
            }
            s.level.setBlockAndUpdate(stem, Blocks.PUMPKIN_STEM.defaultBlockState());
            for (int i = 0; i < 40; i++) {
                tiger.passes();
            }
            BlockState berries = s.level.getBlockState(bush);
            check(h, berries.is(Blocks.SWEET_BERRY_BUSH) && berries.getValue(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE, "berries ripen");
            check(h, s.level.getBlockState(stem).is(Blocks.ATTACHED_PUMPKIN_STEM), "the stem bears its pumpkin");
            tiger.fight(p);
            for (int i = 0; i < 40; i++) {
                tiger.fight().tick();
            }
            Vec3 at = tiger.position();
            check(h, at.y < under.getY() - 2, "it came down to the ground: " + (at.y - under.getY()));
            for (BlockPos pos : BlockPos.betweenClosed(stem.offset(-2, -1, -2), bush.offset(2, 1, 2))) {
                s.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            tiger.goAway();
            tiger.discard();
        });
    }
}
