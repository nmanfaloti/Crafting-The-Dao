package net.ctd.ctdmod.gametest;

import java.util.List;

import net.ctd.ctdmod.alchemy.*;
import net.ctd.ctdmod.alchemy.flame.*;
import net.ctd.ctdmod.core.definition.*;
import net.ctd.ctdmod.data.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FlameGameTests {
    static final ResourceLocation YELLOW = id("mysterious_yellow"), BEAST = id("ten_thousand_beasts"), POISON = id("ghostly_poison"),
            LOTUS = id("green_lotus"), SEA = id("sea_heart"), FALLEN = id("fallen_heart");
    static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath("ctdmod", s); }
    static void check(GameTestHelper h, boolean ok, String what) { if (!ok) h.fail(what); }
    static void near(GameTestHelper h, double a, double b, String what) { check(h, Math.abs(a - b) < 1e-3, what + ": " + a); }

    static AlchemyFlame flame(GameTestHelper h, ResourceLocation id) {
        AlchemyFlame f = h.getLevel().registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).get(id);
        check(h, f != null, "missing " + id);
        return f;
    }

    static ServerPlayer player(GameTestHelper h, int level, ResourceLocation flame) {
        ServerPlayer p = HearthGameTests.player(h, level);
        if (flame != null) PlayerFlame.set(p, PlayerFlame.all(p).with(flame));
        return p;
    }

    @GameTest(template = "empty")
    public static void innerWorldIsOnlyAPose(GameTestHelper h) {
        ServerPlayer p = player(h, 9, YELLOW);
        p.setOnGround(true);
        InnerWorldPresence.enter(p);
        check(h, InnerWorldPresence.isSitting(p), "sits on the ground");
        check(h, !net.ctd.ctdmod.meditation.MeditationServerHandler.estEnMeditation(p), "does not meditate");
        p.setOnGround(false);
        InnerWorldPresence.enter(p);
        check(h, !InnerWorldPresence.isSitting(p), "does not sit in the air");
        InnerWorldPresence.leave(p);
        check(h, !p.hasData(CTDAttachments.INNER_WORLD), "forgotten");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void powerFollowsRealmAndQi(GameTestHelper h) {
        ServerPlayer p = player(h, 9, YELLOW);
        near(h, FlameMastery.of(p), 1, "mortal at realm 3");
        AlchemyFlame y = flame(h, YELLOW);
        var c = y.carried().get();
        AlchemyFlame divine = new AlchemyFlame(y.blocks(), 4, new FlameInfluence(2, 1, 1, 1, 0.25f, 0, 0, 3), 0, java.util.Optional.of(
                new AlchemyFlame.Carried(c.grade(), 3, 11, 3, c.form(), 0, List.of(), c.attack(), net.ctd.ctdmod.alchemy.flame.FlameTemper.PLAIN)));
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(5000, 10000, 29));
        near(h, FlameMastery.of(p, divine), 0.4, "divine at realm 8");
        near(h, divine.influence().at(0.4f).doubleChance(), 0.1, "double chance at 40%");
        near(h, divine.influence().at(0.4f).progress(), 1.4, "speed at 40%");
        SkillGameTests.qi(p, 1250, 9);
        near(h, FlameMastery.of(p), 0.5, "low Qi");
        SkillGameTests.qi(p, 0, 9);
        near(h, FlameMastery.of(p), 0.1, "no Qi");
        check(h, PlayerFlame.refusal(p, y).isPresent(), "refused without Qi");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void seedsAreKept(GameTestHelper h) {
        ServerPlayer p = player(h, 8, null);
        ItemStack seed = FlameSeedItem.of(BEAST);
        p.setItemInHand(InteractionHand.MAIN_HAND, seed);
        seed.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, !PlayerFlame.all(p).has(BEAST) && seed.getCount() == 1, "realm 2 cannot");
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(5000, 10000, 9));
        seed.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, PlayerFlame.all(p).active().equals(BEAST) && seed.isEmpty(), "absorbed");
        ItemStack again = FlameSeedItem.of(BEAST);
        p.setItemInHand(InteractionHand.MAIN_HAND, again);
        again.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, again.getCount() == 1 && PlayerFlame.all(p).tamed().size() == 2, "not twice");
        long every = h.getLevel().registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).stream().filter(f -> f.carried().isPresent()).count();
        PlayerFlames all = PlayerFlame.all(p);
        check(h, all.using(PlayerFlame.QI.location()).active().equals(PlayerFlame.QI.location()) && all.using(YELLOW).active().equals(BEAST), "choose only tamed");
        var ops = net.minecraft.nbt.NbtOps.INSTANCE;
        check(h, PlayerFlames.CODEC.parse(ops, PlayerFlames.CODEC.encodeStart(ops, all).getOrThrow()).getOrThrow().equals(all), "saved");
        PlayerFlame.set(p, all.with(id("gone")));
        check(h, PlayerFlame.of(p).get().key().equals(PlayerFlame.QI), "a removed flame falls back");
        for (String cmd : List.of("ctd flame clear", "ctd flame tame all", "ctd flame give ctdmod:ghostly_poison"))
            p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), cmd);
        check(h, PlayerFlame.all(p).tamed().size() == every && p.getInventory().countItem(CTDItems.FLAME_SEED.get()) == 2, "commands");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void brazierGivesTheActiveFlame(GameTestHelper h) {
        BlockPos at = HearthGameTests.AT, pot = h.absolutePos(at.above());
        h.setBlock(at, CTDBlocks.FLAME_HEARTH.block());
        ServerPlayer p = player(h, 9, YELLOW);
        HearthGameTests.click(h, p, ItemStack.EMPTY);
        near(h, AlchemyFlame.influenceUnder(h.getLevel(), pot).zoneSpeed(), 0.85, "slower zone");
        SkillGameTests.qi(p, 1250, 9);
        h.runAfterDelay(25, () -> {
            near(h, AlchemyFlame.influenceUnder(h.getLevel(), pot).zoneSpeed(), 0.925, "weaker at once");
            FlameHearthEntity copy = new FlameHearthEntity(h.absolutePos(at), h.getBlockState(at));
            copy.loadWithComponents(((FlameHearthEntity) h.getBlockEntity(at)).getUpdateTag(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            near(h, copy.power(), 0.5, "sent to clients");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void influencesChangeTheGame(GameTestHelper h) {
        AlchemyFlame qi = flame(h, PlayerFlame.QI.location()), yellow = flame(h, YELLOW);
        float[] moved = new float[2];
        for (int k = 0; k < 2; k++) {
            RefiningGame g = new RefiningGame(RefiningProfile.DEFAULT, 1000, 1, k == 0 ? qi : yellow, 0);
            float before = g.state().zoneCenter();
            for (int i = 0; i < 5; i++) g.tick();
            moved[k] = Math.abs(g.state().zoneCenter() - before);
        }
        check(h, moved[1] < moved[0] * 0.95 && moved[1] > moved[0] * 0.7, "zone moved " + moved[0] + " / " + moved[1]);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void poisonWard(GameTestHelper h) {
        ServerPlayer p = player(h, 9, POISON), other = player(h, 9, YELLOW);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        other.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        check(h, !p.hasEffect(MobEffects.POISON) && other.hasEffect(MobEffects.POISON), "ward");
        h.succeed();
    }

    static Husk husk(GameTestHelper h, double x, double y, double z) {
        Husk k = h.spawn(EntityType.HUSK, new Vec3(x, y, z));
        k.setNoAi(true);
        k.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        return k;
    }

    static void cast(GameTestHelper h, ServerPlayer p, int ticks) {
        FlameCaster.onKey(p, true);
        h.runAfterDelay(ticks, () -> FlameCaster.onKey(p, false));
    }

    /** All in one tick: the teams and the PvP of the server are shared with the other tests. */
    @GameTest(template = "empty")
    public static void playersAreFoesUnlessTheirTeamForbidsIt(GameTestHelper h) {
        ServerPlayer p = player(h, 9, YELLOW);
        ServerPlayer other = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ctd-other"));
        var server = h.getLevel().getServer();
        var teams = h.getLevel().getScoreboard();
        boolean pvp = server.isPvpAllowed();
        var team = teams.addPlayerTeam("ctd-test-team");
        try {
            server.setPvpAllowed(true);
            check(h, FlameTargets.isFoe(p, other), "no team");
            teams.addPlayerToTeam(p.getScoreboardName(), team);
            check(h, FlameTargets.isFoe(p, other), "not in my team");
            teams.addPlayerToTeam(other.getScoreboardName(), team);
            check(h, FlameTargets.isFoe(p, other), "friendly fire allowed");
            team.setAllowFriendlyFire(false);
            check(h, !FlameTargets.isFoe(p, other), "friendly fire forbidden");
            teams.removePlayerFromTeam(other.getScoreboardName(), team);
            server.setPvpAllowed(false);
            check(h, !FlameTargets.isFoe(p, other), "no PvP");
        } finally {
            teams.removePlayerTeam(team);
            server.setPvpAllowed(pvp);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 160, batch = "flameWave")
    public static void waveSparesFriendsAndWalls(GameTestHelper h) {
        ServerPlayer p = player(h, 9, null);
        var cow = h.spawn(EntityType.COW, new Vec3(3, 2, 2.5)); var foe = h.spawn(EntityType.COW, new Vec3(4.5, 2, 1));
        cow.setNoAi(true); foe.setNoAi(true);
        p.setLastHurtMob(foe);
        Husk near = husk(h, 6, 2, 2.5), hidden = husk(h, 4.5, 2, 5.5), far = husk(h, 4.5, 2, 8.5);
        for (int y = 2; y < 5; y++) for (int x = 3; x < 7; x++) h.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
        CultivationData before = p.getData(CTDAttachments.CULTIVATION);
        float qi = SkillGameTests.qi(p);
        cast(h, p, 32);
        h.runAfterDelay(60, () -> {
            near(h, near.getHealth(), 16, "struck once");
            near(h, cow.getHealth(), 10, "cattle spared");
            near(h, foe.getHealth(), 6, "whoever we fight is not");
            near(h, hidden.getHealth(), 20, "behind the wall");
            near(h, far.getHealth(), 20, "too far");
            near(h, p.getHealth(), 20, "owner");
            float spent = qi - SkillGameTests.qi(p);
            check(h, p.getData(CTDAttachments.CULTIVATION).equals(before), "cultivation is untouched");
            check(h, Math.abs(spent - 150) < 1, "a full wave of Qi takes 1.5%: " + spent);
            h.assertBlockPresent(Blocks.STONE, new BlockPos(5, 3, 4));
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160, batch = "flameTap")
    public static void tapIsWeak(GameTestHelper h) {
        ServerPlayer p = player(h, 9, null);
        Husk a = husk(h, 6, 2, 2.5);
        cast(h, p, 0);
        h.runAfterDelay(40, () -> {
            check(h, a.getHealth() < 19 && a.getHealth() > 18, "tap " + a.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "flameEruption")
    public static void eruptionStaysAndRepeats(GameTestHelper h) {
        ServerPlayer p = player(h, 9, YELLOW);
        Husk a = husk(h, 6, 2, 4), b = husk(h, 3, 2, 4);
        cast(h, p, 32);
        h.runAfterDelay(45, () -> p.moveTo(p.getX(), p.getY(), p.getZ() + 30));
        h.runAfterDelay(120, () -> {
            check(h, a.getHealth() < 14 && b.getHealth() < 14, "several blows: " + a.getHealth() + " " + b.getHealth());
            check(h, a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && p.getHealth() == p.getMaxHealth(), "slowed, owner safe");
            check(h, h.getLevel().getEntitiesOfClass(FlameField.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(40)).isEmpty(), "over");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameBeasts")
    public static void beastsHuntAndVanish(GameTestHelper h) {
        ServerPlayer p = player(h, 9, BEAST);
        Husk a = husk(h, 7.5, 2, 6), b = husk(h, 1.5, 2, 6);
        cast(h, p, 32);
        AABB zone = new AABB(h.absolutePos(BlockPos.ZERO)).inflate(40);
        h.runAfterDelay(36, () -> check(h, h.getLevel().getEntitiesOfClass(FlameSpirit.class, zone).size() == 6, "six beasts"));
        h.runAfterDelay(155, () -> {
            check(h, a.getHealth() < 18 && b.getHealth() < 18, "both hunted: " + a.getHealth() + " " + b.getHealth());
            var left = h.getLevel().getEntitiesOfClass(FlameSpirit.class, zone, g -> h.getLevel().isPositionEntityTicking(g.blockPosition()));   // frozen outside the test area
            check(h, left.isEmpty(), "gone: " + left.stream().map(g -> g.tickCount + " ticking " + h.getLevel().isPositionEntityTicking(g.blockPosition()) + " at " + g.position().subtract(p.position()) + " owner " + p.isAlive()).toList());
            System.out.println("[flame] beasts left " + a.getHealth() + " " + b.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260, batch = "flameButterflies")
    public static void butterfliesFollowBurnAndPoison(GameTestHelper h) {
        ServerPlayer p = player(h, 9, POISON);
        var a = h.spawn(EntityType.CREEPER, new Vec3(7, 2, 4)); a.setNoAi(true);
        cast(h, p, 32);
        boolean[] seen = new boolean[2];
        for (int i = 34; i < 120; i++) h.runAfterDelay(i, () -> { seen[0] |= a.hasEffect(MobEffects.POISON); seen[1] |= a.isOnFire(); });
        h.runAfterDelay(100, () -> p.moveTo(p.getX() + 3, p.getY(), p.getZ() + 3));
        h.runAfterDelay(130, () -> {
            check(h, seen[0] && seen[1] && a.getHealth() < 20, "poison " + seen[0] + " fire " + seen[1] + " " + a.getHealth());
            var all = h.getLevel().getEntitiesOfClass(FlameSpirit.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(40));
            check(h, all.size() == 12 && all.stream().allMatch(b -> b.distanceTo(p) < 8), "around their owner");
            System.out.println("[flame] poisoned left " + a.getHealth());
            h.succeed();
        });
    }

    // THE EARTHLY RANK

    @GameTest(template = "empty")
    public static void earthlyFlamesNeedTheFifthRealm(GameTestHelper h) {
        for (ResourceLocation id : List.of(LOTUS, SEA, FALLEN)) {
            AlchemyFlame f = flame(h, id);
            near(h, FlameMastery.of(player(h, 9, id), f), 0.6, id + " at realm 3");
            near(h, FlameMastery.of(player(h, 17, id), f), 1, id + " at realm 5");
        }
        near(h, flame(h, LOTUS).influence().progress(), 2, "lotus twice as fast");
        near(h, flame(h, LOTUS).influence().at(0.6f).progress(), 1.6, "lotus at 60%");
        near(h, flame(h, SEA).influence().at(0.5f).refund(), 0.15, "sea at 50%");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fallenHeartHelpsMeditation(GameTestHelper h) {
        ServerPlayer p = player(h, 17, FALLEN), weak = player(h, 9, FALLEN), other = player(h, 17, SEA);
        near(h, meditate(p), 125, "a quarter more");
        near(h, meditate(weak), 115, "less at realm 3");
        near(h, meditate(other), 100, "only that flame");
        h.succeed();
    }

    private static float meditate(ServerPlayer p) {
        return net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.ctd.ctdmod.meditation.MeditationGainEvent(p, 100)).getGain();
    }

    /** Failures of a pot over the flame, that leave the ingredients whole. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void seaHeartSavesIngredients(GameTestHelper h) {
        h.setBlock(HearthGameTests.AT, CTDBlocks.FLAME_HEARTH.block());
        h.setBlock(HearthGameTests.AT.above(), CTDBlocks.ALCHEMY_CAULDRON.block());
        ServerPlayer p = player(h, 17, SEA);
        HearthGameTests.click(h, p, ItemStack.EMPTY);
        net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity pot = h.getBlockEntity(HearthGameTests.AT.above());
        h.runAfterDelay(5, () -> {
            int saved = 0, tries = 400;
            FixedDraws.fix(h);
            var lose = java.util.Arrays.stream(pot.getClass().getDeclaredMethods()).filter(m -> m.getName().equals("loseIngredients")).findFirst().get();
            lose.setAccessible(true);
            try {
                for (int i = 0; i < tries; i++) saved += (boolean) lose.invoke(pot, new Object[] {null}) ? 0 : 1;
            } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            check(h, saved > tries * 0.2 && saved < tries * 0.4, "saved " + saved + " of " + tries);
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "flameLotus")
    public static void lotusStrikesTwice(GameTestHelper h) {
        ServerPlayer p = player(h, 17, LOTUS);
        Husk a = husk(h, 6, 2, 4), far = husk(h, 4.5, 2, 11);
        a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60);
        a.setHealth(60);
        a.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1000));
        float[] life = new float[2];
        cast(h, p, 32);
        h.runAfterDelay(56, () -> life[0] = a.getHealth());
        h.runAfterDelay(76, () -> life[1] = a.getHealth());
        h.runAfterDelay(110, () -> {
            near(h, life[0], 55, "the petals open");
            near(h, life[1], 55, "nothing more until it closes");
            near(h, a.getHealth(), 43, "it bursts");
            near(h, far.getHealth(), 20, "too far");
            check(h, p.getHealth() == p.getMaxHealth(), "owner safe");
            check(h, h.getLevel().getEntitiesOfClass(FlameField.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(40)).isEmpty(), "over");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "flameTide")
    public static void tideCarriesAway(GameTestHelper h) {
        ServerPlayer p = player(h, 17, SEA);
        Husk still = husk(h, 6, 2, 4), carried = husk(h, 3, 2, 4);
        for (Husk k : List.of(still, carried)) {
            k.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60);
            k.setHealth(60);
            k.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1000));
        }
        carried.setNoAi(false);
        carried.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        Vec3 before = carried.position();
        cast(h, p, 32);
        h.runAfterDelay(110, () -> {
            near(h, still.getHealth(), 45, "three waves");
            check(h, carried.position().subtract(before).horizontalDistance() > 2.5, "carried " + carried.position().subtract(before));
            check(h, p.getHealth() == p.getMaxHealth(), "owner safe");
            h.succeed();
        });
    }

    /**
     * Runs a test once the chunks around the player live. The game only makes those under the structure live, as it
     * believes a mock player to be at the spawn of the world: whatever moves away freezes there, on some of the random
     * places where tests are run.
     */
    static void inLivingChunks(GameTestHelper h, ServerPlayer p, Runnable test) {
        List<ChunkPos> around = ChunkPos.rangeClosed(p.chunkPosition(), 1).toList();
        around.forEach(chunk -> h.getLevel().setChunkForced(chunk.x, chunk.z, true));
        h.startSequence()
                .thenWaitUntil(() -> check(h, around.stream().allMatch(chunk -> h.getLevel().isPositionEntityTicking(chunk.getWorldPosition())), "chunks are loading"))
                .thenExecute(test);
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "flameSerpent")
    public static void serpentGoesThroughEveryone(GameTestHelper h) {
        ServerPlayer p = player(h, 17, FALLEN);
        inLivingChunks(h, p, () -> {
            List<Husk> foes = List.of(husk(h, 6.5, 2, 4), husk(h, 2, 2, 5), husk(h, 5, 2, 7));
            var cow = h.spawn(EntityType.COW, new Vec3(4, 2, 5));
            cow.setNoAi(true);
            cast(h, p, 32);
            AABB zone = new AABB(h.absolutePos(BlockPos.ZERO)).inflate(40);
            h.runAfterDelay(40, () -> check(h, h.getLevel().getEntitiesOfClass(FlameSpirit.class, zone).size() == 1, "one serpent"));
            h.runAfterDelay(110, () -> {
                check(h, foes.stream().allMatch(foe -> foe.getHealth() < 16), "all bitten " + foes.stream().map(Husk::getHealth).toList());
                near(h, cow.getHealth(), 10, "cattle spared");
            });
            h.runAfterDelay(200, () -> h.succeedWhen(() -> check(h, h.getLevel().getEntitiesOfClass(FlameSpirit.class, zone).isEmpty(), "gone")));
        });
    }
}
