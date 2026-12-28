package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.alchemy.*;
import net.ctd.ctdmod.alchemy.flame.*;
import net.ctd.ctdmod.alchemy.pill.*;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.*;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class HearthGameTests {
    static final BlockPos AT = new BlockPos(4, 2, 4);
    static void check(GameTestHelper h, boolean ok, String what) { if (!ok) h.fail(what); }

    static ServerPlayer player(GameTestHelper h, int level) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 v = h.absoluteVec(new Vec3(4.5, 2, 2.5));
        p.moveTo(v.x, v.y, v.z);
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(5000, 10000, level));
        return p;
    }

    static void click(GameTestHelper h, ServerPlayer p, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos at = h.absolutePos(AT);
        p.gameMode.useItemOn(p, h.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), net.minecraft.core.Direction.NORTH, at, false));
    }

    @GameTest(template = "empty")
    public static void casingsChangeFreely(GameTestHelper h) {
        h.setBlock(AT, CTDBlocks.FLAME_HEARTH.block());
        ServerPlayer p = player(h, 9);
        click(h, p, ItemStack.EMPTY);
        ItemStack base = CTDBlocks.DRAGON_CAULDRON_BASE.stack(3);
        click(h, p, base);
        check(h, h.getBlockState(AT).getValue(FlameHearthBlock.CASING) == HearthCasing.DRAGON && base.getCount() == 3, "dragon, for free");
        check(h, h.getBlockState(AT).getValue(FlameHearthBlock.LIT) && ((FlameHearthEntity) h.getBlockEntity(AT)).flame().isPresent(), "the flame stays");
        click(h, p, base);
        check(h, h.getBlockState(AT).getValue(FlameHearthBlock.CASING) == HearthCasing.PLAIN, "bare again");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void flameSentAndTakenBack(GameTestHelper h) {
        h.setBlock(AT, CTDBlocks.FLAME_HEARTH.block());
        BlockPos pot = h.absolutePos(AT.above());
        ServerPlayer novice = player(h, 8), owner = player(h, 9);
        click(h, novice, ItemStack.EMPTY);
        check(h, AlchemyFlame.under(h.getLevel(), pot).isEmpty(), "realm 2 cannot");
        click(h, owner, ItemStack.EMPTY);
        var flame = AlchemyFlame.under(h.getLevel(), pot);
        check(h, flame.isPresent() && flame.get().key().equals(PlayerFlame.QI) && flame.get().value().maxRank() == 4, "Qi flame, every rank");
        FlameHearthEntity hearth = (FlameHearthEntity) h.getBlockEntity(AT);
        var tag = hearth.saveWithoutMetadata(h.getLevel().registryAccess());
        FlameHearthEntity copy = new FlameHearthEntity(h.absolutePos(AT), h.getBlockState(AT));
        copy.setLevel(h.getLevel());
        copy.loadWithComponents(tag, h.getLevel().registryAccess());
        check(h, copy.flame().isPresent(), "saved");
        click(h, novice, ItemStack.EMPTY);
        check(h, hearth.flame().isPresent(), "not theirs");
        click(h, owner, ItemStack.EMPTY);
        check(h, hearth.flame().isEmpty() && !h.getBlockState(AT).getValue(FlameHearthBlock.LIT), "taken back");
        copy.loadWithComponents(hearth.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        check(h, copy.flame().isEmpty(), "empty tag clears it");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void flameStaysWithoutItsOwner(GameTestHelper h) {
        h.setBlock(AT, CTDBlocks.FLAME_HEARTH.block());
        h.setBlock(AT.above(), CTDBlocks.ALCHEMY_CAULDRON.block());
        ServerPlayer owner = player(h, 9), friend = player(h, 9);
        AlchemyCauldronEntity pot = h.getBlockEntity(AT.above());
        FlameHearthEntity hearth = h.getBlockEntity(AT);
        BlockPos potPos = h.absolutePos(AT.above());
        for (Item i : new Item[] {CTDHerbs.GINSENG.item().get(), CTDHerbs.SPIRIT_DEW_GRASS.item().get(), CTDHerbs.GINSENG.item().get()}) pot.addObject(new ItemStack(i), friend);
        click(h, owner, ItemStack.EMPTY);
        Vec3 home = owner.position();
        owner.moveTo(home.x + 100, home.y, home.z);
        h.runAfterDelay(25, () -> {
            check(h, hearth.flame().isPresent() && h.getBlockState(AT).getValue(FlameHearthBlock.LIT), "still burns from afar");
            check(h, AlchemyFlame.under(h.getLevel(), potPos).isEmpty() && !pot.tryRefine(friend), "but refines nothing");
            FlameHearthEntity copy = new FlameHearthEntity(h.absolutePos(AT), h.getBlockState(AT));
            copy.setLevel(h.getLevel());
            copy.loadWithComponents(hearth.getUpdateTag(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            check(h, copy.flame().isPresent() && !copy.isAwake(), "clients know");
            owner.moveTo(home.x, home.y, home.z);
        });
        h.runAfterDelay(50, () -> {
            check(h, AlchemyFlame.under(h.getLevel(), potPos).isPresent(), "awake again");
            // not through the player list: what listens to it talks to the client, and this player has none
            h.getLevel().removePlayerImmediately(owner, net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_WITH_PLAYER);
        });
        h.runAfterDelay(75, () -> {
            check(h, hearth.flame().isPresent() && !hearth.isAwake(), "stays when they log out");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void refiningBurnsQi(GameTestHelper h) {
        h.setBlock(AT, CTDBlocks.FLAME_HEARTH.block());
        h.setBlock(AT.above(), CTDBlocks.ALCHEMY_CAULDRON.block());
        ServerPlayer p = player(h, 9);
        AlchemyCauldronEntity pot = h.getBlockEntity(AT.above());
        for (Item i : new Item[] {CTDHerbs.GINSENG.item().get(), CTDHerbs.SPIRIT_DEW_GRASS.item().get(), CTDHerbs.GINSENG.item().get()}) pot.addObject(new ItemStack(i), p);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(h, h.getBlockState(AT).getValue(FlameHearthBlock.SUPPORTS), "supports under a single pot");
        check(h, !pot.tryRefine(p), "no flame yet");
        click(h, p, ItemStack.EMPTY);
        h.runAfterDelay(45, () -> {
            check(h, SkillGameTests.qi(p) == SkillGameTests.ALL, "free while waiting");
            check(h, pot.tryRefine(p), "starts");
        });
        h.runAfterDelay(90, () -> {
            float left = SkillGameTests.qi(p);
            check(h, left < 10000 && left > 9900, "burns a little: " + left);
            SkillGameTests.qi(p, 1, 9);
        });
        h.runAfterDelay(140, () -> {
            check(h, !h.getBlockState(AT).getValue(FlameHearthBlock.LIT), "dies without Qi");
            check(h, MiniGameManager.sessionOf(p) == null && !pot.isRefining(), "refining stopped");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void casketOpens(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ItemStack casket = CTDItems.PILL_CASKET.stack(1);
        PillCasketItem item = CTDItems.PILL_CASKET.get();
        p.setItemInHand(InteractionHand.MAIN_HAND, casket);
        p.setItemInHand(InteractionHand.OFF_HAND, CTDItems.HEALING_PILL.stack(2));
        long t = h.getLevel().getGameTime();
        check(h, item.openness(casket, t) == 0, "closed at first");
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, item.openness(casket, t) == 0 && item.openness(casket, t + 4) > 0.2f && item.openness(casket, t + 20) == 1, "lid moves");
        p.setShiftKeyDown(true);
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, item.inside(casket).is(CTDItems.HEALING_PILL.get()) && p.getOffhandItem().getCount() == 1, "one pill in");
        var ops = h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        for (ItemStack s : new ItemStack[] {casket, CTDItems.PILL_CASKET.stack(1)})
            check(h, ItemStack.matches(s, ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, s).getOrThrow()).getOrThrow()), "saved");
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        ItemStack.STREAM_CODEC.encode(buf, casket);
        check(h, ItemStack.matches(casket, ItemStack.STREAM_CODEC.decode(buf)), "sent");
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, item.inside(casket).isEmpty() && p.getInventory().countItem(CTDItems.HEALING_PILL.get()) == 2, "pill back");
        p.setShiftKeyDown(false);
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, !PillCasketItem.contents(casket).open(), "closed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void noSupportsUnderAFormedPot(GameTestHelper h) {
        h.setBlock(AT, CTDBlocks.FLAME_HEARTH.block());
        BlockPos core = h.absolutePos(AT.above());
        h.setBlock(AT.above(), CTDBlocks.BRONZE_CAULDRON.block());
        check(h, h.getBlockState(AT).getValue(FlameHearthBlock.SUPPORTS), "not formed yet");
        for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) h.setBlock(AT.offset(x, 0, z), CTDBlocks.BRONZE_CAULDRON_LEG.block());
        h.setBlock(AT.above(2), CTDBlocks.BRONZE_CAULDRON_LID.block());
        AlchemyCauldronEntity pot = h.getBlockEntity(AT.above());
        check(h, pot.structure().tryAssemble(h.getLevel(), core), "forms over the brazier");
        h.runAfterDelay(25, () -> {
            check(h, !h.getBlockState(AT).getValue(FlameHearthBlock.SUPPORTS), "supports folded");
            check(h, pot.structure().isFormed(), "still formed");
            h.destroyBlock(AT.above());
            check(h, !h.getBlockState(AT).getValue(FlameHearthBlock.SUPPORTS), "nothing above");
            h.succeed();
        });
    }

    static void reachable(GameTestHelper h, String tier) {
        ServerPlayer p = player(h, 9);
        Vec3 stand = h.absoluteVec(new Vec3(4.5, 2, 0.5));
        p.moveTo(stand.x, stand.y, stand.z, 0, 0);
        p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "ctd dev cauldron ctdmod:" + tier);
        h.setBlock(AT, CTDBlocks.FLAME_HEARTH.block());
        AlchemyCauldronEntity pot = h.getBlockEntity(AT.above());
        check(h, pot.structure().isFormed(), tier + " formed");
        Vec3 eye = h.absoluteVec(new Vec3(4.5, 3.62, 0.5)), low = h.absoluteVec(new Vec3(4.5, 3.27, 0.5));
        Vec3 aim = h.absoluteVec(new Vec3(4.5, 2.3, 4.1));
        for (Vec3 from : new Vec3[] {eye, low}) {
            var hit = h.getLevel().clip(new net.minecraft.world.level.ClipContext(from, from.add(aim.subtract(from).scale(1.2)),
                    net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            check(h, hit.getBlockPos().equals(h.absolutePos(AT)), tier + " from " + (from == eye ? "standing" : "crouching") + ": hits " + h.getLevel().getBlockState(hit.getBlockPos()));
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void reachBronze(GameTestHelper h) { reachable(h, "bronze"); }
    @GameTest(template = "empty") public static void reachJade(GameTestHelper h) { reachable(h, "jade"); }
    @GameTest(template = "empty") public static void reachDragon(GameTestHelper h) { reachable(h, "dragon"); }
}
