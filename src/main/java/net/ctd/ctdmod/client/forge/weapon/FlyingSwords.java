package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Draws the {@link FlyingSword}s: in the hands, on the ground, and under the feet of who flies. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FlyingSwords {
    /** Far above the codes of the weapons: these are not. */
    private static final int CODES = 1_000_000;
    /** The middle of their handle. */
    private static final float GRIP = -0.215f;
    /** Those that shine by themselves. */
    private static final Map<ItemGrade, SacredLight.Shine> SHINING = Map.of(ItemGrade.HEAVENLY, SacredLight.Shine.SMALL, ItemGrade.DIVINE, SacredLight.Shine.WHOLE);

    private FlyingSwords() {
    }

    private static int code(ItemGrade grade) {
        return CODES + grade.level();
    }

    /** By the code of each. */
    static Map<Integer, WeaponLook> looks() {
        Map<ItemGrade, Supplier<Relique>> models = Map.of(ItemGrade.MORTAL, FlyingSword::mortal, ItemGrade.EARTHLY, FlyingSword::earthly,
                ItemGrade.HEAVENLY, FlyingSword::heavenly, ItemGrade.DIVINE, FlyingSword::divine);
        Map<Integer, WeaponLook> looks = new HashMap<>();
        models.forEach((grade, model) -> looks.put(code(grade), new WeaponLook(model, grade.haloColor(), GRIP, 1, 0)));
        return looks;
    }

    /** Standing on its handle, the blade towards +y and its flat towards +z, the guard at the origin. In blocks. */
    public static void draw(ItemStack sword, PoseStack pose, int light) {
        ItemGrade grade = ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(sword));
        WeaponMeshes.drawWeapon(code(grade), pose.last().pose(), WeaponClient.brightness(light));
        SacredLight.Shine shine = SHINING.get(grade);
        if (shine != null) {
            SacredLight.draw(code(grade), pose.last().pose(), grade.haloColor(), shine);
        }
    }

    @SubscribeEvent
    static void onExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private Renderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new Renderer();
                }
                return renderer;
            }
        }, CTDItems.FLYING_SWORD.get());
    }

    private static final class Renderer extends BlockEntityWithoutLevelRenderer {
        private Renderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            pose.pushPose();
            pose.translate(0.5f, 0.5f, 0.5f);
            WeaponClient.Renderer.place(WeaponKind.SWORD, context, pose);
            pose.translate(0, context == ItemDisplayContext.GROUND ? 0 : -GRIP, 0);
            draw(stack, pose, light);
            pose.popPose();
        }
    }
}
