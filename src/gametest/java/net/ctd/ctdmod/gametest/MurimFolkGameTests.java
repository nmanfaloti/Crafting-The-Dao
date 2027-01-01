package net.ctd.ctdmod.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDFurniture;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.MurimVillageStructure;
import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Resident;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.ctd.ctdmod.village.murim.folk.Slot;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.ctd.ctdmod.village.murim.plan.VillageBuilding;
import net.ctd.ctdmod.village.murim.plan.VillagePlan;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Placed;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.ctd.ctdmod.village.murim.post.Pursuit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The people of the villages of the murim: see docs/specs/villages-de-sectes.md. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class MurimFolkGameTests {
    private static final List<String> TRADES = List.of("none", "nitwit", "farmer", "fisherman", "shepherd", "fletcher", "butcher", "leatherworker", "mason", "armorer", "toolsmith", "weaponsmith", "librarian",
            "cartographer", "cleric", "alchemist", "herbalist", "child");
    private static final Set<String> WATCHES = Set.of("guard", "patrol");

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name);
    }

    private static void check(GameTestHelper h, boolean isRight, String otherwise) {
        if (!isRight) {
            h.fail(otherwise);
        }
    }

    /** A dojo and a house, alone in the sky, that remember who lives there. */
    record Hamlet(Village village, List<StructurePiece> pieces, BoundingBox box, ServerLevel level) {
        private static final int AROUND = 7;
        /** Its land is there by then. */
        private static final int READY = 20;

        /** @param then in turn, each so many ticks after the one before */
        static void build(GameTestHelper h, Consumer<Hamlet> then) {
            build(h, at -> List.of(placed("dojo", 1, at), placed("small", 0, at.south(40))), then);
        }

        /** @param houses from the place of the first one */
        static void build(GameTestHelper h, Function<BlockPos, List<Placed>> houses, Consumer<Hamlet> then) {
            force(h.getLevel(), h.absolutePos(BlockPos.ZERO), true);
            Agenda.open(h);
            after(h, READY, () -> {
                // Those other tests left there would count as its visitors, or as its enemies
                var players = h.getLevel().getServer().getPlayerList();
                List.copyOf(players.getPlayers()).forEach(players::remove);
                h.getLevel().getEntitiesOfClass(Mob.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(16 * AROUND, 400, 16 * AROUND)).forEach(Entity::discard);
                then.accept(build(h, houses));
            });
        }

        private static Hamlet build(GameTestHelper h, Function<BlockPos, List<Placed>> choice) {
            ServerLevel level = h.getLevel();
            BlockPos at = h.absolutePos(BlockPos.ZERO).above(180);
            var chunks = level.getChunkSource();
            var context = new Structure.GenerationContext(level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState(), level.getStructureManager(), 7, new ChunkPos(at), level, biome -> true);
            var made = new MurimVillageStructure(new Structure.StructureSettings(HolderSet.<Biome>direct(List.<Holder<Biome>>of())), ResourceKey.create(CTDRegistries.VILLAGE_STYLE, id("temperate")),
                    ResourceKey.create(CTDRegistries.VILLAGE_SIZE, id("small")));
            List<Placed> houses = choice.apply(at);
            List<StructurePiece> pieces = made.pieces(context, new MurimVillageStructure.Site(at, new VillagePlan(houses, Map.of(), List.of(), at, at), Optional.empty()), id("tang"));
            BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
            // Something to walk on from one to the other
            for (BlockPos pos : BlockPos.betweenClosed(all.minX() - 4, at.getY(), all.minZ() - 4, all.maxX() + 4, at.getY(), all.maxZ() + 4)) {
                level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            }
            pieces.forEach(piece -> piece.postProcess(level, level.structureManager(), chunks.getGenerator(), level.getRandom(), all, new ChunkPos(at), at));
            Villages.hear(level);
            return new Hamlet(Villages.of(level).get(new ChunkPos(at).toLong()).orElseThrow(), pieces, all, level);
        }

        static Placed placed(String name, int sunk, BlockPos to) {
            return new Placed(id(name), new VillageBuilding(id("village/murim/" + name), sunk, 0, 1, 0), to.above(1 - sunk), Direction.SOUTH, new BoundingBox(to), to.getY(), to, true, VillagePlan.Footing.FLAT);
        }

        /** Those far from the test would not move. */
        private static void force(ServerLevel level, BlockPos at, boolean isForced) {
            ChunkPos.rangeClosed(new ChunkPos(at), AROUND).forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, isForced));
        }

        List<Villager> residents() {
            return level.getEntitiesOfClass(Villager.class, AABB.of(box).inflate(48), one -> one.isAlive() && one.hasData(CTDAttachments.RESIDENT) && one.getData(CTDAttachments.RESIDENT).village() == village.id());
        }

        void clear() {
            level.getEntitiesOfClass(Entity.class, AABB.of(box).inflate(48), one -> !(one instanceof Player)).forEach(Entity::discard);
            BlockPos.betweenClosed(box.minX() - 4, box.minY() - 24, box.minZ() - 4, box.maxX() + 4, box.maxY(), box.maxZ() + 4).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
            force(level, box.getCenter(), false);
        }
    }

    /** What is left to do in a test. The game cannot be told of something to do later while it does what it was told: it crashes. */
    record Agenda(List<Task> tasks) {
        private static final int LONGEST = 900;
        private static final Map<GameTestHelper, Agenda> ALL = new WeakHashMap<>();

        private record Task(long when, Runnable what) {
        }

        static void open(GameTestHelper h) {
            Agenda agenda = new Agenda(new ArrayList<>());
            ALL.put(h, agenda);
            for (int i = 1; i < LONGEST; i++) {
                h.runAtTickTime(i, () -> agenda.work(h.getTick()));
            }
        }

        private void work(long now) {
            List<Task> due = tasks.stream().filter(task -> task.when() <= now).toList();
            tasks.removeAll(due);
            due.forEach(task -> task.what().run());
        }
    }

    static void after(GameTestHelper h, int ticks, Runnable what) {
        Agenda.ALL.get(h).tasks().add(new Agenda.Task(h.getTick() + ticks, what));
    }

    static void every(GameTestHelper h, int ticks, int until, Runnable what) {
        for (int i = ticks; i < until; i += ticks) {
            after(h, i, what);
        }
    }

    private static boolean isThere(String file) {
        return MurimFolkGameTests.class.getResource("/assets/ctdmod/" + file) != null;
    }

    /** Every trade has clothes in every region, and every face its hair. */
    @GameTest(template = "empty")
    public static void everyoneHasClothes(GameTestHelper h) {
        Set<String> cuts = new HashSet<>();
        h.getLevel().registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).stream().map(VillageStyle::cut).forEach(cuts::add);
        check(h, cuts.size() == 3, "The cuts are " + cuts);
        BuiltInRegistries.VILLAGER_PROFESSION.keySet().stream().filter(trade -> trade.getNamespace().equals("minecraft") || trade.getNamespace().equals(CTDMod.MODID))
                .forEach(trade -> check(h, TRADES.contains(trade.getPath()), "Nothing for " + trade));
        for (String trade : TRADES) {
            for (String cut : cuts) {
                for (String sex : List.of("man", "woman")) {
                    String name = "village/" + trade + "_" + cut + "_" + sex;
                    check(h, isThere("outfits/" + name + ".json") && isThere("textures/entity/outfit/" + name + ".png"), "No " + name);
                }
            }
        }
        VillageLife.of(h.getLevel().registryAccess()).looks().faces().forEach(face -> face.hairs().forEach(hair -> {
            String name = "village/head_" + face.face() + "_" + hair;
            check(h, isThere("outfits/" + name + ".json") && isThere("textures/entity/outfit/" + name + "_skin.png"), "No " + name);
        }));
        h.succeed();
    }

    /** Those of the villages have their own hours, the other villagers keep those of the game. */
    @GameTest(template = "empty")
    public static void theDayFollowsTheHours(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Villager one = h.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        check(h, one.getBrain().getSchedule() == Schedule.VILLAGER_DEFAULT, "Another villager has another day");
        one.setData(CTDAttachments.RESIDENT, Resident.draw(VillageLife.of(level.registryAccess()).looks(), 0, Optional.empty(), "plain", level.getRandom()));
        one.refreshBrain(level);
        Map.of(2000, Activity.WORK, 7000, CTDVillages.OUTING.get(), 11000, CTDVillages.EVENING.get(), 15000, Activity.REST).forEach((time, activity) ->
                check(h, one.getBrain().getSchedule().getActivityAt(time) == activity, "At " + time + ": " + one.getBrain().getSchedule().getActivityAt(time)));
        one.setBaby(true);
        one.refreshBrain(level);
        Activity morning = one.getBrain().getSchedule().getActivityAt(2000);
        check(h, morning == CTDVillages.MIMICRY.get() || morning == Activity.PLAY, "A child " + morning);
        one.discard();
        h.succeed();
    }

    /** Whoever is alone always watches, and all posts exist. */
    @GameTest(template = "empty")
    public static void someoneAlwaysWatches(GameTestHelper h) {
        VillageLife.Rota rota = VillageLife.of(h.getLevel().registryAccess()).rota();
        rota.shifts().forEach(shift -> {
            check(h, WATCHES.contains(shift.posts().getFirst()), "Nobody watches from " + shift.at());
            shift.posts().forEach(post -> check(h, Posts.get(post).isPresent(), "No post " + post));
        });
        rota.fixed().values().forEach(post -> check(h, Posts.get(post).isPresent(), "No post " + post));
        check(h, rota.shift(0) == 0 && rota.shift(5999) == 0 && rota.shift(6000) == 1 && rota.shift(23999) == rota.shifts().size() - 1, "The shifts are not at their hours");
        h.succeed();
    }

    /** A seat is for one, who leaves it to a player. */
    @GameTest(template = "empty")
    public static void aSeatIsForOne(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos seat = h.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(seat, CTDFurniture.BLUE_CUSHION.block().defaultBlockState());
        Villager first = h.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 2));
        Villager second = h.spawn(EntityType.VILLAGER, new BlockPos(2, 2, 1));
        check(h, Seat.isSeat(level, seat) && Seat.rest(first, seat) && first.isPassenger(), "They do not sit");
        check(h, !Seat.rest(second, seat) && !second.isPassenger(), "Two on a seat");
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(seat.south()));
        h.useBlock(new BlockPos(1, 2, 1), player);
        check(h, player.isPassenger() && !first.isPassenger(), "The player has no seat");
        player.stopRiding();
        first.discard();
        second.discard();
        h.succeed();
    }

    /** From the street to every seat of the tallest inn, and what cannot be reached is not looked for again at once. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "murim_folk_stairs")
    public static void theyFindTheirWayUpstairs(GameTestHelper h) {
        Hamlet.build(h, at -> List.of(Hamlet.placed("inn_great", 0, at), Hamlet.placed("small", 0, at.south(40))), made -> {
            House inn = made.village().houses(List.of("great_inn")).findFirst().orElseThrow();
            Rooms rooms = made.village().watch().rooms(made.level(), inn);
            Villager one = made.residents().getFirst();
            BlockPos door = Rooms.stand(made.level(), inn.before(0)).orElseThrow();
            one.moveTo(door.getX() + 0.5, door.getY(), door.getZ() + 0.5);
            one.setOnGround(true);
            List<BlockPos> missed = rooms.seats().stream().filter(seat -> !way(one, seat).canReach()).toList();
            check(h, rooms.seats().size() > 40 && missed.isEmpty(), "No way to " + missed.size() + " of " + rooms.seats().size() + " seats: " + missed);
            BlockPos wall = inn.box().getCenter().atY(inn.box().maxY());
            check(h, !way(one, wall).canReach() && way(one, wall) == way(one, wall), "They look again at once for what they cannot reach");
            made.clear();
            h.succeed();
        });
    }

    private static Path way(Villager one, BlockPos to) {
        one.getNavigation().stop();
        return one.getNavigation().createPath(to, 0);
    }

    /** Someone out of reach is let go after a while, for some time. */
    @GameTest(template = "empty")
    public static void aVainPursuitEnds(GameTestHelper h) {
        Villager one = h.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 2));
        Villager other = h.spawn(EntityType.VILLAGER, new BlockPos(2, 2, 1));
        Pursuit pursuit = new Pursuit(one);
        one.tickCount = 1000;
        pursuit.begin(other);
        check(h, !pursuit.isVain(other) && !pursuit.isLost(other), "Let go at once");
        one.tickCount += 150;
        one.setLastHurtByMob(other);
        one.tickCount += 150;
        check(h, !pursuit.isVain(other), "Let go in the middle of a fight");
        one.tickCount += 100;
        check(h, pursuit.isVain(other) && pursuit.isLost(other), "Chased for ever");
        one.tickCount += 1000;
        check(h, !pursuit.isLost(other), "Never chased again");
        one.discard();
        other.discard();
        h.succeed();
    }

    /** One warning, then all those near attack, until the player is far away. */
    @GameTest(template = "empty", batch = "murim_folk_warning", timeoutTicks = 400)
    public static void aPlayerIsWarnedFirst(GameTestHelper h) {
        Hamlet.build(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Villager victim = hamlet.residents().getFirst();
            victim.setPos(Vec3.atBottomCenterOf(hamlet.village().houses().getFirst().before(0)));
            List<WanderingCultivator> members = hamlet.village().members(level);
            check(h, members.size() == 3, members.size() + " members");
            Player player = h.makeMockPlayer(GameType.SURVIVAL);
            player.setPos(victim.position().add(1, 0, 0));
            level.addFreshEntity(player);
            // The blows of their first tick are not looked at
            after(h, 5, () -> {
                victim.hurt(level.damageSources().playerAttack(player), 1);
                check(h, victim.getHealth() < victim.getMaxHealth(), "The blow did nothing");
                check(h, members.stream().allMatch(one -> one.getLastHurtByMob() == null), "No warning");
                victim.invulnerableTime = 0;
                victim.hurt(level.damageSources().playerAttack(player), 1);
                check(h, members.stream().allMatch(one -> one.getLastHurtByMob() == player), "They do not attack");
                after(h, 20, () -> {
                    check(h, members.stream().anyMatch(one -> one.getTarget() == player), "They have no target: " + members.stream().map(one -> one.tickCount + " " + one.distanceTo(player) + " " + one.canAttack(player) + " " + one.isSleeping()).toList());
                    player.setPos(player.position().add(0, 0, 200));
                    after(h, 20, () -> {
                        check(h, members.stream().allMatch(one -> one.getTarget() == null), "They never give up");
                        player.discard();
                        hamlet.clear();
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "murim_folk_pit", timeoutTicks = 900)
    public static void discipleClimbsOutOfPit(GameTestHelper h) {
        Hamlet.build(h, hamlet -> {
            ServerLevel level = h.getLevel();
            level.setDayTime(3000);
            WanderingCultivator one = hamlet.village().members(level).getFirst();
            int ground = hamlet.village().houses().getFirst().ground();
            BlockPos pit = new BlockPos(hamlet.box().minX() - 3, ground - 14, hamlet.box().getCenter().getZ());
            BlockPos.betweenClosed(pit.offset(-1, -1, -1), pit.offset(1, 3, 1)).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
            BlockPos.betweenClosed(pit, pit.above(2)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            one.teleportTo(pit.getX() + 0.5, pit.getY(), pit.getZ() + 0.5);
            after(h, 60, () -> check(h, one.getY() < ground - 5, "They are out too soon"));
            after(h, 300, () -> {
                check(h, one.isAlive() && one.getY() > ground - 5, "They stay in the pit: " + one.blockPosition());
                hamlet.clear();
                h.succeed();
            });
        });
    }

    /** A monster near: people hide, disciples fight it, and all is as before once it is gone. */
    @GameTest(template = "empty", batch = "murim_folk_danger", timeoutTicks = 900)
    public static void peopleHideFromMonsters(GameTestHelper h) {
        Hamlet.build(h, hamlet -> {
            ServerLevel level = h.getLevel();
            level.setDayTime(3000);
            Villager one = hamlet.residents().getFirst();
            List<WanderingCultivator> members = hamlet.village().members(level);
            Husk husk = EntityType.HUSK.create(level);
            husk.setPos(Vec3.atBottomCenterOf(hamlet.village().houses().getLast().before(0)));
            husk.setNoAi(true);
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            husk.setHealth(1000);
            husk.setPersistenceRequired();
            level.addFreshEntity(husk);
            every(h, 20, 400, () -> Villages.live(level, hamlet.village()));
            after(h, 50, () -> {
                check(h, hamlet.village().watch().foes().contains(husk), "The husk is no danger: " + husk.isAlive() + " " + husk.blockPosition() + " " + hamlet.village().houses() + " " + level.getDifficulty());
                check(h, one.getBrain().isActive(Activity.HIDE) || one.getBrain().isActive(Activity.PANIC), "Nobody hides");
                check(h, members.stream().anyMatch(member -> member.getTarget() == husk), "Nobody fights");
                husk.discard();
                after(h, 60, () -> {
                    check(h, members.stream().allMatch(member -> member.getTarget() == null), "They still fight");
                    check(h, one.getBrain().isActive(Activity.HIDE), "They come out too soon");
                    after(h, 260, () -> {
                        check(h, !one.getBrain().isActive(Activity.HIDE), "They never come out");
                        hamlet.clear();
                        h.succeed();
                    });
                });
            });
        });
    }

    /** The dead are replaced once, after the time it takes, even if the world is closed in between. */
    @GameTest(template = "empty", batch = "murim_folk_newcomers")
    public static void theDeadAreReplacedOnce(GameTestHelper h) {
        Hamlet.build(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Village village = hamlet.village();
            VillageLife.Newcomers rules = VillageLife.of(level.registryAccess()).newcomers();
            level.setDayTime(3000);
            Villager one = hamlet.residents().getFirst();
            WanderingCultivator member = village.members(level).getFirst();
            Resident who = one.getData(CTDAttachments.RESIDENT);
            BlockPos post = member.getData(CTDAttachments.DUTY).place().orElseThrow();
            one.discard();
            member.discard();
            check(h, slot(village, who.place().orElseThrow()).lost().isPresent() && slot(village, post).lost().isPresent(), "Nobody is missed");
            Villages.live(level, village);
            check(h, hamlet.residents().isEmpty() && village.members(level).size() == 2, "They are replaced at once");
            // As if it were long ago
            village.enroll(who.place().orElseThrow(), Optional.empty(), one.getUUID());
            village.lose(who.place().orElseThrow(), one.getUUID(), level.getGameTime() - rules.resident(), Optional.empty());
            village.enroll(post, member.member().map(place -> place.rank()), member.getUUID());
            village.lose(post, member.getUUID(), level.getGameTime() - rules.member(), Optional.empty());
            Village kept = Village.CODEC.parse(NbtOps.INSTANCE, Village.CODEC.encodeStart(NbtOps.INSTANCE, village).getOrThrow()).getOrThrow();
            check(h, new ArrayList<>(kept.slots()).equals(new ArrayList<>(village.slots())) && kept.houses().equals(village.houses()), "It does not remember all");
            Villages.live(level, village);
            Villages.live(level, village);
            check(h, hamlet.residents().size() == 1 && village.members(level).size() == 3, hamlet.residents().size() + " residents, " + village.members(level).size() + " members");
            UUID next = hamlet.residents().getFirst().getUUID();
            check(h, slot(village, who.place().orElseThrow()).who().equals(next) && slot(village, who.place().orElseThrow()).lost().isEmpty(), "The place is not theirs");
            hamlet.clear();
            h.succeed();
        });
    }

    private static Slot slot(Village village, BlockPos at) {
        return village.slots().stream().filter(slot -> slot.at().equals(at)).findFirst().orElseThrow();
    }

    /** Without any danger nobody fights nor is hurt. */
    @GameTest(template = "empty", batch = "murim_folk_peace", timeoutTicks = 900)
    public static void aQuietVillageStaysSo(GameTestHelper h) {
        Hamlet.build(h, hamlet -> {
            ServerLevel level = h.getLevel();
            level.setDayTime(1000);
            List<WanderingCultivator> members = hamlet.village().members(level);
            every(h, 20, 680, () -> {
                Villages.live(level, hamlet.village());
                check(h, members.stream().allMatch(one -> one.isAlive() && one.getTarget() == null && one.getHealth() == one.getMaxHealth()), "Someone fights");
                check(h, hamlet.residents().stream().allMatch(one -> one.getHealth() == one.getMaxHealth()), "Someone is hurt");
            });
            after(h, 700, () -> {
                hamlet.clear();
                h.succeed();
            });
        });
    }
}
