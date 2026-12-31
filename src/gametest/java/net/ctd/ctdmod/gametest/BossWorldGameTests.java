package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.CombatGameTests.player;
import static net.ctd.ctdmod.gametest.SectArtScoreGameTests.author;
import static net.ctd.ctdmod.gametest.SectArtScoreGameTests.head;

import java.util.List;
import java.util.function.Consumer;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.boss.LeaderFight;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.combat.foe.boss.world.Passage;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Their own world: everyone goes there together, and everyone comes back with all they had. Each test is alone: the others would be taken too. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class BossWorldGameTests {
    /** Ticks of a fight that is enough for all of them to be there. */
    private static final int GONE = 60;

    /** The fight goes on until they are in the other world, then with their opponent there. */
    private static void pass(GameTestHelper h, WanderingCultivator one, ServerPlayer p, Consumer<WanderingCultivator> then) {
        TestLevels.open(h.getLevel().getServer(), one.leads().orElseThrow().rules().world().orElseThrow().dimension());
        one.setHealth(0.6f * one.getMaxHealth());
        LeaderFight before = one.leads().orElseThrow();
        for (int i = 0; i < GONE && !one.isRemoved(); i++) {
            one.tick();
        }
        check(h, one.isRemoved() && BossWorld.is(p.level()), "they left together");
        check(h, before.watchers().isEmpty(), "the bar of the fight they left is gone: " + before.watchers().size());
        p.hasChangedDimension();                                             // what their game answers once it is there
        meet(h, p, then);
    }

    /** The game reads who is in a place it has just loaded by itself, and nobody is seen there until it has. */
    private static void meet(GameTestHelper h, ServerPlayer p, Consumer<WanderingCultivator> then) {
        h.runAfterDelay(1, () -> {
            List<WanderingCultivator> there = p.serverLevel().getEntitiesOfClass(WanderingCultivator.class, p.getBoundingBox().inflate(40), other -> other.exile().isPresent());
            if (there.isEmpty()) {
                meet(h, p, then);
                return;
            }
            check(h, there.size() == 1, "one opponent there, not " + there.size());
            then.accept(there.getFirst());
        });
    }

    /** Whoever fights them. Those that other tests left behind would come too. */
    private static ServerPlayer only(GameTestHelper h) {
        List.copyOf(h.getLevel().players()).forEach(Entity::discard);
        return author(h, 1.5);
    }

    /** As if the time of a player went by. */
    private static void live(ServerPlayer p, int ticks) {
        for (int i = 0; i < ticks; i++) {
            p.tickCount++;
            EventHooks.firePlayerTickPost(p);
        }
    }

    @GameTest(template = "empty", batch = "boss_world_1", timeoutTicks = 6000)
    public static void theFightGoesOnInTheirWorldAndEveryoneComesBack(GameTestHelper h) {
        ServerPlayer p = only(h);
        Vec3 before = p.position();
        pass(h, head(h), p, lord -> {
            ServerLevel there = p.serverLevel();
            check(h, lord.getHealth() == 0.6f * lord.getMaxHealth() && lord.getMaxHealth() == 400, "as hurt as before: " + lord.getHealth());
            check(h, !there.getBlockState(p.blockPosition().below()).isAir() && there.getBlockState(p.blockPosition()).getCollisionShape(there, p.blockPosition()).isEmpty(), "on the ground");
            lord.tick();
            check(h, lord.phase() == 1 && lord.leads().orElseThrow().isUntouched(), "the second phase, after a moment: " + lord.phase());
            check(h, lord.getTarget() == p, "against the same one: " + lord.getTarget());
            // nobody leaves it on foot
            BlockPos middle = lord.exile().orElseThrow().middle().y > 0 ? BlockPos.containing(lord.exile().orElseThrow().middle()) : BlockPos.ZERO;
            for (int degrees = 0; degrees < 360; degrees += 3) {
                boolean closed = false;
                for (double far = 24; far < 29 && !closed; far += 0.25) {
                    BlockPos at = middle.offset((int) Math.floor(Math.cos(Math.toRadians(degrees)) * far), 1, (int) Math.floor(Math.sin(Math.toRadians(degrees)) * far));
                    closed = !there.getBlockState(at).getCollisionShape(there, at).isEmpty();
                }
                check(h, closed, "open at " + degrees + " degrees");
            }
            live(p, 200);
            check(h, BossWorld.is(p.level()), "they stay as long as they fight");
            lord.kill();
            live(p, 100);
            check(h, p.level() == h.getLevel() && p.position().distanceTo(before) < 0.01, "back where they were: " + p.position().subtract(before));
            check(h, !p.hasData(CTDAttachments.BOSS_WORLD_VISIT), "and it is over");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_2", timeoutTicks = 6000)
    public static void whatTheDeadLeaveIsWhereTheFightBegan(GameTestHelper h) {
        ServerPlayer p = only(h);
        Vec3 before = p.position();
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Items.NETHER_STAR, 3));
        pass(h, head(h), p, lord -> {
            ServerLevel there = p.serverLevel();
            p.kill();
            check(h, p.isDeadOrDying(), "they die");
            check(h, there.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).isEmpty(), "nothing is left there");
            check(h, h.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(before, 6, 6, 6)).stream().filter(left -> left.getItem().is(Items.NETHER_STAR)).mapToInt(left -> left.getItem().getCount()).sum() == 3, "all is where the fight began");
            // without anyone, they go home and are whole again
            for (int i = 0; i < 100 && !lord.isRemoved(); i++) {
                lord.tick();
            }
            check(h, lord.isRemoved(), "they do not stay alone");
            List<WanderingCultivator> back = h.getLevel().getEntitiesOfClass(WanderingCultivator.class, AABB.ofSize(before, 20, 10, 20), one -> one.leads().isPresent() || one.member().filter(place -> place.rank().equals("leader")).isPresent());
            check(h, back.size() == 1 && back.getFirst().getHealth() == 400 && back.getFirst().exile().isEmpty(), "whole again where they were");
            back.forEach(Entity::discard);
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_3", timeoutTicks = 6000)
    public static void whoeverLeavesTheGameIsBackHome(GameTestHelper h) {
        ServerPlayer p = only(h);
        Vec3 before = p.position();
        pass(h, head(h), p, lord -> {
            Passage.welcome(p);
            check(h, p.level() == h.getLevel() && p.position().distanceTo(before) < 0.01 && !p.hasData(CTDAttachments.BOSS_WORLD_VISIT), "back where they were");
            lord.discard();
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_4", timeoutTicks = 6000)
    public static void nothingBreaksThere(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h), p, lord -> {
            BlockPos under = p.blockPosition().below();
            p.gameMode.destroyBlock(under);
            check(h, !p.serverLevel().getBlockState(under).isAir() && NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(p.serverLevel(), under, p.serverLevel().getBlockState(under), p)).isCanceled(), "a player breaks nothing");
            ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
            p.setItemInHand(InteractionHand.MAIN_HAND, bucket);
            check(h, NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND)).isCanceled(), "nor pours anything");
            ServerPlayer q = player(h, 4.5, 6.5, 0, GameType.SURVIVAL);
            check(h, !BossWorld.is(q.level()), "and nobody comes later");
            lord.discard();
            p.discard();
            q.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_5", timeoutTicks = 6000)
    public static void whatGrewThereIsGoneForTheNextFight(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h), p, lord -> {
            ServerLevel there = p.serverLevel();
            BlockPos here = BlockPos.containing(lord.exile().orElseThrow().middle());
            // the next one takes the first place that is free: this one, or that of an earlier test
            List<BlockPos> built = List.of(here, new BlockPos(0, here.getY(), 0));
            built.forEach(middle -> there.setBlockAndUpdate(middle.offset(4, 1, 4), Blocks.OAK_LOG.defaultBlockState()));
            lord.discard();
            live(p, 100);
            check(h, p.level() == h.getLevel(), "the first fight is over");
            pass(h, head(h), p, next -> {
                BlockPos middle = BlockPos.containing(next.exile().orElseThrow().middle());
                BlockPos grown = middle.offset(4, 1, 4);
                check(h, built.contains(middle), "at a place where someone fought: " + middle);
                check(h, there.getBlockState(grown).isAir() && !there.getBlockState(grown.below(2)).isAir(), "only what does not belong there is gone: " + there.getBlockState(grown));
                next.discard();
                live(p, 100);
                p.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "boss_world_6", timeoutTicks = 6000)
    public static void theHeadOfThePengHidesInTheForest(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "peng"), p, lord -> {
            ServerLevel there = p.serverLevel();
            BlockPos middle = BlockPos.containing(lord.exile().orElseThrow().middle());
            check(h, there.dimension().location().getPath().equals("bamboo_grove"), "in their own world: " + there.dimension().location());
            int stalks = 0;
            for (int degrees = 0; degrees < 360; degrees++) {
                double x = Math.cos(Math.toRadians(degrees)), z = Math.sin(Math.toRadians(degrees));
                boolean closed = false;
                for (double far = 24; far < 29 && !closed; far += 0.25) {
                    BlockPos at = middle.offset((int) Math.floor(x * far), 1, (int) Math.floor(z * far));
                    closed = !there.getBlockState(at).getCollisionShape(there, at).isEmpty();
                }
                check(h, closed, "open at " + degrees + " degrees");
                for (int far = 28; far < 45; far++) {
                    if (there.getBlockState(middle.offset((int) (x * far), 2, (int) (z * far))).is(Blocks.BAMBOO)) {
                        stalks++;
                        break;
                    }
                }
            }
            check(h, stalks == 360, "bamboo on all sides: " + stalks);
            // all they are asked is to last until the hunt begins
            p.setInvulnerable(true);
            Fighter fighter = Fighter.of(lord);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying() && fighter.boon() != null && fighter.boon().isAway(), "nobody sees them: " + waited);
            int hidden = 0;
            while (lord.leads().orElseThrow().isTrying() && hidden++ < 400) {
                lord.tick();
            }
            check(h, hidden > 150 && hidden < 260, "for a while: " + hidden);
            check(h, (fighter.boon() == null || !fighter.boon().isAway()) && fighter.isBroken(), "then they are there again, out of breath");
            lord.discard();
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_7", timeoutTicks = 6000)
    public static void theHeadOfShaolinRisesOverHisCourt(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "shaolin"), p, lord -> {
            BlockPos middle = BlockPos.containing(lord.exile().orElseThrow().middle());
            ShaolinLeaderGameTests.theCourtIsClosed(h, p.serverLevel(), middle);
            // all they are asked is to last until he rises
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "he rises: " + waited);
            int lasted = 0;
            double highest = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                lord.tick();
                highest = Math.max(highest, lord.getY() - middle.getY());
            }
            check(h, highest > 2 && lasted > 150 && lasted < 260, "over the court, for a while: " + highest + " " + lasted);
            lord.discard();
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_8", timeoutTicks = 6000)
    public static void theHeadOfWudangTurnsTheLakeOver(GameTestHelper h) {
        ServerPlayer p = only(h);
        Vec3 before = p.position();
        pass(h, head(h, "wudang"), p, lord -> {
            WudangLeaderGameTests.theLakeIsClosed(h, p.serverLevel(), BlockPos.containing(lord.exile().orElseThrow().middle()));
            // all they are asked is to last until he rises
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "he rises: " + waited);
            int lasted = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                check(h, lord.leads().orElseThrow().isUntouched(), "nothing hurts him meanwhile");
                lord.tick();
            }
            check(h, lasted > 200 && lasted < 280, "for a while: " + lasted);
            check(h, Fighter.of(lord).isBroken(), "then he is out of breath");
            p.setInvulnerable(false);
            lord.kill();
            live(p, 100);
            check(h, p.level() == h.getLevel() && p.position().distanceTo(before) < 0.01, "back where they were: " + p.position().subtract(before));
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_9", timeoutTicks = 6000)
    public static void theGeneralOfTheYangRisesOverHisField(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "yang"), p, lord -> {
            BlockPos middle = BlockPos.containing(lord.exile().orElseThrow().middle());
            YangLeaderGameTests.theFieldIsClosed(h, p.serverLevel(), middle);
            // all they are asked is to last until he rises
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "he rises: " + waited);
            int lasted = 0;
            double highest = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                lord.tick();
                highest = Math.max(highest, lord.getY() - middle.getY());
            }
            check(h, highest > 2 && lasted > 150 && lasted < 260, "over the field, for a while: " + highest + " " + lasted);
            lord.discard();
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_10", timeoutTicks = 6000)
    public static void theTideOfTheTangRises(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "tang"), p, lord -> {
            TangLeaderGameTests.theGardenIsClosed(h, p.serverLevel(), BlockPos.containing(lord.exile().orElseThrow().middle()));
            // all they are asked is to last until the tide has gone
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "it rises: " + waited);
            int lasted = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                lord.tick();
            }
            check(h, lasted > 150 && lasted < 330 && Fighter.of(lord).isBroken(), "for a while, then she is out of breath: " + lasted);
            lord.discard();
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_11", timeoutTicks = 6000)
    public static void theSkyOfTheTaoistsTurns(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "taoistes"), p, lord -> {
            TaoistLeaderGameTests.theTerraceIsClosed(h, p.serverLevel(), BlockPos.containing(lord.exile().orElseThrow().middle()));
            // all they are asked is to last until the sky stands still
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "it turns: " + waited);
            int lasted = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                lord.tick();
            }
            check(h, lasted > 150 && lasted < 330 && Fighter.of(lord).isBroken(), "for a while, then they are out of breath: " + lasted);
            lord.discard();
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss_world_12", timeoutTicks = 6000)
    public static void theTowersOfTheNamgungFall(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "namgung"), p, lord -> {
            NamgungLeaderGameTests.theCourtIsClosed(h, p.serverLevel(), BlockPos.containing(lord.exile().orElseThrow().middle()));
            // all they are asked is to last until the towers have fallen
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "they fall: " + waited);
            int lasted = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                lord.tick();
            }
            check(h, lasted > 110 && lasted < 330 && Fighter.of(lord).isBroken(), "for a while, then they are out of breath: " + lasted);
            lord.discard();
            p.discard();
            h.succeed();
        });
    }


    @GameTest(template = "empty", batch = "boss_world_13", timeoutTicks = 6000)
    public static void theTideOfDongyingGoesDown(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "dongying"), p, lord -> {
            DongyingLeaderGameTests.theShoalIsClosed(h, p.serverLevel(), BlockPos.containing(lord.exile().orElseThrow().middle()));
            // all they are asked is to last until the tide is gone
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "it comes up: " + waited);
            int lasted = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                lord.tick();
            }
            check(h, lasted > 150 && lasted < 360 && Fighter.of(lord).isBroken(), "for a while, then they are out of breath: " + lasted);
            lord.discard();
            p.discard();
            h.succeed();
        });
    }


    @GameTest(template = "empty", batch = "boss_world_14", timeoutTicks = 6000)
    public static void theLastLightOfTheDemonCloses(GameTestHelper h) {
        ServerPlayer p = only(h);
        pass(h, head(h, "demon_celeste"), p, lord -> {
            DemonLeaderGameTests.theBlackCourtIsClosed(h, p.serverLevel(), BlockPos.containing(lord.exile().orElseThrow().middle()));
            // all they are asked is to last until the light is back
            p.setInvulnerable(true);
            int waited = 0;
            while (!lord.leads().orElseThrow().isTrying() && waited++ < 1000) {
                lord.tick();
            }
            check(h, lord.leads().orElseThrow().isTrying(), "it closes: " + waited);
            int lasted = 0;
            while (lord.leads().orElseThrow().isTrying() && lasted++ < 400) {
                lord.tick();
            }
            check(h, lasted > 150 && lasted < 420 && Fighter.of(lord).isBroken(), "for a while, then they are out of breath: " + lasted);
            lord.discard();
            p.discard();
            h.succeed();
        });
    }
}
