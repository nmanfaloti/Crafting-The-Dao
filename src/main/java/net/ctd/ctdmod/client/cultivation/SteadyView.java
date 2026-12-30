package net.ctd.ctdmod.client.cultivation;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.CultivationGains;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

/** The game widens the view of whoever walks fast: what comes from cultivation is for ever, and must not. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class SteadyView {
    private SteadyView() {
    }

    @SubscribeEvent
    static void onView(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        float usual = player.getAbilities().getWalkingSpeed();
        double gained = CultivationGains.of(player.registryAccess()).gains().stream()
                .filter(gain -> gain.attribute().is(Attributes.MOVEMENT_SPEED) && gain.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                .mapToDouble(gain -> gain.at(player.getData(CTDAttachments.CULTIVATION).level())).sum();
        if (gained == 0 || usual == 0) {
            return;
        }
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / usual;
        float without = (float) (event.getFovModifier() * (speed / (1 + gained) + 1) / (speed + 1));
        event.setNewFovModifier((float) Mth.lerp(Minecraft.getInstance().options.fovEffectScale().get(), 1, without));
    }
}
