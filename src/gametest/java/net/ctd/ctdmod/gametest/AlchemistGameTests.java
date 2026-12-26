package net.ctd.ctdmod.gametest;

import java.util.*;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.alchemist.*;
import net.ctd.ctdmod.alchemy.manual.*;
import net.ctd.ctdmod.core.definition.*;
import net.ctd.ctdmod.village.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class AlchemistGameTests {
    private static final int MORNING = 1000;

    static void check(GameTestHelper h, boolean ok, String what) { if (!ok) h.fail(what); }

    @GameTest(template = "empty")
    public static void scrollsTeach(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var recipes = RecipeManual.recipes(h.getLevel().getRecipeManager(), 1, 4);
        check(h, recipes.size() == 14, "14 pill recipes, got " + recipes.size());
        ItemStack scroll = RecipeManual.scroll(recipes.get(0));
        var ops = h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        check(h, ItemStack.matches(scroll, ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, scroll).getOrThrow()).getOrThrow()), "saved");
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        ItemStack.STREAM_CODEC.encode(buf, scroll);
        check(h, ItemStack.matches(scroll, ItemStack.STREAM_CODEC.decode(buf)), "sent");
        p.setItemInHand(InteractionHand.MAIN_HAND, scroll.copy());
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, Alchemists.of(p).knows(recipes.get(0).id()) && p.getMainHandItem().isEmpty(), "learned and used up");
        p.setItemInHand(InteractionHand.MAIN_HAND, scroll.copy());
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(h, p.getMainHandItem().getCount() == 1, "known: kept");
        h.succeed();
    }

    static List<ItemStack> roll(GameTestHelper h, String id, ServerPlayer p, boolean entity) {
        var b = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, p.position()).withParameter(LootContextParams.THIS_ENTITY, p);
        if (entity) b.withParameter(LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().playerAttack(p)).withParameter(LootContextParams.LAST_DAMAGE_PLAYER, p);
        LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(id)));
        return t.getRandomItems(b.create(entity ? LootContextParamSets.ENTITY : id.contains("chests") ? LootContextParamSets.CHEST : LootContextParamSets.GIFT));
    }

    @GameTest(template = "empty")
    public static void bossesDropScrolls(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Object[][] cases = {{"minecraft:entities/wither", 3, 4, 40, 40}, {"minecraft:entities/warden", 3, 4, 40, 40}, {"minecraft:entities/elder_guardian", 2, 3, 8, 32},
                {"ctdmod:bosses/ender_dragon", 4, 4, 40, 40}, {"ctdmod:chests/alchemist_house", 1, 1, 40, 40}, {"minecraft:entities/zombie", 1, 1, 0, 0}};
        FixedDraws.fix(h);
        for (Object[] c : cases) {
            int n = 0;
            for (int i = 0; i < 40; i++) for (ItemStack s : roll(h, (String) c[0], p, ((String) c[0]).startsWith("minecraft"))) {
                RecipeManual m = s.get(CTDDataComponents.RECIPE_MANUAL.get());
                if (m != null) { n++; check(h, m.rank() >= (int) c[1] && m.rank() <= (int) c[2], c[0] + " rank " + m.rank()); }
            }
            check(h, n >= (int) c[3] && n <= (int) c[4], c[0] + " gave " + n);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void dragonSpoils(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        BlockPos at = h.absolutePos(new BlockPos(4, 6, 4));
        p.moveTo(at.getX(), at.getY(), at.getZ());
        var dragon = EntityType.ENDER_DRAGON.create(h.getLevel());
        dragon.moveTo(at.getX(), at.getY() + 20, at.getZ());
        h.getLevel().addFreshEntity(dragon);
        dragon.remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        check(h, p.getInventory().items.stream().anyMatch(s -> s.has(CTDDataComponents.RECIPE_MANUAL.get())), "scroll given");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void villagerBecomesAlchemist(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.setDayTime(MORNING);                                              // at night they go to bed instead
        // the ground reaches the floor of the house, as in a village: else whoever walks out falls and cannot come back
        BlockPos.betweenClosed(0, 0, 0, 8, 1, 8).forEach(ground -> h.setBlock(ground, Blocks.DIRT));
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        level.getStructureManager().get(VillageHouses.house("plains")).orElseThrow().placeInWorld(level, at, at, new StructurePlaceSettings(), level.random, 2);
        Villager v = EntityType.VILLAGER.create(level);
        v.moveTo(at.getX() + 4.5, at.getY() + 1, at.getZ() + 3.5);
        level.addFreshEntity(v);
        h.succeedWhen(() -> {
            h.assertTrue(v.getVillagerData().getProfession() == AlchemistVillager.ALCHEMIST.get(), "still " + v.getVillagerData().getProfession());
            for (int l = 1; l <= 5; l++) {
                var w = EntityType.VILLAGER.create(level);
                w.setVillagerData(v.getVillagerData().setLevel(l));
                var offers = w.getOffers();
                h.assertTrue(offers.size() == 2 && offers.stream().anyMatch(o -> o.getResult().has(CTDDataComponents.RECIPE_MANUAL.get())), "offers at " + l + ": " + offers.size());
            }
        });
    }

    @GameTest(template = "empty")
    public static void housesComplete(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        for (String style : VillageHouses.STYLES) {
            var t = level.getStructureManager().get(VillageHouses.house(style)).orElseThrow();
            t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.random, 2);
            BlockPos pot = at.offset(6, 1, 3);
            check(h, level.getBlockState(pot).is(CTDBlocks.ALCHEMY_CAULDRON.block()), style + " pot");
            check(h, AlchemyFlame.under(level, pot).isPresent(), style + " flame");
            check(h, level.getBlockEntity(at.offset(7, 1, 1)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null, style + " chest");
            for (BlockPos b : BlockPos.betweenClosed(at, at.offset(8, 8, 6))) {
                var s = level.getBlockState(b);
                check(h, s.isAir() || s.canSurvive(level, b), style + " floating " + s + " at " + b.subtract(at));
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void villagesHaveHouse(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var gen = level.getChunkSource().getGenerator();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        StringBuilder log = new StringBuilder();
        for (String style : VillageHouses.STYLES) {
            Structure village = structures.get(ResourceLocation.withDefaultNamespace("village_" + style));
            int villages = 40, with = 0, houses = 0; Set<Integer> ours = new TreeSet<>(), theirs = new TreeSet<>();
            for (int i = 0; i < villages; i++) {
                StructureStart start = village.generate(level.registryAccess(), gen, gen.getBiomeSource(), level.getChunkSource().randomState(),
                        level.getStructureManager(), 1000L + i, new ChunkPos(i * 40, 500), 0, level, b -> true);
                int n = 0;
                for (StructurePiece piece : start.getPieces()) if (piece instanceof PoolElementStructurePiece e) {
                    String s = e.getElement().toString();
                    if (s.contains("alchemist_house")) { n++; ours.add(e.getBoundingBox().minY()); }
                    else if (s.contains("small_house")) theirs.add(e.getBoundingBox().minY());
                }
                houses += n; with += n > 0 ? 1 : 0;
            }
            log.append(style + " " + with + "/" + villages + " (" + houses + " houses) y ours=" + ours + " vanilla=" + theirs + "; ");
            check(h, with > 0, style + " never");
        }
        net.ctd.ctdmod.CTDMod.LOGGER.info("VILLAGES {}", log);
        h.succeed();
    }
}
