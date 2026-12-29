package net.ctd.ctdmod.cuisine;

import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A bowl of a {@link Dish}. */
public class DishItem extends CTDBaseItem {
    private static final int BURNT_NUTRITION = 2;
    private static final int TICKS_PER_MINUTE = 1200;
    private final Dish dish;

    public DishItem(Properties properties, Dish dish) {
        super(properties.stacksTo(16).food(food(dish.nutrition())).component(CTDDataComponents.DISH_QUALITY.get(), Quality.GOOD));
        this.dish = dish;
    }

    private static FoodProperties food(int nutrition) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.8f).alwaysEdible().usingConvertsTo(Items.BOWL).build();
    }

    public Dish dish() {
        return dish;
    }

    public static Quality quality(ItemStack stack) {
        return stack.getOrDefault(CTDDataComponents.DISH_QUALITY.get(), Quality.GOOD);
    }

    public ItemStack of(Meal meal) {
        ItemStack stack = of(meal.quality());
        meal.seasoning().ifPresent(one -> stack.set(CTDDataComponents.DISH_SEASONING.get(), one));
        return stack;
    }

    private Meal meal(ItemStack stack) {
        return new Meal(dish, quality(stack), Optional.ofNullable(stack.get(CTDDataComponents.DISH_SEASONING.get())));
    }

    public ItemStack of(Quality quality) {
        ItemStack stack = new ItemStack(this);
        stack.set(CTDDataComponents.DISH_QUALITY.get(), quality);
        if (quality == Quality.BURNT) {
            stack.set(DataComponents.FOOD, food(BURNT_NUTRITION));
        }
        return stack;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        Meal meal = meal(stack);
        if (entity instanceof ServerPlayer player) {
            meal.feel(player, 1);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return quality(stack) == Quality.HEAVENLY || super.isFoil(stack);
    }

    @Override
    public void addToAlchemyCreativeTab(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        output.accept(of(dish.isDubious() ? Quality.BLAND : Quality.GOOD));
        if (!dish.isDubious()) {
            output.accept(of(Quality.HEAVENLY));
        }
    }

    /** How good it is, what it does and for how long. */
    static void describe(Meal meal, List<Component> lines) {
        if (!meal.dish().isDubious() || meal.quality() == Quality.BURNT) {
            lines.add(meal.quality().displayName());
        }
        if (meal.quality() == Quality.BURNT) {
            lines.add(Component.translatable("tooltip.ctdmod.dish.burnt").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(meal.dish().description().copy().withStyle(ChatFormatting.GRAY));
        if (meal.dish().isDubious()) {
            return;
        }
        meal.seasoning().ifPresent(one -> lines.add(one.description().copy().withStyle(ChatFormatting.YELLOW)));
        lines.add(Component.translatable("tooltip.ctdmod.dish.lasts", meal.lasts() / TICKS_PER_MINUTE).withStyle(ChatFormatting.DARK_GREEN));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        describe(meal(stack), lines);
    }
}
