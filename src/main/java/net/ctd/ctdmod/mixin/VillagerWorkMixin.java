package net.ctd.ctdmod.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.ctd.ctdmod.village.HerbalistVillager;
import net.ctd.ctdmod.village.TendField;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.VillagerGoalPackages;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The herbalist tends the field on top of what every villager does at work: the game has no other way to add to it. */
@Mixin(VillagerGoalPackages.class)
public abstract class VillagerWorkMixin {
    private static final int BEFORE_STROLLS = 4;

    @Inject(method = "getWorkPackage", at = @At("RETURN"), cancellable = true)
    private static void ctdmod$tendField(VillagerProfession profession, float speed,
            CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> work) {
        if (profession == HerbalistVillager.HERBALIST.get()) {
            work.setReturnValue(ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super Villager>>>builder()
                    .addAll(work.getReturnValue()).add(Pair.of(BEFORE_STROLLS, new TendField())).build());
        }
    }
}
