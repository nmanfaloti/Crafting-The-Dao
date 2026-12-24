package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** The friends in the zone do not suffer from what troubles the mind. */
@EventBusSubscriber(modid = CTDMod.MODID)
public record ClearMindsEffect() implements RuneEffect {
    private static final TagKey<MobEffect> TROUBLES = TagKey.create(Registries.MOB_EFFECT,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "troubles_the_mind"));

    public static final MapCodec<ClearMindsEffect> CODEC = MapCodec.unit(new ClearMindsEffect());

    @Override
    public MapCodec<ClearMindsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("clear_minds");
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        for (LivingEntity friend : FormationFriends.livingIn(formation, formation.shape(),
                entity -> FormationFriends.isFriend(formation, entity))) {
            friend.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                    .filter(effect -> effect.is(TROUBLES)).toList().forEach(friend::removeEffect);
        }
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide() && event.getEffectInstance().getEffect().is(TROUBLES)
                && FormationManager.at(entity.level(), entity.position()).stream()
                        .anyMatch(formation -> formation.runes().effects(ClearMindsEffect.class).findAny().isPresent()
                                && FormationFriends.isFriend(formation, entity))) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
