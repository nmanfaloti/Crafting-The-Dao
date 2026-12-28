package net.ctd.ctdmod.gametest;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.ctd.ctdmod.items.ore.SpiritCrystal;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Ce qu'il faut pouvoir obtenir sans le mode créatif : cristaux de chaque rang, Pierre de Vide, plan de chaque formation. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class SurvivalGameTests {
    private static final ItemStack RIEN = ItemStack.EMPTY;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static ItemStack crystal(ItemGrade grade) {
        return CTDItems.SPIRIT_CRYSTAL.get().ofGrade(grade);
    }

    private static Optional<ItemStack> craft(GameTestHelper h, int side, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(side, side, List.of(grid));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(recipe -> recipe.value().assemble(input, h.getLevel().registryAccess()));
    }

    private static Optional<ItemStack> diamond(GameTestHelper h, ItemStack top, ItemStack others) {
        return craft(h, 3, RIEN, top, RIEN, others, RIEN, others, RIEN, others, RIEN);
    }

    @GameTest(template = "empty")
    public static void fourCrystalsMakeABetterOne(GameTestHelper h) {
        for (ItemGrade grade : ItemGrade.values()) {
            Optional<ItemStack> made = diamond(h, crystal(grade), crystal(grade));
            if (grade == ItemGrade.max()) {
                check(h, made.isEmpty(), "nothing above " + grade);
                continue;
            }
            ItemGrade next = ItemGrade.fromLevel(grade.level() + 1);
            check(h, made.isPresent() && ItemStack.isSameItemSameComponents(made.get(), crystal(next)) && made.get().getCount() == 1,
                    grade + " makes " + made);
            check(h, FormationFuel.gradeOf(made.get()) == next, "a fuel of grade " + next);
            check(h, SpiritCrystal.ticks(made.get()) == 4 * SpiritCrystal.ticks(crystal(grade)), "worth the four of " + grade);
            check(h, diamond(h, crystal(next), crystal(grade)).isEmpty(), "never with mixed grades");
        }
        check(h, SpiritCrystal.ticks(crystal(ItemGrade.MORTAL)) == CultivationSettings.SPIRIT_CRYSTAL_TICKS, "a mortal one is worth what it was");
        ItemStack mortal = crystal(ItemGrade.MORTAL);
        check(h, craft(h, 2, mortal, mortal, mortal, mortal).filter(made -> made.is(CTDBlocks.SPIRIT_STONES.asItem())).isPresent(),
                "a square still makes Spirit Stones");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aVoidStoneIsCrafted(GameTestHelper h) {
        ItemStack c = crystal(ItemGrade.MORTAL);
        ItemStack o = new ItemStack(Items.OBSIDIAN);
        check(h, craft(h, 3, c, o, c, o, new ItemStack(Items.ENDER_PEARL), o, c, o, c)
                .filter(made -> made.is(CTDItems.VOID_STONE.get())).isPresent(), "a Void Stone");
        h.succeed();
    }

    /** Deux plans à la même recette : l'un des deux ne sortirait jamais de l'établi. */
    @GameTest(template = "empty")
    public static void everyFormationHasItsOwnPlan(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        Map<Set<Object>, Object> byIngredients = new HashMap<>();
        Set<Object> drawn = new HashSet<>();
        for (var recipe : h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            var formation = FormationPlanItem.formationOf(recipe.value().getResultItem(registries));
            if (formation == null) {
                continue;
            }
            drawn.add(formation);
            Set<Object> ingredients = recipe.value().getIngredients().stream()
                    .map(ingredient -> Stream.of(ingredient.getItems()).map(ItemStack::getItem).toList()).collect(Collectors.toSet());
            Object other = byIngredients.put(ingredients, formation);
            check(h, other == null, formation + " and " + other + " have the same recipe");
        }
        registries.registryOrThrow(CTDRegistries.FORMATION).registryKeySet()
                .forEach(formation -> check(h, drawn.contains(formation), "a plan for " + formation));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aVeinSometimesGivesABetterCrystal(GameTestHelper h) {
        BlockPos pos = h.absolutePos(BlockPos.ZERO);
        Map<ItemGrade, Integer> found = new HashMap<>();
        for (int i = 0; i < 4000; i++) {
            Block.getDrops(CTDBlocks.SPIRIT_VEIN.block().defaultBlockState(), h.getLevel(), pos, null)
                    .forEach(drop -> found.merge(FormationFuel.gradeOf(drop), drop.getCount(), Integer::sum));
        }
        int mortal = found.getOrDefault(ItemGrade.MORTAL, 0);
        int earthly = found.getOrDefault(ItemGrade.EARTHLY, 0);
        int heavenly = found.getOrDefault(ItemGrade.HEAVENLY, 0);
        check(h, mortal > 1500 && mortal < 2000 && earthly > 120 && earthly < 290 && heavenly > 10 && heavenly < 80
                && !found.containsKey(ItemGrade.DIVINE), "half of the blocks give one, rarely a better one: " + found);
        h.succeed();
    }
}
