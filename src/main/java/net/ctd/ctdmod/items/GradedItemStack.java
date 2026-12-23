package net.ctd.ctdmod.items;


import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.minecraft.world.item.ItemStack;

public class GradedItemStack {
    private final ItemStack stack;
    private int grade;

    /**
     * @param grade raw grade level, clamped to the {@link ItemGrade} range
     */
    public GradedItemStack(ItemStack stack, int grade) {
        this.stack = stack;
        this.grade = ItemGrade.clamp(grade);
        updateComponent();
    }

    public ItemStack getStack() {
        return stack;
    }

    public int getGrade() {
        return grade;
    }

    public ItemGrade getItemGrade() {
        return ItemGrade.fromLevel(grade);
    }

    public void setGrade(int grade) {
        this.grade = ItemGrade.clamp(grade);
        updateComponent();
    }

    public void updateComponent() {
        stack.set(CTDDataComponents.GRADE.get(), grade);
    }

    /** @return the raw grade level of the stack, or 0 if it has none */
    public static int getGradeFromStack(ItemStack stack) {
        return stack.getOrDefault(CTDDataComponents.GRADE.get(), 0);
    }

    public static GradedItemStack createFromStack(ItemStack stack, int grade) {
        return new GradedItemStack(stack, grade);
    }
}
