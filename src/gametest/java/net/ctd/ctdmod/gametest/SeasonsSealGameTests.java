package net.ctd.ctdmod.gametest;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.Seasons;
import net.ctd.ctdmod.season.SkyCalendar;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.seal.SealSpirit;
import net.ctd.ctdmod.season.seal.SealState;
import net.ctd.ctdmod.season.seal.SeasonsSealItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Seal of the Four Seasons: how it is made, what each beast does, and the season it brings. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class SeasonsSealGameTests {
    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static ItemStack seal(ServerPlayer p, DivineKind kind) {
        ItemStack seal = CTDDivineBeasts.SEASONS_SEAL.stack(1);
        seal.set(CTDDataComponents.SEAL, new SealState(kind.ordinal(), SealState.NEW.called()));
        p.setItemInHand(InteractionHand.MAIN_HAND, seal);
        return seal;
    }

    private static List<SealSpirit> spirits(FormationScene s, Entity near) {
        return s.level.getEntitiesOfClass(SealSpirit.class, near.getBoundingBox().inflate(40));
    }

    private static SealSpirit call(GameTestHelper h, FormationScene s, ServerPlayer p, DivineKind kind) {
        check(h, SeasonsSealItem.call(p, seal(p, kind)), "it comes");
        List<SealSpirit> all = spirits(s, p);
        check(h, all.size() == 1 && all.getFirst().kind() == kind, "one spirit, of its kind");
        return all.getFirst();
    }

    private static void run(SealSpirit spirit, int ticks) {
        for (int i = 0; i < ticks && !spirit.isRemoved(); i++) {
            spirit.tickCount++;
            spirit.tick();
        }
    }

    @GameTest(template = "empty", timeoutTicks = 400, skyAccess = true, batch = "seasons_seal")
    public static void fourEssencesBecomeOne(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos floor = h.absolutePos(new BlockPos(1, 1, 1));
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        Vec3 at = Vec3.atBottomCenterOf(floor.above());
        for (DivineKind kind : DivineKind.values()) {
            ItemEntity essence = new ItemEntity(level, at.x + 0.4 * kind.ordinal(), at.y, at.z, CTDDivineBeasts.essence(kind).stack(kind == DivineKind.WHITE_TIGER ? 2 : 1), 0, 0, 0);
            level.addFreshEntity(essence);
        }
        AABB near = AABB.ofSize(at, 12, 12, 12);
        h.runAfterDelay(60, () -> check(h, level.getEntitiesOfClass(ItemEntity.class, near, item -> item.getItem().getItem() instanceof SeasonsSealItem).isEmpty(), "it takes time"));
        h.succeedWhen(() -> {
            List<ItemEntity> left = level.getEntitiesOfClass(ItemEntity.class, near, ItemEntity::isAlive);
            check(h, left.stream().anyMatch(item -> item.getItem().getItem() instanceof SeasonsSealItem), "the seal is not there yet");
            check(h, left.size() == 2 && left.stream().anyMatch(item -> item.getItem().is(CTDDivineBeasts.WHITE_ESSENCE.get()) && item.getItem().getCount() == 1), "one of each is used, not more");
            left.forEach(ItemEntity::discard);
        });
    }

    @GameTest(template = "empty")
    public static void theDragonHealsAndHolds(GameTestHelper h) {
        FormationScene.play(h, "sealdragon", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            Zombie zombie = s.mob(EntityType.ZOMBIE, new BlockPos(7, 2, 4));
            p.setHealth(4);
            SealSpirit spirit = call(h, s, p, DivineKind.AZURE_DRAGON);
            run(spirit, 100);
            check(h, p.getHealth() > 10, "it heals: " + p.getHealth());
            check(h, zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it holds foes only");
            run(spirit, 200);
            check(h, spirit.isRemoved(), "then it goes");
        });
    }

    @GameTest(template = "empty")
    public static void theBirdCarries(GameTestHelper h) {
        FormationScene.play(h, "sealbird", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            p.setXRot(-30);
            Vec3 from = p.position();
            SealSpirit spirit = call(h, s, p, DivineKind.VERMILION_BIRD);
            check(h, p.getVehicle() == spirit, "one rides it");
            run(spirit, 40);
            check(h, spirit.position().distanceTo(from) > 15 && spirit.getY() > from.y + 5, "it goes where one looks: " + spirit.position().subtract(from));
            p.stopRiding();
            run(spirit, 1);
            check(h, spirit.isRemoved() && p.hasEffect(MobEffects.SLOW_FALLING), "one lands softly");
        });
    }

    @GameTest(template = "empty")
    public static void theTigerCutsOnce(GameTestHelper h) {
        FormationScene.play(h, "sealtiger", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 0));
            p.setYRot(0);
            Zombie zombie = s.mob(EntityType.ZOMBIE, new BlockPos(4, 2, 6));
            var cow = s.mob(EntityType.COW, new BlockPos(5, 2, 4));
            SealSpirit spirit = call(h, s, p, DivineKind.WHITE_TIGER);
            run(spirit, 30);
            check(h, spirit.isRemoved(), "it is gone");
            check(h, zombie.getHealth() <= 8 && zombie.getHealth() > 0, "one blow: " + zombie.getHealth());
            check(h, cow.getHealth() == cow.getMaxHealth() && p.getHealth() == p.getMaxHealth(), "cattle is spared");
        });
    }

    @GameTest(template = "empty")
    public static void theTortoiseGuards(GameTestHelper h) {
        FormationScene.play(h, "sealtortoise", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            Zombie zombie = s.mob(EntityType.ZOMBIE, new BlockPos(6, 2, 4));
            p.hurt(p.damageSources().mobAttack(zombie), 5);
            float bare = p.getMaxHealth() - p.getHealth();
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            SealSpirit spirit = call(h, s, p, DivineKind.BLACK_TORTOISE);
            p.hurt(p.damageSources().mobAttack(zombie), 5);
            float guarded = p.getMaxHealth() - p.getHealth();
            check(h, bare > 0 && guarded < bare / 2, "blows are weaker: " + guarded + " for " + bare);
            Arrow theirs = new Arrow(s.level, zombie, new ItemStack(Items.ARROW), null);
            Arrow mine = new Arrow(s.level, p, new ItemStack(Items.ARROW), null);
            for (Arrow arrow : List.of(theirs, mine)) {
                arrow.setPos(p.position().add(3, 1, 0));
                arrow.setDeltaMovement(-1, 0, 0);
                s.level.addFreshEntity(arrow);
            }
            zombie.setDeltaMovement(Vec3.ZERO);
            run(spirit, 2);
            check(h, theirs.isRemoved() && !mine.isRemoved(), "their arrows stop, mine do not");
            mine.discard();
            check(h, zombie.getDeltaMovement().x > 0.3, "they are pushed out");
            spirit.discard();
        });
    }

    @GameTest(template = "empty")
    public static void eachBeastRests(GameTestHelper h) {
        FormationScene.play(h, "sealrests", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            ItemStack seal = seal(p, DivineKind.BLACK_TORTOISE);
            check(h, SeasonsSealItem.call(p, seal) && !SeasonsSealItem.call(p, seal), "only once");
            p.setShiftKeyDown(true);
            seal.use(s.level, p, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            check(h, SeasonsSealItem.state(seal).kind() == DivineKind.AZURE_DRAGON, "crouched, one turns it");
            check(h, SeasonsSealItem.call(p, seal), "the others are ready");
            spirits(s, p).forEach(Entity::discard);
            s.ticks(1200);
            check(h, SeasonsSealItem.state(seal).rest(DivineKind.BLACK_TORTOISE, s.level.getGameTime()) == 0, "it comes back");
        });
    }

    @GameTest(template = "empty")
    public static void aSeasonIsTurnedOnce(GameTestHelper h) {
        FormationScene.play(h, "sealseason", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            SkyCalendar before = Seasons.calendar(s.level);
            try {
                Seasons.set(s.level, Season.SPRING);
                check(h, !SeasonsSealItem.turn(p, DivineKind.AZURE_DRAGON), "it is spring already");
                check(h, SeasonsSealItem.turn(p, DivineKind.BLACK_TORTOISE) && Seasons.season(s.level).orElseThrow() == Season.WINTER, "winter comes");
                check(h, !SeasonsSealItem.turn(p, DivineKind.VERMILION_BIRD) && Seasons.season(s.level).orElseThrow() == Season.WINTER, "no other this winter");
            } finally {
                Seasons.set(s.level, Season.SPRING);
                Seasons.set(s.level.getServer(), before);
            }
        });
    }

    @GameTest(template = "empty")
    public static void itStaysWithTheDead(GameTestHelper h) {
        FormationScene.play(h, "sealdeath", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            p.getInventory().clearContent();
            seal(p, DivineKind.WHITE_TIGER);
            p.getInventory().add(new ItemStack(Items.DIRT));
            p.kill();
            List<ItemEntity> left = s.level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8));
            check(h, left.stream().noneMatch(item -> item.getItem().getItem() instanceof SeasonsSealItem), "it does not fall");
            check(h, left.stream().anyMatch(item -> item.getItem().is(Items.DIRT)), "the rest does");
            left.forEach(ItemEntity::discard);
            ServerPlayer back = s.level.getServer().getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
            boolean isBack = back.getInventory().hasAnyMatching(stack -> stack.getItem() instanceof SeasonsSealItem && SeasonsSealItem.state(stack).kind() == DivineKind.WHITE_TIGER);
            s.level.getServer().getPlayerList().remove(back);
            check(h, isBack, "it comes back with them");
        });
    }
}
