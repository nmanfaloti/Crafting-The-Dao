package net.ctd.ctdmod.mixin;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.CombatBodyLayer;
import net.ctd.ctdmod.client.vfx.BrasPlies;
import net.ctd.ctdmod.client.vfx.JambesPliees;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Plie le plastron aux coudes, les jambières et les bottes aux genoux, pour un joueur en méditation ou en combat ; un modèle fourni par un autre mod reste tel quel. */
@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {

    @Unique
    private static JambesPliees ctdmod$jambieres;
    @Unique
    private static JambesPliees ctdmod$bottes;
    @Unique
    private static BrasPlies ctdmod$plastron;

    @Inject(method = "getArmorModelHook", at = @At("RETURN"), cancellable = true)
    private void ctdmod$plier(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> modele, CallbackInfoReturnable<Model> cir) {
        if (slot == EquipmentSlot.HEAD || cir.getReturnValue() != modele) {
            return;
        }
        BodyPose combat = CombatAnimator.shown(entity);
        if (combat != null) {
            cir.setReturnValue(CombatBodyLayer.armour(slot, modele, combat));
            return;
        }
        float assise = MeditationClient.assise(entity);
        if (assise > 0) {
            if (ctdmod$bottes == null) {
                ctdmod$jambieres = JambesPliees.armure(.4F);
                ctdmod$bottes = JambesPliees.armure(.9F);
                ctdmod$plastron = BrasPlies.armure();
            }
            if (slot == EquipmentSlot.CHEST) {
                cir.setReturnValue(ctdmod$plastron.habiller(modele, assise));
            } else {
                cir.setReturnValue((slot == EquipmentSlot.LEGS ? ctdmod$jambieres : ctdmod$bottes).habiller(modele, assise));
            }
        }
    }
}
