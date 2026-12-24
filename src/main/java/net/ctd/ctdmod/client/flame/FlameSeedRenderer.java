package net.ctd.ctdmod.client.flame;

import java.util.Comparator;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameSeedItem;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Holder;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** A flame seed looks like the flame it holds; there is one for each flame in the alchemy tab. */
public final class FlameSeedRenderer extends BlockEntityWithoutLevelRenderer {
    /** Height of the foot of the flame above the bottom of the item, and half its height. */
    private static final float FOOT = 0.08f;
    private static final float SIZE = 0.42f;

    private FlameSeedRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack seed, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            FlameSeedItem.flame(seed, minecraft.level.registryAccess()).ifPresent(flame -> FlamePainter.burning(flame.value(),
                    FlamePainter.upright(pose, buffers, 0.5f, FOOT, 0.5f), SIZE, 1, 1, 0));
        }
    }

    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private FlameSeedRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new FlameSeedRenderer();
                }
                return renderer;
            }
        }, CTDItems.FLAME_SEED.get());
    }

    public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CTDCreativeTabIds.ALCHEMY) {
            return;
        }
        event.remove(CTDItems.FLAME_SEED.stack(1), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        event.getParameters().holders().lookup(CTDRegistries.ALCHEMY_FLAME).ifPresent(flames -> flames.listElements()
                .filter(flame -> grade(flame) > 0)
                .sorted(Comparator.<Holder.Reference<AlchemyFlame>>comparingInt(FlameSeedRenderer::grade).thenComparing(flame -> flame.key().location()))
                .forEach(flame -> event.accept(FlameSeedItem.of(flame.key().location()))));
    }

    /** Level of the grade of the flame; 0 for those that are not found as seeds. */
    static int grade(Holder<AlchemyFlame> flame) {
        return flame.value().carried().flatMap(AlchemyFlame.Carried::grade).map(ItemGrade::level).orElse(0);
    }
}
