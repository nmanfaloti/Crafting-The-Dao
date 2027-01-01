package net.ctd.ctdmod.gametest;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.gametest.MurimFolkGameTests.Hamlet;
import net.ctd.ctdmod.village.murim.duel.DuelRules;
import net.ctd.ctdmod.village.murim.duel.Duels;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.ctd.ctdmod.village.murim.notable.Notables;
import net.ctd.ctdmod.village.murim.notable.Tenant;
import net.ctd.ctdmod.village.murim.talk.Acquaintances;
import net.ctd.ctdmod.village.murim.talk.AnswerPayload;
import net.ctd.ctdmod.village.murim.talk.Choice;
import net.ctd.ctdmod.village.murim.talk.Dealings;
import net.ctd.ctdmod.village.murim.talk.Lodging;
import net.ctd.ctdmod.village.murim.talk.Scene;
import net.ctd.ctdmod.village.murim.talk.TalkScript;
import net.ctd.ctdmod.village.murim.talk.Talks;
import net.ctd.ctdmod.village.murim.talk.Treasures;
import net.ctd.ctdmod.village.murim.talk.reply.Secret;
import net.ctd.ctdmod.village.murim.talk.site.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Those everybody knows in the villages of the murim, what they say and the duels: see docs/specs/villages-de-sectes.md. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class MurimTalkGameTests {
    private static final List<String> LANGUAGES = List.of("fr_fr", "en_us");
    private static final int DAY = 24000;

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name);
    }

    private static void check(GameTestHelper h, boolean isRight, String otherwise) {
        if (!isRight) {
            h.fail(otherwise);
        }
    }

    private static JsonObject read(String file) {
        return JsonParser.parseReader(new InputStreamReader(MurimTalkGameTests.class.getResourceAsStream(file), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Tag write(Village village, ServerLevel level) {
        return Village.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), village).getOrThrow();
    }

    private static Village again(Village village, ServerLevel level) {
        return Village.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), write(village, level)).getOrThrow();
    }

    /** A dojo and an inn, by day. */
    private static void village(GameTestHelper h, Consumer<Hamlet> then) {
        Hamlet.build(h, at -> List.of(Hamlet.placed("dojo", 1, at), Hamlet.placed("inn", 0, at.south(40))), hamlet -> {
            h.getLevel().setDayTime(3000);
            then.accept(hamlet);
        });
    }

    private static void end(GameTestHelper h, Hamlet hamlet, ServerPlayer... players) {
        for (ServerPlayer player : players) {
            leave(player);
            player.discard();
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        hamlet.clear();
        h.succeed();
    }

    /** Goes on as soon as it is so, and fails if it is not by then. */
    private static void when(GameTestHelper h, int ticks, BooleanSupplier isSo, Supplier<String> otherwise, Runnable then) {
        if (isSo.getAsBoolean()) {
            then.run();
            return;
        }
        check(h, ticks > 0, otherwise.get());
        after(h, 1, () -> when(h, ticks - 1, isSo, otherwise, then));
    }

    private static ServerPlayer player(GameTestHelper h, LivingEntity near) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.moveTo(near.position().add(1, 0, 0));
        return player;
    }

    private static Villager notable(Hamlet hamlet, String role) {
        Notables.create(hamlet.level(), hamlet.village(), VillageLife.of(hamlet.level().registryAccess()), id(role), door(hamlet));
        return known(hamlet, role).getFirst();
    }

    private static BlockPos door(Hamlet hamlet) {
        return hamlet.village().houses().getLast().before(0);
    }

    private static List<Villager> known(Hamlet hamlet, String role) {
        return hamlet.residents().stream().filter(one -> Notables.role(one).filter(id(role)::equals).isPresent()).toList();
    }

    private static Choice choice(ServerPlayer player, int number) {
        return Talks.choices(player).get(number);
    }

    private static void answer(ServerPlayer player, int number) {
        Talks.answer(player, Talks.page(player), number);
    }

    private static void leave(ServerPlayer player) {
        answer(player, AnswerPayload.LEAVES);
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    // ------------------------------------------------------------------ what is written
    /** Whatever can be said is in both languages, and the pages lead somewhere. */
    @GameTest(template = "empty")
    public static void everythingIsWrittenInBothLanguages(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        Set<String> keys = new HashSet<>();
        for (var script : registries.registryOrThrow(CTDRegistries.TALK).entrySet()) {
            JsonObject pages = read("/data/ctdmod/ctdmod/talk/" + script.getKey().location().getPath() + ".json");
            check(h, pages.has(TalkScript.START), script.getKey() + " has no beginning");
            for (var page : pages.entrySet()) {
                page.getValue().getAsJsonObject().getAsJsonArray("says").forEach(line -> keys.addAll(versions(line.getAsJsonObject())));
                page.getValue().getAsJsonObject().getAsJsonArray("replies").forEach(each -> {
                    JsonObject reply = each.getAsJsonObject();
                    for (String name : List.of("to", "then")) {
                        check(h, !reply.has(name) || pages.has(reply.get(name).getAsString()), "No page for " + reply);
                    }
                    for (String name : List.of("text", "more", "nothing", "given", "full", "sold")) {
                        if (reply.has(name) && reply.getAsJsonPrimitive(name).isString()) {
                            keys.add(reply.get(name).getAsString());
                        }
                    }
                    for (String name : List.of("truth", "lie")) {
                        if (reply.has(name)) {
                            keys.addAll(versions(reply.getAsJsonObject(name)));
                        }
                    }
                });
            }
        }
        registries.registryOrThrow(CTDRegistries.VILLAGE_NOTABLE).entrySet().forEach(one -> {
            keys.add(Notable.key(one.getKey().location()));
            keys.addAll(TalkScript.versions(Notable.key(one.getKey().location()) + ".name", one.getValue().names()));
            check(h, TalkScript.of(registries, one.getValue().talk()).isPresent(), one.getKey() + " has nothing to say");
            for (String cut : List.of("plain", "warm", "light")) {
                for (String sex : List.of("man", "woman")) {
                    String name = one.getKey().location().getPath() + "_" + cut + "_" + sex;
                    check(h, MurimTalkGameTests.class.getResource("/assets/ctdmod/outfits/village/" + name + ".json") != null, "No clothes: " + name);
                }
            }
        });
        var structures = registries.registryOrThrow(Registries.STRUCTURE);
        structures.holders().filter(kind -> kind.is(Site.TOLD)).forEach(kind -> {
            String word = new Site(kind.key().location(), BlockPos.ZERO, 0).word(registries);
            keys.add("site." + word);
            keys.addAll(TalkScript.versions("rumor." + word, 2));
        });
        List.of("missing", "lodged", "told_all", "knows_nothing", "sold", "too_late").forEach(name -> keys.add("talk.ctdmod." + name));
        List.of("north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west").forEach(name -> keys.add("way.ctdmod." + name));
        List.of("near", "hour", "half_day", "day").forEach(name -> keys.add("walk.ctdmod." + name));
        check(h, keys.size() > 200, "Only " + keys.size() + " lines");
        for (String language : LANGUAGES) {
            JsonObject words = read("/assets/ctdmod/lang/" + language + ".json");
            check(h, keys.stream().allMatch(words::has), language + " lacks " + keys.stream().filter(key -> !words.has(key)).toList());
        }
        h.succeed();
    }

    private static List<String> versions(JsonObject line) {
        return TalkScript.versions(line.get("text").getAsString(), line.has("versions") ? line.get("versions").getAsInt() : 1);
    }

    // ------------------------------------------------------------------ who is there
    /** The innkeeper is at the inn, comes back once after the time it takes, and is the same after the world was closed. */
    @GameTest(template = "empty", batch = "murim_talk_notables", timeoutTicks = 400)
    public static void theInnkeeperIsReplacedOnce(GameTestHelper h) {
        village(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Village village = hamlet.village();
            Villages.live(level, village);
            Villages.live(level, village);
            List<Villager> first = known(hamlet, "innkeeper");
            check(h, first.size() == 1, first.size() + " innkeepers");
            check(h, village.houses().getLast().box().isInside(first.getFirst().blockPosition()), "Not in the inn: " + first.getFirst().blockPosition());
            check(h, known(hamlet, "dealer").isEmpty() && known(hamlet, "storyteller").isEmpty(), "There is no place for the others");
            Tenant kept = again(village, level).tenant(id("innkeeper")).orElseThrow();
            check(h, kept.who().equals(first.getFirst().getUUID()) && kept.lost().isEmpty(), "It is forgotten");
            after(h, 60, () -> {
                BlockPos at = first.getFirst().blockPosition();
                check(h, village.houses().getLast().box().isInside(at), "They left the inn: " + at);
                first.getFirst().discard();
                Villages.live(level, village);
                check(h, known(hamlet, "innkeeper").isEmpty() && village.tenant(id("innkeeper")).orElseThrow().lost().isPresent(), "They are replaced at once");
                long passed = VillageLife.of(level.registryAccess()).newcomers().resident();
                ((ServerLevelData) level.getLevelData()).setGameTime(level.getGameTime() + passed);
                Villages.live(level, village);
                Villages.live(level, village);
                check(h, known(hamlet, "innkeeper").size() == 1, known(hamlet, "innkeeper").size() + " innkeepers after a week");
                end(h, hamlet);
            });
        });
    }

    private static void after(GameTestHelper h, int ticks, Runnable what) {
        MurimFolkGameTests.after(h, ticks, what);
    }

    /** Two days out of seven where they do not live, in any village. */
    @GameTest(template = "empty")
    public static void theDealerPassesTwoDaysAWeek(GameTestHelper h) {
        Notable.Passing rule = Notable.of(h.getLevel().registryAccess(), id("dealer")).flatMap(Notable::passing).orElseThrow();
        for (long village : new long[] {0, 7, -12345, Long.MAX_VALUE}) {
            int days = 0;
            for (int day = 0; day < 70; day++) {
                days += rule.isDue(village, day) ? 1 : 0;
            }
            check(h, days == 20, days + " days out of 70");
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ what they do
    /** Nothing is paid for nothing, nothing is given for nothing, and nobody hears from afar. */
    @GameTest(template = "empty", batch = "murim_talk_innkeeper", timeoutTicks = 400)
    public static void theInnkeeperIsFair(GameTestHelper h) {
        village(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Village village = hamlet.village();
            Villager host = notable(hamlet, "innkeeper");
            ServerPlayer player = player(h, host);
            check(h, Talks.begin(player, host) && Talks.choices(player).size() == 4, "They say nothing");
            answer(player, 0);
            check(h, Talks.choices(player).size() == 5, "The menu has " + Talks.choices(player).size() + " lines");
            Choice meal = choice(player, 0);
            answer(player, 0);
            check(h, count(player, meal.icon().getItem()) == 0, "A meal for nothing");
            player.getInventory().add(new ItemStack(Items.EMERALD, 20));
            int old = Talks.page(player);
            answer(player, 0);
            int left = 20 - meal.price().orElseThrow().count();
            check(h, count(player, meal.icon().getItem()) == 1 && count(player, Items.EMERALD) == left, "Paid " + (20 - count(player, Items.EMERALD)));
            Talks.answer(player, old, 0);
            check(h, count(player, Items.EMERALD) == left, "An old page is still answered");
            // Every bed once, then no more
            answer(player, 3);
            int beds = village.watch().rooms(level, village.houses().getLast()).beds().size();
            check(h, beds > 1, beds + " beds");
            answer(player, 1);
            left -= 5;
            BlockPos bed = Lodging.bed(village, player).orElseThrow();
            check(h, count(player, Items.EMERALD) == left, "The room costs something else");
            answer(player, 1);
            check(h, count(player, Items.EMERALD) == left && village.dealings().leases().size() == 1, "Two beds for one");
            check(h, level.getPoiManager().getFreeTickets(bed) == 0, "Someone may take the bed");
            ServerPlayer other = player(h, host);
            other.getInventory().add(new ItemStack(Items.EMERALD, 64));
            for (int i = 1; i <= beds; i++) {
                Lodging.free(level, village, village.houses().getLast(), host).ifPresent(free -> Lodging.let(level, village, free, new FakePlayer(level, new GameProfile(UUID.randomUUID(), "guest"))));
            }
            check(h, village.dealings().leases().size() == beds, "Two in a bed");
            Talks.begin(other, host);
            answer(other, 1);
            check(h, count(other, Items.EMERALD) == 64 && Lodging.bed(village, other).isEmpty(), "Paid for no bed");
            check(h, again(village, level).dealings().leases().equals(village.dealings().leases()), "The beds are forgotten");
            // Too far
            player.moveTo(host.position().add(12, 0, 0));
            answer(player, 0);
            check(h, Talks.choices(player).isEmpty() && !Talks.begin(player, host), "They hear from afar");
            // In the morning they are free again
            level.setDayTime(DAY + 1500);
            village.dealings().look(level, village, VillageLife.of(level.registryAccess()));
            check(h, village.dealings().leases().isEmpty() && level.getPoiManager().getFreeTickets(bed) == 1, "The beds are never free again");
            Lodging.refresh(player);
            check(h, player.hasEffect(CTDMobEffects.QI_SPRING), "A night does no good");
            level.setDayTime(3000);
            end(h, hamlet, player, other);
        });
    }

    private static List<Site> sites(BlockPos from) {
        return List.of(new Site(id("sky_temple"), from.offset(1000, 0, -1000), 1), new Site(id("large_temperate_village"), from.offset(0, 0, 600), 2), new Site(id("medium_temperate_village"), from.offset(-300, 0, 0), 3));
    }

    /** The way is the true one, and the free story of a day is the same until the next one. */
    @GameTest(template = "empty", batch = "murim_talk_storyteller", timeoutTicks = 400)
    public static void theStorytellerTellsTheTruth(GameTestHelper h) {
        BlockPos from = new BlockPos(10, 70, 20);
        Map.of("north", from.north(500), "south", from.south(500), "east", from.east(500), "west", from.west(500), "north_east", from.offset(400, 9, -390), "south_west", from.offset(-400, 0, 390),
                "north_west", from.offset(-400, 0, -420), "south_east", from.offset(400, 0, 420)).forEach((way, to) -> check(h, Site.way(from, to).equals(way), to + " is not to the " + Site.way(from, to)));
        check(h, Site.walk(from, from.east(200)).equals("near") && Site.walk(from, from.east(2900)).equals("day"), "The distances are wrong");
        village(h, hamlet -> {
            Villager one = notable(hamlet, "storyteller");
            ServerPlayer player = player(h, one);
            Village village = hamlet.village();
            village.dealings().sites(sites(one.blockPosition()));
            Set<String> told = village.dealings().told(player, 0);
            Talks.begin(player, one);
            check(h, choice(player, 0).price().isEmpty(), "The first one costs something");
            answer(player, 0);
            String first = told.iterator().next();
            answer(player, 0);
            check(h, told.size() == 1, "The free story changes");
            check(h, choice(player, 1).price().isPresent() && told.contains(first), "The next one is free");
            answer(player, 1);
            check(h, told.size() == 1, "A story for nothing");
            player.getInventory().add(new ItemStack(Items.EMERALD, 64));
            answer(player, 0);
            answer(player, 1);
            answer(player, 1);
            check(h, told.size() == 3 && count(player, Items.EMERALD) == 58, told.size() + " stories for " + (64 - count(player, Items.EMERALD)));
            answer(player, 1);
            check(h, choice(player, 1).refusal().isPresent() && count(player, Items.EMERALD) == 58, "Paid for no story");
            check(h, again(village, h.getLevel()).dealings().sites().equals(village.dealings().sites()), "The places are forgotten");
            end(h, hamlet, player);
        });
    }

    /** One lie out of five, always with something strange in it; the same all day long, and paid once. */
    @GameTest(template = "empty", batch = "murim_talk_beggar", timeoutTicks = 400)
    public static void theBeggarLiesNowAndThen(GameTestHelper h) {
        village(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Villager one = notable(hamlet, "beggar");
            ServerPlayer player = player(h, one);
            Village village = hamlet.village();
            village.dealings().sites(sites(one.blockPosition()));
            Scene scene = new Scene(level, player, one, village);
            List<Secret> secrets = TalkScript.of(level.registryAccess(), id("beggar")).orElseThrow().pages().get(TalkScript.START).replies().stream().filter(Secret.class::isInstance).map(Secret.class::cast).toList();
            check(h, secrets.size() == 3, secrets.size() + " secrets");
            int lies = 0;
            int days = 2000;
            for (int day = 0; day < days; day++) {
                Secret.Told told = secrets.get(1).today(scene, day).orElseThrow();
                double far = Math.sqrt(told.at().atY(0).distSqr(told.site().at().atY(0)));
                check(h, told.site().structure().equals(id("sky_temple")), "Not a ruin");
                check(h, told.isLie() == told.line().contains(".lie.") && (told.isLie() ? far > 400 : far <= 31), told + " is " + far + " away");
                lies += told.isLie() ? 1 : 0;
                check(h, told.equals(secrets.get(1).today(scene, day).orElseThrow()), "It changes in the day");
            }
            check(h, Math.abs(lies - days / 5) < days / 20, lies + " lies in " + days + " days");
            Notable.Passing rule = Notable.of(level.registryAccess(), id("dealer")).flatMap(Notable::passing).orElseThrow();
            for (int day = 0; day < 14; day++) {
                Secret.Told told = secrets.get(2).today(scene, day).orElseThrow();
                check(h, told.site().chunk() == 2 || rule.isDue(3, day), "No dealer there on day " + day);
            }
            player.getInventory().add(new ItemStack(Items.EMERALD, 20));
            Talks.begin(player, one);
            answer(player, 1);
            check(h, count(player, Items.EMERALD) == 12, "Paid " + (20 - count(player, Items.EMERALD)));
            answer(player, 1);
            answer(player, 1);
            check(h, count(player, Items.EMERALD) == 12, "Paid twice for the same secret");
            end(h, hamlet, player);
        });
    }

    /** One of each family and one more, for whoever comes first; all new after a week, and kept with the world. */
    @GameTest(template = "empty", batch = "murim_talk_dealer", timeoutTicks = 400)
    public static void theDealerHasOneOfEach(GameTestHelper h) {
        village(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Village village = hamlet.village();
            Villager one = notable(hamlet, "dealer");
            ServerPlayer first = player(h, one);
            ServerPlayer second = player(h, one);
            first.getInventory().add(CTDItems.SPIRIT_CRYSTAL.stack(64));
            second.getInventory().add(CTDItems.SPIRIT_CRYSTAL.stack(64));
            Talks.begin(first, one);
            Talks.begin(second, one);
            check(h, Talks.choices(first).size() == 6, Talks.choices(first).size() + " choices");
            Dealings.Ware ware = village.dealings().stock().orElseThrow().wares().getFirst();
            answer(first, 0);
            check(h, count(first, CTDItems.SPIRIT_CRYSTAL.asItem()) == 64 - ware.price().count() && count(first, ware.stack().getItem()) == ware.stack().getCount(), "The first one is not served");
            answer(second, 0);
            check(h, count(second, CTDItems.SPIRIT_CRYSTAL.asItem()) == 64 && count(second, ware.stack().getItem()) == 0, "Sold twice");
            check(h, choice(second, 0).refusal().isPresent(), "It is still for sale");
            Dealings.Stock kept = again(village, level).dealings().stock().orElseThrow();
            Dealings.Stock now = village.dealings().stock().orElseThrow();
            check(h, kept.round() == now.round() && kept.wares().getFirst().isSold() && kept.wares().size() == now.wares().size() && ItemStack.matches(kept.wares().getLast().stack(), now.wares().getLast().stack()), "The wares are forgotten");
            int changes = 0;
            for (int day = 0; day < 28; day++) {
                level.setDayTime((long) day * DAY + 3000);
                long before = village.dealings().stock().orElseThrow().round();
                changes += Treasures.stock(level, village, 1, 7).round() == before ? 0 : 1;
            }
            check(h, changes >= 3 && changes <= 4, changes + " changes in four weeks");
            level.setDayTime(3000);
            end(h, hamlet, first, second);
        });
    }

    /** Every line of the treasures can be made, and is of something that exists. */
    @GameTest(template = "empty")
    public static void theTreasuresExist(GameTestHelper h) {
        var families = h.getLevel().registryAccess().registryOrThrow(CTDRegistries.TREASURE);
        check(h, families.size() == 4, families.size() + " families");
        families.forEach(family -> family.entries().forEach(entry -> {
            check(h, entry.price().item() == CTDItems.SPIRIT_CRYSTAL.asItem(), "Paid in " + entry.price());
            entry.item().ifPresent(stack -> check(h, !stack.isEmpty() && BuiltInRegistries.ITEM.containsKey(BuiltInRegistries.ITEM.getKey(stack.getItem())), "No " + stack));
            entry.loot().ifPresent(table -> check(h, MurimTalkGameTests.class.getResource("/data/ctdmod/loot_table/" + table.getPath() + ".json") != null, "No " + table));
        }));
        h.succeed();
    }

    // ------------------------------------------------------------------ the duel
    private static void place(LivingEntity one, Hamlet hamlet) {
        List<BlockPos> court = hamlet.village().watch().rooms(hamlet.level(), hamlet.village().houses().getFirst()).court();
        one.moveTo(Vec3.atBottomCenterOf(court.get(court.size() / 2)));
    }

    /** Whatever the blow, one heart is left; both are healed, there is no grudge, and the player is respected. */
    @GameTest(template = "empty", batch = "murim_talk_duel", timeoutTicks = 600)
    public static void nobodyDiesInADuel(GameTestHelper h) {
        village(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Village village = hamlet.village();
            DuelRules rules = VillageLife.of(level.registryAccess()).duel();
            List<WanderingCultivator> members = village.members(level);
            WanderingCultivator rival = members.getFirst();
            WanderingCultivator third = members.get(1);
            place(rival, hamlet);
            ServerPlayer player = player(h, rival);
            check(h, Talks.begin(player, rival), "They say nothing");
            answer(player, 0);
            check(h, Duels.isBusy(rival) && Talks.choices(player).isEmpty(), "No duel: " + Duels.refusal(level, village, rival, player));
            check(h, Duels.refusal(level, village, third, player).isPresent(), "Two duels at once");
            player.hurt(level.damageSources().mobAttack(rival), 5);
            check(h, player.getHealth() == player.getMaxHealth(), "They strike before it begins");
            MurimFolkGameTests.every(h, 5, 200, () -> Villages.live(level, village));
            // They may wait for the others to leave the court
            when(h, rules.counts() + 300, () -> rival.getTarget() == player, () -> "It does not begin: busy " + Duels.isBusy(rival) + ", foes " + village.watch().foes() + ", at " + rival.blockPosition() + " and " + player.blockPosition(), () -> {
                float health = third.getHealth();
                third.hurt(level.damageSources().playerAttack(player), 5);
                check(h, third.getHealth() == health && Duels.isBusy(rival), "A blow that goes astray hurts someone who looks on");
                check(h, members.stream().filter(one -> one != rival).allMatch(one -> one.getTarget() == null), "The others fight: " + members.stream().map(one -> one.getTarget() + " " + one.getLastHurtByMob()).toList() + " " + rival.getHealth() + " " + player.getHealth());
                check(h, hamlet.residents().stream().noneMatch(one -> one.getBrain().isActive(Activity.HIDE)), "People hide from a duel");
                rival.invulnerableTime = 0;
                rival.hurt(level.damageSources().playerAttack(player), 10000);
                check(h, rival.isAlive() && rival.getHealth() == rules.left(), "Their health is " + rival.getHealth());
                after(h, 3, () -> {
                    check(h, rival.getHealth() == rival.getMaxHealth() && player.getHealth() == player.getMaxHealth(), "They are not healed");
                    check(h, Acquaintances.of(rival).respects().contains(player.getUUID()) && Acquaintances.of(rival).rested() > level.getGameTime(), "They forget it");
                    after(h, 70, () -> {
                        check(h, !Duels.isBusy(rival) && rival.getTarget() == null && members.stream().allMatch(one -> one.getTarget() == null), "They bear a grudge");
                        check(h, Duels.refusal(level, village, rival, player).isPresent() && Duels.refusal(level, village, third, player).isEmpty() == village.houses().getFirst().distance(third.blockPosition()) <= 3, "They do not rest");
                        end(h, hamlet, player);
                    });
                });
            });
        });
    }

    /** The player cannot die of it either, nor of a fall; someone else ends it without a loser. */
    @GameTest(template = "empty", batch = "murim_talk_duel_lost", timeoutTicks = 900)
    public static void aDuelCanBeLostOrEnded(GameTestHelper h) {
        village(h, hamlet -> {
            ServerLevel level = h.getLevel();
            Village village = hamlet.village();
            DuelRules rules = VillageLife.of(level.registryAccess()).duel();
            List<WanderingCultivator> members = village.members(level);
            WanderingCultivator rival = members.getFirst();
            WanderingCultivator second = members.get(1);
            place(rival, hamlet);
            ServerPlayer player = player(h, rival);
            check(h, Duels.begin(level, village, rival, player), "No duel: " + Duels.refusal(level, village, rival, player));
            when(h, rules.counts() + 300, () -> rival.getTarget() == player, () -> "They do not fight", () -> {
                player.invulnerableTime = 0;
                player.hurt(level.damageSources().fall(), 10000);
                player.invulnerableTime = 0;
                player.hurt(level.damageSources().fall(), 10000);
                check(h, player.isAlive() && player.getHealth() <= rules.left(), "Their health is " + player.getHealth() + " " + Duels.isBusy(player) + " " + rival.getTarget() + " " + members.stream().map(one -> one.getTarget() + " " + one.blockPosition()).toList() + " " + player.blockPosition());
                after(h, 3, () -> {
                    check(h, player.getHealth() == player.getMaxHealth() && !Acquaintances.of(rival).respects().contains(player.getUUID()), "The player is not healed");
                    after(h, 70, () -> {
                        place(second, hamlet);
                        place(player, hamlet);
                        check(h, Duels.begin(level, village, second, player), "No second duel: " + Duels.refusal(level, village, second, player));
                        when(h, rules.counts() + 300, () -> second.getTarget() == player, () -> "They do not fight again", () -> {
                            player.hurt(level.damageSources().mobAttack(rival), 0.5f);
                            after(h, 3, () -> {
                                check(h, second.getTarget() == null && !Acquaintances.of(second).respects().contains(player.getUUID()) && Acquaintances.of(second).rested() == 0, "It goes on");
                                after(h, 70, () -> {
                                    check(h, !Duels.isBusy(second), "It never ends");
                                    end(h, hamlet, player);
                                });
                            });
                        });
                    });
                });
            });
        });
    }
}
