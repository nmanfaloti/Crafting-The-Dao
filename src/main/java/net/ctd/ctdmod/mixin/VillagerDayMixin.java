package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.DayPlan;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;

/** The villagers of the murim have their own day, and arms that move: the game has no other way to change that for some of them only. */
@Mixin(Villager.class)
public abstract class VillagerDayMixin extends AbstractVillager {
    private VillagerDayMixin(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Inject(method = "registerBrainGoals", at = @At("TAIL"))
    private void ctdmod$plan(Brain<Villager> brain, CallbackInfo done) {
        DayPlan.give((Villager) (Object) this, brain);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void ctdmod$swing(CallbackInfo done) {
        if (hasData(CTDAttachments.RESIDENT)) {
            updateSwingTime();
        }
    }
}
