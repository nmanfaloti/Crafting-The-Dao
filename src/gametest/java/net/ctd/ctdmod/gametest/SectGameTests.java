package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.sect.SectMember;
import net.ctd.ctdmod.sect.outfit.Outfit;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.ctd.ctdmod.sect.outfit.SectOutfits;
import net.ctd.ctdmod.sect.weapon.SectWeaponItem;
import net.ctd.ctdmod.sect.weapon.SectWeapons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sects, their members and what they wear: see docs/specs/sect-outfits.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SectGameTests {
    private static final Map<DuelSkill, Integer> PROTECTION = Map.of(DuelSkill.DISCIPLE, 12, DuelSkill.EXPERT, 15, DuelSkill.MASTER, 20);
    private static final Map<DuelSkill, Float> DROPS = Map.of(DuelSkill.DISCIPLE, 0.15f, DuelSkill.EXPERT, 0.10f, DuelSkill.MASTER, 0.05f);

    private static ResourceLocation id(String name) { return ResourceLocation.parse("ctdmod:" + name); }

    private static Holder.Reference<Sect> sect(GameTestHelper h, String name) { return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).getHolderOrThrow(Sect.key(id(name))); }

    private static Holder.Reference<Outfit> outfit(GameTestHelper h, ResourceLocation id) { return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.OUTFIT).getHolderOrThrow(Outfit.key(id)); }

    private static WanderingCultivator member(GameTestHelper h, String sect, String rank) {
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        check(h, Sect.enlist(one, sect(h, sect), rank), rank + " of " + sect);
        return one;
    }

    @GameTest(template = "empty")
    public static void everyRankHasItsOutfit(GameTestHelper h) {
        List<Holder.Reference<Sect>> all = Sect.all(h.getLevel().registryAccess()).toList();
        check(h, all.size() == 10, "ten sects, not " + all.size());
        for (Holder.Reference<Sect> sect : all) {
            sect.value().members().forEach((rank, member) -> {
                String who = rank + " of " + sect.key().location();
                Outfit outfit = outfit(h, member.outfit()).value();
                check(h, outfit.protection().values().stream().mapToInt(Integer::intValue).sum() == PROTECTION.get(member.skill()), "protection of the " + who);
                check(h, outfit.drops() == DROPS.get(member.skill()), "drops of the " + who);
                check(h, outfit.toughness() > 0 == (member.skill() == DuelSkill.MASTER), "toughness of the " + who);
                check(h, outfit.pieces().containsAll(List.of(ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)), "pieces of the " + who);
                check(h, CombatStyles.learnable(h.getLevel().registryAccess()).anyMatch(member.style()::equals), "style of the " + who);
            });
            check(h, sect.value().members().keySet().containsAll(List.of("disciple", "expert", "master")), "ranks of " + sect.key().location());
        }
        check(h, sect(h, "demon_celeste").value().members().get("reaper").skill() == DuelSkill.MASTER, "the elder is as good as a master");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyRankHasItsWeapon(GameTestHelper h) {
        Map<DuelSkill, Float> hurts = Map.of(DuelSkill.DISCIPLE, 7f, DuelSkill.EXPERT, 8f, DuelSkill.MASTER, 9f);
        Set<Integer> codes = new HashSet<>();
        Sect.all(h.getLevel().registryAccess()).forEach(sect -> sect.value().members().forEach((rank, member) -> {
            WanderingCultivator one = member(h, sect.key().location().getPath(), rank);
            String who = rank + " of " + sect.key().location();
            check(h, one.getMainHandItem().getItem() instanceof SectWeaponItem, "weapon of the " + who);
            SectWeaponItem weapon = (SectWeaponItem) one.getMainHandItem().getItem();
            check(h, weapon.make().sect().equals(sect.key().location()) && weapon.make().rank().equals(rank), "that of the " + who + ", not " + weapon);
            check(h, weapon.make().damage() == hurts.get(member.skill()), "damage of the " + who);
            check(h, SpiritWeaponItem.kind(weapon.code()) == weapon.kind() && SpiritWeaponItem.rank(weapon.code()) == WeaponRank.MORTAL, "code of the weapon of the " + who);
            check(h, CombatStyles.of(one.getMainHandItem()).filter(CombatStyles.weapon(member.style())::equals).isPresent(), "the " + who + " can fight with it");
            check(h, member.weapon().orElseThrow().drops() == DROPS.get(member.skill()), "chance to leave it, for the " + who);
            CompoundTag tag = new CompoundTag();
            one.saveWithoutId(tag);
            check(h, tag.getList("HandDropChances", Tag.TAG_FLOAT).getFloat(0) == DROPS.get(member.skill()), "the " + who + " remembers it");
            check(h, codes.add(weapon.code()), "one for the " + who + " alone");
        }));
        check(h, codes.size() == SectWeapons.ALL.size(), "all of them are worn");
        check(h, ForgeWeapons.ALL.stream().noneMatch(item -> codes.contains(item.get().code())), "none is taken for one of the forge");
        h.succeed();
    }

    /** A name that is missing shows as its key: nobody sees it before a player does. */
    @GameTest(template = "empty")
    public static void everyStyleAndArtIsNamed(GameTestHelper h) {
        Set<String> missing = new java.util.TreeSet<>();
        java.util.function.Consumer<String> named = key -> {
            if (!net.minecraft.locale.Language.getInstance().has(key)) {
                missing.add(key);
            }
        };
        CombatStyles.learnable(h.getLevel().registryAccess()).map(style -> "combat_style.ctdmod." + style.replace('/', '.'))
                .forEach(key -> List.of("", ".technique", ".secret", ".trial.master", ".trial.unity", ".unity").forEach(part -> named.accept(key + part)));
        h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SKILL).keySet().forEach(skill -> List.of("", ".desc").forEach(part -> named.accept(skill.toLanguageKey("skill") + part)));
        check(h, missing.isEmpty(), "without a name: " + missing);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theCreativeTabHasEverything(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        List<ItemStack> shown = Stream.concat(SectOutfits.weapons(registries), SectOutfits.outfits(registries)).toList();
        SectWeapons.ALL.forEach(weapon -> check(h, shown.stream().filter(stack -> stack.is(weapon)).count() == 1, "once in the tab: " + weapon.getId()));
        Sect.all(h.getLevel().registryAccess()).forEach(sect -> sect.value().members().forEach((rank, member) -> {
            long pieces = shown.stream().filter(stack -> stack.getItem() instanceof OutfitItem && member.outfit().equals(OutfitItem.outfit(stack))).count();
            check(h, pieces == outfit(h, member.outfit()).value().pieces().size(), "whole outfit of the " + rank + " of " + sect.key().location() + ", not " + pieces);
        }));
        Outfit.all(registries).forEach(outfit -> check(h, shown.stream().filter(stack -> outfit.key().location().equals(OutfitItem.outfit(stack))).count() == outfit.value().pieces().size(),
                "once in the tab: the whole outfit " + outfit.key().location()));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theyFollowThePathOfTheirSect(GameTestHelper h) {
        Map<String, String> weapons = Map.of("mont_hua", "sword", "demon_celeste", "sword", "tang", "daggers", "shaolin", "gauntlets", "wudang", "sword", "peng", "sabre", "yang", "spear", "taoistes", "sword",
                "namgung", "sword", "dongying", "katana");
        weapons.forEach((sect, weapon) -> {
            WanderingCultivator one = member(h, sect, "expert");
            String path = sect.equals("demon_celeste") ? "demonic" : sect.equals("tang") || sect.equals("dongying") ? "unorthodox" : "orthodox";
            check(h, one.pathId().equals(id(path)) && one.isHostile() == !path.equals("orthodox"), "path of " + sect);
            check(h, CombatStyles.of(one.getMainHandItem()).filter(weapon::equals).isPresent(), "weapon of " + sect + ", not " + one.getMainHandItem());
            check(h, one.skill() == DuelSkill.EXPERT, "skill");
        });
        check(h, CombatStyles.of(member(h, "demon_celeste", "reaper").getMainHandItem()).filter("scythe"::equals).isPresent(), "the elder has a scythe");
        check(h, !Sect.enlist(CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel()), sect(h, "shaolin"), "reaper"), "there is no such rank");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theyAreStillMembersOnceSaved(GameTestHelper h) {
        CompoundTag tag = new CompoundTag();
        WanderingCultivator one = member(h, "tang", "master"), again = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        one.saveWithoutId(tag);
        again.load(tag);
        check(h, again.member().equals(Optional.of(new SectMember(id("tang"), "master"))), "the same place, not " + again.member());
        check(h, again.skill() == DuelSkill.MASTER && again.getName().equals(one.getName()), "the same one");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void thoseWhoWanderHaveNoSect(GameTestHelper h) {
        for (Holder.Reference<CultivatorPath> path : CultivatorPath.all(h.getLevel().registryAccess())) {
            WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
            one.beBorn(path, DuelSkill.EXPERT, h.getLevel().getRandom());
            check(h, one.member().isEmpty(), "none for the " + path.key().location());
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anEggGivesAMember(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.CREATIVE);
        ItemStack egg = SectMember.egg(id("yang"), "master");
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().spawn(h.getLevel(), egg, p, h.absolutePos(new BlockPos(4, 2, 5)), MobSpawnType.SPAWN_EGG, false, false);
        check(h, one != null && one.member().equals(Optional.of(new SectMember(id("yang"), "master"))), "a master of the Yang");
        check(h, one.skill() == DuelSkill.MASTER && CombatStyles.of(one.getMainHandItem()).filter("spear"::equals).isPresent() && !one.isHostile(), "with all that goes with it");
        CompoundTag tag = new CompoundTag();
        one.setHealth(7);
        one.saveWithoutId(tag);
        one.load(tag);
        check(h, one.getHealth() == 7, "born only once");
        one.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whatIsLeftOfAnOutfit(GameTestHelper h) {
        Holder.Reference<Outfit> disciple = outfit(h, id("mont_hua_disciple")), monk = outfit(h, id("shaolin_disciple"));
        check(h, OutfitItem.left(disciple, 0.15f, 0).isEmpty() && OutfitItem.left(disciple, 0.149f, 0).isPresent(), "fifteen times out of a hundred");
        Function<Holder.Reference<Outfit>, List<ArmorItem.Type>> each = outfit -> java.util.stream.IntStream.range(0, 12).mapToObj(i -> ((OutfitItem) OutfitItem.left(outfit, 0, i / 12f).orElseThrow().getItem()).getType())
                .distinct().collect(Collectors.toList());
        check(h, each.apply(disciple).equals(List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)), "any of the four");
        check(h, each.apply(monk).equals(List.of(ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)), "monks have nothing on their head");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void thePiecesProtectAndWearOut(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        unprotected(p);
        OutfitItem.all(outfit(h, id("namgung_master"))).forEach(piece -> p.setItemSlot(((ArmorItem) piece.getItem()).getEquipmentSlot(), piece));
        h.runAfterDelay(3, () -> {
            // only a player who is ticked is protected by what they wear
            p.doTick();
            check(h, p.getArmorValue() == 20, "protected by 20, not " + p.getArmorValue());
            p.hurt(p.damageSources().generic(), 1);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().cactus(), 8);
            ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
            check(h, chest.getMaxDamage() == ArmorItem.Type.CHESTPLATE.getDurability(33) && chest.getDamageValue() > 0, "worn out a little: " + chest.getDamageValue() + " of " + chest.getMaxDamage());
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void twoPiecesMendEachOther(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.CREATIVE);
        ItemStack master = OutfitItem.of(outfit(h, id("tang_master")), ArmorItem.Type.BOOTS), disciple = OutfitItem.of(outfit(h, id("yang_disciple")), ArmorItem.Type.BOOTS);
        master.setDamageValue(200);
        AnvilMenu anvil = new AnvilMenu(0, p.getInventory());
        anvil.getSlot(0).set(master.copy());
        anvil.getSlot(1).set(disciple.copy());
        anvil.createResult();
        ItemStack mended = anvil.getSlot(2).getItem();
        check(h, mended.getDamageValue() < 200 && id("tang_master").equals(OutfitItem.outfit(mended)), "still those of the master: " + mended);
        CraftingInput grid = CraftingInput.of(2, 1, List.of(master, disciple));
        check(h, h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).isEmpty(), "the crafting grid would forget the outfit");
        check(h, master.isEnchantable() && master.is(net.minecraft.tags.ItemTags.FOOT_ARMOR_ENCHANTABLE) && master.has(DataComponents.ATTRIBUTE_MODIFIERS), "enchanted as boots");
        h.succeed();
    }
}
