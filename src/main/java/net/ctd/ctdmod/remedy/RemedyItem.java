package net.ctd.ctdmod.remedy;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Anything made of a dried herb, and named after it: the dry herb itself, an infusion or a poultice. */
public class RemedyItem extends CTDBaseItem {
    private final String form;

    /** @param form how it is called in the translations */
    public RemedyItem(Properties properties, String form) {
        super(properties.component(CTDDataComponents.REMEDY.get(), Remedy.DEFAULT));
        this.form = form;
    }

    public static Remedy remedy(ItemStack stack) {
        return stack.getOrDefault(CTDDataComponents.REMEDY.get(), Remedy.DEFAULT);
    }

    public ItemStack of(Remedy remedy, int count) {
        ItemStack stack = new ItemStack(this, count);
        stack.set(CTDDataComponents.REMEDY.get(), remedy);
        return stack;
    }

    @Override
    public void addToAlchemyCreativeTab(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        for (RemedyKind kind : RemedyKind.values()) {
            for (HerbStage stage : List.of(HerbStage.YOUNG, HerbStage.MATURE, HerbStage.ANCESTRAL)) {
                output.accept(of(new Remedy(kind, stage), 1));
            }
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.ctdmod." + form + "." + remedy(stack).kind().getSerializedName());
    }

    /** What it does, or what to do with it. */
    protected Component description(ItemStack stack) {
        return remedy(stack).kind().description(form);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        HerbStage stage = remedy(stack).stage();
        lines.add(stage.displayName().copy().withStyle(stage == HerbStage.ANCESTRAL ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        lines.add(description(stack).copy().withStyle(ChatFormatting.GRAY));
    }
}
