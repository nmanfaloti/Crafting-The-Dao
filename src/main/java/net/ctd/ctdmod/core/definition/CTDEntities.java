package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.alchemy.flame.FlameSpirit;
import net.ctd.ctdmod.combat.foe.TrainingDummy;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.ctd.ctdmod.formation.extermination.GateSword;
import net.ctd.ctdmod.formation.fusion.BloodWarrior;
import net.ctd.ctdmod.formation.puppet.StonePuppet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The entities of the mod. */
public final class CTDEntities {
    private static final DeferredRegister<EntityType<?>> DR = DeferredRegister.create(Registries.ENTITY_TYPE, CTDMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<FlameField>> FLAME_FIELD =
            DR.register("flame_field", () -> EntityType.Builder.<FlameField>of(FlameField::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(20)
                    .noSummon().noSave().fireImmune().build("flame_field"));
    public static final DeferredHolder<EntityType<?>, EntityType<FlameSpirit>> FLAME_SPIRIT =
            DR.register("flame_spirit", () -> EntityType.Builder.<FlameSpirit>of(FlameSpirit::new, MobCategory.MISC)
                    .sized(0.6f, 0.8f).clientTrackingRange(6).updateInterval(1).setShouldReceiveVelocityUpdates(false)
                    .noSummon().noSave().fireImmune().build("flame_spirit"));

    /** Seen as far as someone who flies on it. */
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingMount>> FLYING_MOUNT =
            DR.register("flying_mount", () -> EntityType.Builder.<FlyingMount>of(FlyingMount::new, MobCategory.MISC)
                    .sized(1.2f, 0.4f).clientTrackingRange(10).updateInterval(1).setShouldReceiveVelocityUpdates(false)
                    .noSummon().fireImmune().build("flying_mount"));

    /** Only lives while its formation runs, which makes it again when needed. */
    public static final DeferredHolder<EntityType<?>, EntityType<GateSword>> GATE_SWORD = DR.register("gate_sword",
            () -> EntityType.Builder.<GateSword>of(GateSword::new, MobCategory.MISC)
                    .sized(GateSword.WIDTH, GateSword.LENGTH).noSave().noSummon().fireImmune()
                    .updateInterval(Integer.MAX_VALUE).build(CTDMod.MODID + ":gate_sword"));

    /** Only lives while its formation runs, which makes it again when needed. */
    public static final DeferredHolder<EntityType<?>, EntityType<StonePuppet>> STONE_PUPPET =
            DR.register("stone_puppet", () -> EntityType.Builder.<StonePuppet>of(StonePuppet::new, MobCategory.MISC)
                    .sized(StonePuppet.WIDTH, StonePuppet.HEIGHT).clientTrackingRange(10).noSave().noSummon()
                    .build(CTDMod.MODID + ":stone_puppet"));

    /** Only lives for a while, and never without its formation. */
    public static final DeferredHolder<EntityType<?>, EntityType<BloodWarrior>> BLOOD_WARRIOR =
            DR.register("blood_warrior", () -> EntityType.Builder.<BloodWarrior>of(BloodWarrior::new, MobCategory.MISC)
                    .clientTrackingRange(10).noSave().noSummon().build(CTDMod.MODID + ":blood_warrior"));

    /** Stands on its block, which makes it again when needed. */
    public static final DeferredHolder<EntityType<?>, EntityType<TrainingDummy>> TRAINING_DUMMY =
            DR.register("training_dummy", () -> EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8).noSave().noSummon().fireImmune()
                    .build(CTDMod.MODID + ":training_dummy"));

    public static final DeferredHolder<EntityType<?>, EntityType<WanderingCultivator>> WANDERING_CULTIVATOR =
            DR.register("wandering_cultivator", () -> EntityType.Builder.<WanderingCultivator>of(WanderingCultivator::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8).updateInterval(1).build(CTDMod.MODID + ":wandering_cultivator"));

    /** What a skill leaves behind its caster, for a moment. */
    public static final DeferredHolder<EntityType<?>, EntityType<net.ctd.ctdmod.skill.effect.LightningImage>> LIGHTNING_IMAGE =
            DR.register("lightning_image", () -> EntityType.Builder.<net.ctd.ctdmod.skill.effect.LightningImage>of(net.ctd.ctdmod.skill.effect.LightningImage::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8).updateInterval(Integer.MAX_VALUE).noSave().noSummon().fireImmune()
                    .build(CTDMod.MODID + ":lightning_image"));

    public static final DeferredHolder<EntityType<?>, EntityType<net.ctd.ctdmod.skill.effect.EmptySkin>> EMPTY_SKIN =
            DR.register("empty_skin", () -> EntityType.Builder.<net.ctd.ctdmod.skill.effect.EmptySkin>of(net.ctd.ctdmod.skill.effect.EmptySkin::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8).updateInterval(Integer.MAX_VALUE).noSave().noSummon().fireImmune()
                    .build(CTDMod.MODID + ":empty_skin"));

    /** The soul banner a player has planted. */
    public static final DeferredHolder<EntityType<?>, EntityType<net.ctd.ctdmod.skill.effect.PlantedBanner>> PLANTED_BANNER =
            DR.register("planted_banner", () -> EntityType.Builder.<net.ctd.ctdmod.skill.effect.PlantedBanner>of(net.ctd.ctdmod.skill.effect.PlantedBanner::new, MobCategory.MISC)
                    .sized(0.5f, 3).clientTrackingRange(8).updateInterval(1).noSave().noSummon().fireImmune()
                    .build(CTDMod.MODID + ":planted_banner"));

    /** A soul that goes to a banner, or comes out of it. */
    public static final DeferredHolder<EntityType<?>, EntityType<net.ctd.ctdmod.skill.effect.LooseSoul>> LOOSE_SOUL =
            DR.register("loose_soul", () -> EntityType.Builder.<net.ctd.ctdmod.skill.effect.LooseSoul>of(net.ctd.ctdmod.skill.effect.LooseSoul::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().fireImmune()
                    .build(CTDMod.MODID + ":loose_soul"));

    /** The sword of a player that flies for them. */
    public static final DeferredHolder<EntityType<?>, EntityType<net.ctd.ctdmod.skill.effect.FlyingSword>> FLYING_SWORD =
            DR.register("flying_sword", () -> EntityType.Builder.<net.ctd.ctdmod.skill.effect.FlyingSword>of(net.ctd.ctdmod.skill.effect.FlyingSword::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().fireImmune()
                    .build(CTDMod.MODID + ":flying_sword"));

    /** Under whoever sits on a piece of furniture. */
    public static final DeferredHolder<EntityType<?>, EntityType<net.ctd.ctdmod.village.murim.furniture.Seat>> SEAT =
            DR.register("seat", () -> EntityType.Builder.<net.ctd.ctdmod.village.murim.furniture.Seat>of(net.ctd.ctdmod.village.murim.furniture.Seat::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f).passengerAttachments(0).clientTrackingRange(8).updateInterval(Integer.MAX_VALUE).noSummon().fireImmune()
                    .build(CTDMod.MODID + ":seat"));

    private CTDEntities() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(STONE_PUPPET.get(), StonePuppet.createAttributes().build());
            event.put(BLOOD_WARRIOR.get(), BloodWarrior.createAttributes().build());
        });
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(TRAINING_DUMMY.get(), TrainingDummy.createAttributes().build()));
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(LIGHTNING_IMAGE.get(), net.minecraft.world.entity.LivingEntity.createLivingAttributes().build()));
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(EMPTY_SKIN.get(), net.minecraft.world.entity.LivingEntity.createLivingAttributes().build()));
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(WANDERING_CULTIVATOR.get(), WanderingCultivator.createAttributes().build()));
    }
}
