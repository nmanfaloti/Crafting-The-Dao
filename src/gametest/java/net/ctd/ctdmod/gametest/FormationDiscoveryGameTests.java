package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.FormationGameTests.*;
import static net.ctd.ctdmod.gametest.FormationScene.*;

import java.util.*;

import net.ctd.ctdmod.blockentity.formation.*;
import net.ctd.ctdmod.core.definition.*;
import net.ctd.ctdmod.formation.*;
import net.ctd.ctdmod.formation.breach.FormationBreach;
import net.ctd.ctdmod.items.formation.*;
import net.ctd.ctdmod.minigame.*;
import net.ctd.ctdmod.village.FormationTrades;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

/** How the formations are discovered. Every draw has a fixed seed. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FormationDiscoveryGameTests {
    private static final ResourceKey<Formation> START = formation("qi_gathering"), PRISON = formation("five_elements_prison"),
            BLOOD = formation("blood_sacrifice"), EXTERMINATION = formation("immortal_extermination"), SOURCE = formation("spirit_source");

    private static ServerPlayer ignorant(FormationScene s, String role, FormationLevel mastery, BlockPos at) {
        ServerPlayer p = s.player(role, mastery, at);
        FormationKnowledge.set(p, Set.of());
        return p;
    }

    private static Registry<Formation> all(FormationScene s) { return s.level.registryAccess().registryOrThrow(CTDRegistries.FORMATION); }
    private static int count(ServerPlayer p) { return FormationKnowledge.of(p).found().size(); }
    private static int held(ServerPlayer p, ItemLike item) { return p.getInventory().countItem(item.asItem()); }

    private static ItemStack read(ServerPlayer p, ItemStack manuscript) {
        p.setItemInHand(InteractionHand.MAIN_HAND, manuscript);
        manuscript.use(p.level(), p, InteractionHand.MAIN_HAND);
        boolean reads = p.isUsingItem();
        p.stopUsingItem();
        return reads ? manuscript.finishUsingItem(p.level(), p) : manuscript;
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void manuscriptTeachesOnce(GameTestHelper h) {
        play(h, "read", s -> {
            ServerPlayer p = ignorant(s, "reader", FormationLevel.NOVICE, INSIDE);
            check(h, FormationKnowledge.knows(p, START) && count(p) == 1, "only the first one is known at the start");
            check(h, read(p, FormationManuscriptItem.of(PRISON)).isEmpty() && FormationKnowledge.knows(p, PRISON), "learned, and the manuscript is dust");
            check(h, !read(p, FormationManuscriptItem.of(PRISON)).isEmpty(), "a known one is kept");
            check(h, read(p, FormationManuscriptItem.of(SOURCE)).isEmpty() && FormationKnowledge.knows(p, SOURCE), "the level does not matter to read");
            check(h, !FormationKnowledge.masters(p, SOURCE) && FormationKnowledge.masters(p, PRISON), "but it does to use it");
            check(h, !read(p, FormationManuscriptItem.of(formation("gone"))).isEmpty(), "a faded one is of no use");
            check(h, count(p) == 3, "three in all, " + count(p));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void unknownFormationCannotBeLaid(GameTestHelper h) {
        play(h, "lay", s -> {
            ServerPlayer p = ignorant(s, "owner", FormationLevel.GRANDMASTER, INSIDE);
            check(h, !s.core(p, PRISON, CORE).hasPlan(), "the core refuses the plan");
            check(h, s.core(p, START, CORE).hasPlan(), "not the one of the start");
            s.clear();
            check(h, !draws(s, p), "nor is the rune drawn");
            FormationKnowledge.learn(p, PRISON);
            check(h, s.core(p, PRISON, CORE).hasPlan(), "the core takes it once known");
            s.clear();
            check(h, draws(s, p), "and the rune is drawn");
            FormationKnowledge.set(p, Set.of());
            p.setGameMode(GameType.CREATIVE);
            check(h, s.core(p, PRISON, CORE).hasPlan(), "never refused in creative");
        });
    }

    /** Tries to draw the central rune for free, and removes it. */
    private static boolean draws(FormationScene s, ServerPlayer p) {
        BlockPos floor = s.at(CORE).below();
        s.level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        ItemStack plan = FormationPlanItem.planOf(PRISON);
        p.setItemInHand(InteractionHand.MAIN_HAND, plan);
        RuneCost free = new RuneCost() {
            @Override public Optional<net.minecraft.network.chat.Component> problem(ServerPlayer player) { return Optional.empty(); }
            @Override public void pay(ServerPlayer player) { }
        };
        RuneDrawing.draw(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(floor.above()), Direction.UP, floor, false)), plan, free);
        boolean drawn = s.level.getBlockEntity(floor.above()) instanceof FormationCenterRuneEntity;
        s.level.setBlockAndUpdate(floor.above(), Blocks.AIR.defaultBlockState());
        return drawn;
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void breachTeachesTheFormation(GameTestHelper h) {
        play(h, "breach", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.ADVANCED, INSIDE);
            ServerPlayer enemy = ignorant(s, "enemy", FormationLevel.ADVANCED, INSIDE_TOO);
            FormationRunner f = s.run(owner, PRISON, CORE, 3);
            enemy.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            net.ctd.ctdmod.data.CultivationData full = new net.ctd.ctdmod.data.CultivationData(1000, 1000, 40);
            for (BlockPos corner : f.shape().corners()) {
                if (MiniGameManager.isPlaying(enemy)) break;
                enemy.setData(net.ctd.ctdmod.data.CTDAttachments.CULTIVATION, full);
                FormationBreach.useCorner(s.level, corner, enemy);
            }
            MiniGameSession session = MiniGameManager.sessionOf(enemy);
            check(h, session != null, "one of the corners is the eye");
            check(h, !FormationKnowledge.knows(enemy, PRISON), "trying is not enough");
            session.host().onMiniGameEnd(session, MiniGameEndReason.COMPLETED);
            check(h, f.isBreached() && FormationKnowledge.knows(enemy, PRISON) && count(enemy) == 2, "breaching it teaches it");
            session.host().onMiniGameEnd(session, MiniGameEndReason.COMPLETED);
            check(h, count(enemy) == 2, "once");
            MiniGameManager.leave(enemy);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void olderFormationTeachesItsOwner(GameTestHelper h) {
        play(h, "older", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.ADVANCED, INSIDE);
            FormationCoreEntity core = (FormationCoreEntity) s.level.getBlockEntity(s.run(owner, PRISON, CORE, 3).core());
            FormationKnowledge.set(owner, Set.of());
            s.ticks(40);
            check(h, core.runner().isActive() && !FormationKnowledge.knows(owner, PRISON), "a new one teaches nothing");
            CompoundTag saved = core.saveWithoutMetadata(s.level.registryAccess());
            core.loadWithComponents(saved, s.level.registryAccess());
            s.ticks(40);
            check(h, !FormationKnowledge.knows(owner, PRISON), "not even once saved");
            check(h, saved.contains("OwnerTaught"), "what tells the new ones");
            saved.remove("OwnerTaught");
            core.loadWithComponents(saved, s.level.registryAccess());
            s.ticks(40);
            check(h, core.runner().isActive() && FormationKnowledge.knows(owner, PRISON), "one from before does, and goes on");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void knowledgeOutlivesDeath(GameTestHelper h) {
        play(h, "death", s -> {
            ServerPlayer p = ignorant(s, "dead", FormationLevel.NOVICE, INSIDE);
            FormationKnowledge.learn(p, PRISON);
            ServerPlayer again = s.player("again", FormationLevel.NOVICE, INSIDE);
            FormationKnowledge.set(again, Set.of());
            again.restoreFrom(p, false);
            check(h, FormationKnowledge.knows(again, PRISON), "still known");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void chestsGiveUnknownFormationsFirst(GameTestHelper h) {
        play(h, "loot", s -> {
            ServerPlayer p = ignorant(s, "finder", FormationLevel.NOVICE, INSIDE);
            RegistryAccess registries = s.level.registryAccess();
            DiscoveryRules rules = DiscoveryRules.of(registries);
            Set<ResourceKey<Formation>> given = new HashSet<>(rules.knownAtStart());
            for (DiscoveryRules.Place place : rules.places()) {
                check(h, !rules.givenBy(place, registries).isEmpty(), place.name().getString() + " gives something");
                given.addAll(rules.givenBy(place, registries));
                for (ResourceLocation table : place.lootTables()) {
                    check(h, table(s, table) != LootTable.EMPTY, table + " is a table of the game");
                    int found = 0;
                    int chests = 300;
                    for (int seed = 1; seed <= chests; seed++) {
                        List<ItemStack> manuscripts = manuscripts(s, p, table, seed);
                        found += manuscripts.size();
                        manuscripts.forEach(one -> check(h, rules.givenBy(place, registries).contains(FormationPlanItem.formationOf(one)), table + " gives " + one));
                    }
                    check(h, Math.abs(found - place.chance() * chests) < (place.chance() == 1 ? 1 : 30), table + " gives " + found + " of " + chests);
                }
            }
            check(h, given.equals(all(s).registryKeySet()), "every formation can be found, missing " + all(s).registryKeySet().stream().filter(key -> !given.contains(key)).toList());
            check(h, manuscripts(s, p, ResourceLocation.withDefaultNamespace("chests/village/village_temple"), 1).isEmpty(), "nothing elsewhere");

            Set<ResourceKey<Formation>> most = new HashSet<>(all(s).registryKeySet());
            most.remove(PRISON);
            FormationKnowledge.set(p, most);
            List<ResourceKey<Formation>> novice = rules.givenBy(rules.places().getFirst(), registries);
            for (int seed = 0; seed < 50; seed++) check(h, ManuscriptLoot.draw(novice, p, RandomSource.create(seed)).equals(Optional.of(PRISON)), "the one they miss");
            FormationKnowledge.set(p, all(s).registryKeySet());
            check(h, ManuscriptLoot.draw(novice, p, RandomSource.create(1)).isPresent(), "still one for a friend when they know them all");
            check(h, ManuscriptLoot.draw(novice, null, RandomSource.create(1)).isPresent(), "also when nobody opened it");
        });
    }

    private static LootTable table(FormationScene s, ResourceLocation id) {
        return s.level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
    }

    private static List<ItemStack> manuscripts(FormationScene s, ServerPlayer finder, ResourceLocation table, long seed) {
        LootParams.Builder params = new LootParams.Builder(s.level).withParameter(LootContextParams.ORIGIN, finder.position());
        boolean boss = table.getPath().startsWith("entities/");
        if (boss) {
            params.withParameter(LootContextParams.THIS_ENTITY, EntityType.WITHER.create(s.level))
                    .withParameter(LootContextParams.DAMAGE_SOURCE, s.level.damageSources().playerAttack(finder))
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, finder);
        } else {
            params.withParameter(LootContextParams.THIS_ENTITY, finder);
        }
        return table(s, table).getRandomItems(params.create(boss ? LootContextParamSets.ENTITY : LootContextParamSets.CHEST), seed).stream()
                .filter(stack -> stack.getItem() instanceof FormationManuscriptItem).toList();
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void copyIsPaidOnce(GameTestHelper h) {
        play(h, "copy", s -> {
            ServerPlayer p = ignorant(s, "writer", FormationLevel.NOVICE, INSIDE);
            p.getInventory().clearContent();
            Item manuscript = CTDItems.FORMATION_MANUSCRIPT.asItem();
            Item crystal = CTDItems.SPIRIT_CRYSTAL.asItem();
            p.getInventory().add(new ItemStack(Items.PAPER, 3));
            p.getInventory().add(new ItemStack(Items.INK_SAC, 3));
            p.getInventory().add(new ItemStack(crystal, 3));
            ManuscriptCopy.write(p, BLOOD);
            check(h, held(p, manuscript) == 0 && held(p, Items.PAPER) == 3, "not one they do not know");
            FormationKnowledge.set(p, Set.of(PRISON, BLOOD));
            ManuscriptCopy.write(p, BLOOD);
            check(h, held(p, manuscript) == 0 && held(p, crystal) == 3, "not one over their level");
            ManuscriptCopy.write(p, PRISON);
            check(h, held(p, manuscript) == 1 && held(p, Items.PAPER) == 2 && held(p, Items.INK_SAC) == 2 && held(p, crystal) == 2, "one of each for a novice one");
            FormationProgress.setLevel(p, FormationLevel.INTERMEDIATE);
            ManuscriptCopy.write(p, BLOOD);
            check(h, held(p, manuscript) == 2 && held(p, crystal) == 0, "two crystals for an intermediate one");
            ManuscriptCopy.write(p, PRISON);
            check(h, held(p, manuscript) == 2 && held(p, Items.PAPER) == 1 && held(p, Items.INK_SAC) == 1, "nothing is taken when a crystal is missing");
            FormationProgress.setLevel(p, FormationLevel.GRANDMASTER);
            check(h, ManuscriptCopy.cost(p, EXTERMINATION).get(crystal) == 8 && ManuscriptCopy.cost(p, formation("great_protection")).get(crystal) == 4, "4 then 8 for the others");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void merchantsSellTheEasyOnes(GameTestHelper h) {
        play(h, "trade", s -> {
            Villager merchant = s.mob(EntityType.VILLAGER, INSIDE);
            check(h, sold(h, merchant, VillagerTrades.TRADES.get(VillagerProfession.LIBRARIAN).get(3), FormationLevel.NOVICE, 24, s) == 1, "a librarian of level 3 may sell one");
            check(h, sold(h, merchant, VillagerTrades.TRADES.get(VillagerProfession.LIBRARIAN).get(5), FormationLevel.INTERMEDIATE, 48, s) == 1, "and one of level 5");
            check(h, sold(h, merchant, VillagerTrades.WANDERING_TRADER_TRADES.get(2), FormationLevel.NOVICE, 32, s) == 1, "the wandering trader too");
            check(h, sold(h, merchant, VillagerTrades.WANDERING_TRADER_TRADES.get(1), FormationLevel.NOVICE, 32, s) == 0, "as a rare offer");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void commandsAreUnderCtd(GameTestHelper h) {
        play(h, "command", s -> {
            var commands = s.level.getServer().getCommands();
            var roots = commands.getDispatcher().getRoot();
            check(h, roots.getChild("formation") == null && roots.getChild("cultivation") == null, "nothing beside /ctd");
            ServerPlayer p = ignorant(s, "admin", FormationLevel.NOVICE, INSIDE);
            var admin = p.createCommandSourceStack().withPermission(2);
            commands.performPrefixedCommand(admin, "ctd formation learn ctdmod:five_elements_prison");
            check(h, FormationKnowledge.knows(p, PRISON) && count(p) == 2, "learns one");
            commands.performPrefixedCommand(admin, "ctd formation learn all");
            check(h, count(p) == all(s).size(), "learns all");
            commands.performPrefixedCommand(admin, "ctd formation forget all");
            check(h, count(p) == 1, "forgets all but the first one");
            commands.performPrefixedCommand(admin, "ctd formation level 3");
            check(h, FormationProgress.levelOf(p) == FormationLevel.ADVANCED, "sets the level");
            commands.performPrefixedCommand(admin, "ctd cultivation realm 3");
            check(h, net.ctd.ctdmod.data.CultivationTier.getTierIndexFromSublevel(p.getData(net.ctd.ctdmod.data.CTDAttachments.CULTIVATION).level()) == 3, "gives a realm");
            commands.performPrefixedCommand(p.createCommandSourceStack().withPermission(0), "ctd formation level 1");
            check(h, FormationProgress.levelOf(p) == FormationLevel.ADVANCED, "only for operators");
        });
    }

    /** How many of these offers are manuscripts, which must have this level and this price. */
    private static int sold(GameTestHelper h, Villager merchant, VillagerTrades.ItemListing[] listings, FormationLevel level, int emeralds, FormationScene s) {
        int sold = 0;
        for (VillagerTrades.ItemListing listing : listings) {
            for (int seed = 0; seed < 20; seed++) {
                // The maps of the game would look for a building
                if (!listing.getClass().getName().startsWith(FormationTrades.class.getName())) break;
                MerchantOffer offer = listing.getOffer(merchant, RandomSource.create(seed));
                ResourceKey<Formation> formation = FormationPlanItem.formationOf(offer.getResult());
                check(h, all(s).get(formation).minLevel() == level && !formation.equals(START), "sells " + formation.location());
                check(h, offer.getCostA().is(Items.EMERALD) && offer.getCostA().getCount() == emeralds && offer.getMaxUses() == 1, "for " + offer.getCostA());
                if (seed == 0) sold++;
            }
        }
        return sold;
    }
}
