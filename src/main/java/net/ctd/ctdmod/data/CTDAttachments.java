package net.ctd.ctdmod.data;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.cultivation.flight.PlacedArtifact;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.Discoveries;
import net.ctd.ctdmod.formation.DisplayChoice;
import net.ctd.ctdmod.formation.FormationData;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.SightLimits;
import net.ctd.ctdmod.formation.effect.AlertMemory;
import net.ctd.ctdmod.formation.effect.Lingering;
import net.ctd.ctdmod.formation.effect.Rebirth;
import net.ctd.ctdmod.formation.effect.Serenity;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.fusion.FormationFusion;
import net.ctd.ctdmod.formation.fusion.room.RoomVisit;
import net.ctd.ctdmod.formation.guest.Invitations;
import net.ctd.ctdmod.formation.rune.RuneCombination;
import net.ctd.ctdmod.formation.trap.Confinement;
import net.ctd.ctdmod.formation.trap.LabyrinthStay;
import net.ctd.ctdmod.village.murim.folk.Duty;
import net.ctd.ctdmod.village.murim.event.raid.Raider;
import net.ctd.ctdmod.village.murim.folk.Resident;
import net.ctd.ctdmod.village.murim.talk.Acquaintances;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Déclarations des {@link AttachmentType} utilisés par le mod.
 * <p>
 * Contient notamment les données de cultivation du joueur.
 */
public final class CTDAttachments {

    /**
     * Registre différé pour les attachements NeoForge.
     */
    public static final DeferredRegister<AttachmentType<?>> DR =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CTDMod.MODID);

    /** What someone is doing in a fight, and their posture. Forgotten with them. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.combat.Fighter>> FIGHTER =
        DR.register("fighter", () -> AttachmentType.builder(holder ->
                new net.ctd.ctdmod.combat.Fighter((net.minecraft.world.entity.LivingEntity) holder)).build());

    /** Where a member of a sect stays, in a village. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BlockPos>> VILLAGE_POST =
        DR.register("village_post", () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC).build());

    /** Of a villager of a village of the murim: clients draw them by it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Resident>> RESIDENT =
        DR.register("resident", () -> AttachmentType.<Resident>builder(() -> {
                throw new IllegalStateException("Only for who lives in a village");
            }).serialize(Resident.CODEC).sync(Resident.STREAM_CODEC).build());

    /** Whom someone of a village talked and fought with. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Acquaintances>> ACQUAINTANCES =
        DR.register("acquaintances", () -> AttachmentType.builder(() -> Acquaintances.NONE).serialize(Acquaintances.CODEC).build());

    /** Of a cultivator who attacks a village. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Raider>> RAIDER =
        DR.register("raider", () -> AttachmentType.<Raider>builder(() -> {
                throw new IllegalStateException("Only for who attacks a village");
            }).serialize(Raider.CODEC).sync(Raider.STREAM_CODEC).build());

    /** Of a cultivator in a village. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Duty>> DUTY =
        DR.register("duty", () -> AttachmentType.<Duty>builder(() -> {
                throw new IllegalStateException("Only for who lives in a village");
            }).serialize(Duty.CODEC).build());

    /**
     * Données de cultivation d'un joueur (Qi, Qi max, niveau).
     * <p>
     * - Sérialisées via {@link CultivationData#CODEC}.<br>
     * - Copiées à la mort du joueur via {@link AttachmentType.Builder#copyOnDeath()}.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CultivationData>> CULTIVATION =
        DR.register("cultivation", () ->
            AttachmentType.builder(() -> CultivationData.DEFAULT)
                .serialize(CultivationData.CODEC)
                .copyOnDeath()
                .build()
        );

    /** Maîtrise des formations d'un joueur, conservée à la mort ; il est le seul client à la connaître. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FormationData>> FORMATION =
        DR.register("formation", () ->
            AttachmentType.builder(() -> FormationData.DEFAULT)
                .serialize(FormationData.CODEC)
                .sync((holder, to) -> holder == to, FormationData.STREAM_CODEC)
                .copyOnDeath()
                .build());

    /** Joueurs qui l'invitent dans leurs formations ; il est le seul client à les connaître. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Invitations>> INVITATIONS =
        DR.register("formation_invitations", () ->
            AttachmentType.builder(() -> Invitations.NONE)
                .serialize(Invitations.CODEC)
                .sync((holder, to) -> holder == to, Invitations.STREAM_CODEC)
                .copyOnDeath()
                .build());

    /** Intrus déjà signalés à un joueur par ses formations d'Œil Céleste ; oubliés à la déconnexion. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AlertMemory>> EYE_ALERTS =
        DR.register("eye_alerts", () -> AttachmentType.builder(AlertMemory::new).build());

    /** Calme d'un joueur dans une formation de Cœur Serein ; oublié à la sortie et à la déconnexion. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Serenity>> SERENITY =
        DR.register("serenity", () -> AttachmentType.builder(Serenity::new).build());

    /** Dernier sauvetage d'un joueur par le Nirvana du Phénix, conservé à la mort. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Rebirth>> REBIRTH =
        DR.register("rebirth", () ->
            AttachmentType.builder(() -> Rebirth.NONE)
                .serialize(Rebirth.CODEC)
                .copyOnDeath()
                .build());

    /** Moment à partir duquel une formation peut de nouveau sauver un joueur de la mort, gardé à la mort. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SAVED_FROM_DEATH =
        DR.register("saved_from_death", () ->
            AttachmentType.builder(() -> 0L)
                .serialize(Codec.LONG)
                .copyOnDeath()
                .build());

    /** Recettes trouvées par un joueur en cuisinant, gardées à la mort ; il est le seul client à les connaître. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.cuisine.KnownDishes>> KNOWN_DISHES =
        DR.register("known_dishes", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.cuisine.KnownDishes.NONE)
                .serialize(net.ctd.ctdmod.cuisine.KnownDishes.CODEC)
                .sync((holder, to) -> holder == to, net.ctd.ctdmod.cuisine.KnownDishes.STREAM_CODEC)
                .copyOnDeath()
                .build());

    /** Combinaisons secrètes de runes trouvées par un joueur, gardées à la mort ; il est le seul client à les connaître. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Discoveries<RuneCombination>>> DISCOVERIES =
        DR.register("rune_discoveries", () ->
            AttachmentType.builder(() -> Discoveries.<RuneCombination>none())
                .serialize(Discoveries.codec(CTDRegistries.RUNE_COMBINATION))
                .sync((holder, to) -> holder == to, Discoveries.streamCodec(CTDRegistries.RUNE_COMBINATION))
                .copyOnDeath()
                .build());

    /** Fusions de formations trouvées par un joueur, gardées à la mort ; il est le seul client à les connaître. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Discoveries<FormationFusion>>> FUSIONS =
        DR.register("fusion_discoveries", () ->
            AttachmentType.builder(() -> Discoveries.<FormationFusion>none())
                .serialize(Discoveries.codec(CTDRegistries.FORMATION_FUSION))
                .sync((holder, to) -> holder == to, Discoveries.streamCodec(CTDRegistries.FORMATION_FUSION))
                .copyOnDeath()
                .build());

    /** Formations découvertes par un joueur, gardées à la mort ; il est le seul client à les connaître. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Discoveries<Formation>>> FORMATIONS =
        DR.register("formation_discoveries", () ->
            AttachmentType.builder(() -> Discoveries.<Formation>none())
                .serialize(Discoveries.codec(CTDRegistries.FORMATION))
                .sync((holder, to) -> holder == to, Discoveries.streamCodec(CTDRegistries.FORMATION))
                .copyOnDeath()
                .build());

    /** Murs qui retiennent un prisonnier de la Prison des Cinq Éléments ; seul le prisonnier les connaît. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Confinement>> CONFINEMENT =
        DR.register("confinement", () ->
            AttachmentType.builder(() -> new Confinement(BlockPos.ZERO, 0, 0))
                .sync((holder, to) -> holder == to, Confinement.STREAM_CODEC)
                .build());

    /** Ce qui ne peut pas se reproduire tout de suite sur une créature ; oublié quand elle quitte le monde. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Cooldowns>> COOLDOWNS =
        DR.register("cooldowns", () -> AttachmentType.builder(Cooldowns::new).build());

    /** Formations quittées par un joueur, qui l'aident encore un moment ; oubliées à la déconnexion. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Lingering>> LINGERING =
        DR.register("lingering", () -> AttachmentType.builder(Lingering::new).build());

    /** Choix d'un joueur de masquer le dessin de toutes ses formations ; il est le seul client à le connaître. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DisplayChoice>> FORMATION_DISPLAY =
        DR.register("formation_display", () ->
            AttachmentType.builder(() -> DisplayChoice.NONE)
                .serialize(DisplayChoice.CODEC)
                .sync((holder, to) -> holder == to, DisplayChoice.STREAM_CODEC)
                .copyOnDeath()
                .build());

    /** Blocs protégés par les formations d'une dimension ; retrouvés au chargement. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FormationGuard>> FORMATION_GUARD =
        DR.register("formation_guard", () -> AttachmentType.builder(FormationGuard::new).build());

    /** Portail par lequel un joueur est entré dans une salle secrète ; oublié à la sortie et à la mort. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<RoomVisit>> ROOM_VISIT =
        DR.register("room_visit", () ->
            AttachmentType.<RoomVisit>builder(() -> {
                throw new IllegalStateException("A visit always comes from a gate");
            }).serialize(RoomVisit.CODEC).build());

    /** Where a player was before the head of a sect took them to their own world; forgotten once they are back, and with their death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.combat.foe.boss.world.Origin>> BOSS_WORLD_VISIT =
        DR.register("boss_world_visit", () ->
            AttachmentType.<net.ctd.ctdmod.combat.foe.boss.world.Origin>builder(() -> {
                throw new IllegalStateException("A visit always comes from somewhere");
            }).serialize(net.ctd.ctdmod.combat.foe.boss.world.Origin.CODEC).build());

    /** Séjour d'un ennemi dans un Labyrinthe des Huit Trigrammes ; oublié à la sortie et à la déconnexion. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LabyrinthStay>> LABYRINTH_STAY =
        DR.register("labyrinth_stay", () -> AttachmentType.builder(() -> LabyrinthStay.NONE).build());

    /**
     * Royaume (1..14) dont l'épreuve est en cours ; absent en dehors d'une Tribulation.
     * <p>
     * Sauvegardé pour que l'épreuve reprenne après une déconnexion, mais oublié à la mort.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> TRIBULATION =
        DR.register("tribulation", () ->
            AttachmentType.builder(() -> 1)
                .serialize(Codec.INT)
                .build()
        );

    /** Distance de vue d'un monstre dans les formations qui l'aveuglent ; oubliée quand il quitte le monde. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SightLimits>> SIGHT_LIMITS =
        DR.register("sight_limits", () -> AttachmentType.builder(SightLimits::new).build());

    /**
     * Tick de jeu auquel l'âme naissante aura fini de se reposer ; absent quand elle est prête.
     * <p>
     * Gardé à la mort : mourir ne doit pas la recharger.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> REPOS_AME =
        DR.register("repos_ame", () ->
            AttachmentType.builder(() -> 0L)
                .serialize(Codec.LONG)
                .copyOnDeath()
                .build()
        );

    /**
     * Present on a player who is in their inner world: whether the others see them sitting. Only the others are told;
     * forgotten when the player dies or leaves.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> INNER_WORLD =
        DR.register("inner_world", () ->
            AttachmentType.builder(() -> false)
                .sync((holder, to) -> holder != to && to.connection.hasChannel(SyncAttachmentsPayload.TYPE), ByteBufCodecs.BOOL)
                .build());

    /**
     * Qi qui manque dans la réserve, voir {@link ReserveQi} ; absent quand elle est pleine.
     * <p>
     * Gardé à la mort : mourir ne doit pas la remplir.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> RESERVE_MANQUANTE =
        DR.register("reserve_manquante", () ->
            AttachmentType.builder(() -> 0F)
                .serialize(Codec.FLOAT)
                .copyOnDeath()
                .build()
        );

    /** Ticks pendant lesquels la réserve ne se remplit pas encore, après une dépense. Oublié en quittant le jeu. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> RESERVE_PAUSE =
        DR.register("reserve_pause", () -> AttachmentType.builder(() -> 0).build());

    /** Ce que contient l'inventaire de l'âme (Soul Formation), voir {@link net.ctd.ctdmod.pouvoir.InventaireAme}. Gardé à la mort. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ItemStackHandler>> INVENTAIRE_AME =
        DR.register("inventaire_ame", () ->
            AttachmentType.serializable(() -> new ItemStackHandler(net.ctd.ctdmod.pouvoir.InventaireAme.CASES))
                .copyOnDeath()
                .build()
        );

    private CTDAttachments() {
        // Classe utilitaire : pas d'instanciation.
    }

    /** Pill toxicity (0-100) and Qi deviation; kept on death, so that dying is no cure. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.toxicity.Toxicity>> TOXICITY =
        DR.register("toxicity", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.toxicity.Toxicity.NONE)
                .serialize(net.ctd.ctdmod.toxicity.Toxicity.CODEC)
                .copyOnDeath()
                .build()
        );

    /** What the rare herbs a player has eaten made of their body; kept on death. They are the only client to know it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.List<net.ctd.ctdmod.herb.Constitution>>> CONSTITUTIONS =
        DR.register("constitutions", () ->
            AttachmentType.<java.util.List<net.ctd.ctdmod.herb.Constitution>>builder(() -> java.util.List.of())
                .serialize(net.ctd.ctdmod.herb.Constitution.CODEC.listOf())
                .sync((holder, to) -> holder == to && to.connection.hasChannel(SyncAttachmentsPayload.TYPE),
                    ByteBufCodecs.fromCodec(net.ctd.ctdmod.herb.Constitution.CODEC.listOf()).cast())
                .copyOnDeath()
                .build()
        );

    /** Alchemist level and known alchemy recipes; kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.alchemy.alchemist.Alchemist>> ALCHEMIST =
        DR.register("alchemist", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.alchemy.alchemist.Alchemist.BEGINNER)
                .serialize(net.ctd.ctdmod.alchemy.alchemist.Alchemist.CODEC)
                .copyOnDeath()
                .build()
        );

    /** Tamed flames and the active one; kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.alchemy.flame.PlayerFlames>> FLAMES =
        DR.register("flames", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.alchemy.flame.PlayerFlames.BEGINNER)
                .serialize(net.ctd.ctdmod.alchemy.flame.PlayerFlames.CODEC)
                .copyOnDeath()
                .build()
        );

    /** What a player has done lately with their style; forgotten when they leave. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.combat.mastery.MasteryJournal>> MASTERY_JOURNAL =
        DR.register("mastery_journal", () -> AttachmentType.builder(net.ctd.ctdmod.combat.mastery.MasteryJournal::new).build());

    /** Styles of fight a player has learned, and those they use; kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.combat.style.PlayerStyles>> COMBAT_STYLES =
        DR.register("combat_styles", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.combat.style.PlayerStyles.NONE)
                .serialize(net.ctd.ctdmod.combat.style.PlayerStyles.CODEC)
                .copyOnDeath()
                .build()
        );

    /** Skills a player has learned, and those they have at hand; kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.skill.PlayerSkills>> SKILLS =
        DR.register("skills", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.skill.PlayerSkills.NONE)
                .serialize(net.ctd.ctdmod.skill.PlayerSkills.CODEC)
                .copyOnDeath()
                .build()
        );

    /** The formation that a player chose to draw with their skill. They are the only client to know it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.minecraft.resources.ResourceLocation>> INSTANT_FORMATION =
        DR.register("instant_formation", () ->
            AttachmentType.builder(() -> net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "none"))
                .serialize(net.minecraft.resources.ResourceLocation.CODEC)
                .sync((holder, to) -> holder == to && to.connection != null && to.connection.hasChannel(SyncAttachmentsPayload.TYPE), net.minecraft.resources.ResourceLocation.STREAM_CODEC)
                .copyOnDeath()
                .build());

    /** Ticks the soul of a player can still stay away from their body, 0 when it is in it. Never saved: it is back when they are. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> SOUL_AWAY =
        DR.register("soul_away", () -> AttachmentType.builder(() -> 0).build());

    /** The skill a player is casting. Forgotten with them. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.skill.SkillCaster>> SKILL_CASTER =
        DR.register("skill_caster", () -> AttachmentType.builder(holder ->
                new net.ctd.ctdmod.skill.SkillCaster((net.minecraft.world.entity.player.Player) holder)).build());

    /** Game time until which the Qi of someone is sealed, see {@link net.ctd.ctdmod.skill.Seal}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SEALED_UNTIL =
        DR.register("sealed_until", () -> AttachmentType.builder(() -> 0L).build());

    /** The flying artifact a player has put in the world, see {@link net.ctd.ctdmod.cultivation.flight.ArtifactKeeping}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlacedArtifact>> PLACED_ARTIFACT =
        DR.register("placed_artifact", () ->
            AttachmentType.builder(() -> new PlacedArtifact(net.minecraft.Util.NIL_UUID, ItemStack.EMPTY))
                .serialize(PlacedArtifact.CODEC)
                .copyOnDeath()
                .build());

    /** The creature in the sleeve of a player; kept on death when there was no room for it to come out. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.skill.effect.SleeveKeep>> SLEEVE =
        DR.register("sleeve", () ->
            AttachmentType.builder(net.ctd.ctdmod.skill.effect.SleeveKeep::nothing)
                .serialize(net.ctd.ctdmod.skill.effect.SleeveKeep.CODEC)
                .copyOnDeath()
                .build()
        );

    /** Present on a player whose sleeve holds someone. All those who see them are told. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> SLEEVE_FULL =
        DR.register("sleeve_full", () ->
            AttachmentType.builder(() -> true)
                .sync((holder, to) -> to.connection != null && to.connection.hasChannel(SyncAttachmentsPayload.TYPE), ByteBufCodecs.BOOL)
                .build());

    /** Present on a player who is in the sleeve of another. All those who see them are told. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.skill.effect.SleeveStay>> IN_SLEEVE =
        DR.register("in_sleeve", () ->
            AttachmentType.builder(net.ctd.ctdmod.skill.effect.SleeveStay::nowhere)
                .sync((holder, to) -> to.connection != null && to.connection.hasChannel(SyncAttachmentsPayload.TYPE), net.ctd.ctdmod.skill.effect.SleeveStay.STREAM_CODEC)
                .build());

    /** Pill blessings waiting for the next Tribulation (protection, breakthrough). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.tribulation.TribulationBlessing>> TRIBULATION_BLESSING =
        DR.register("tribulation_blessing", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.tribulation.TribulationBlessing.NONE)
                .serialize(net.ctd.ctdmod.tribulation.TribulationBlessing.CODEC)
                .copyOnDeath()
                .build()
        );
}
