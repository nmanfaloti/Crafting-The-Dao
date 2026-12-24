package net.ctd.ctdmod.data;

import com.mojang.serialization.Codec;
import net.ctd.ctdmod.CTDMod;
import net.neoforged.neoforge.attachment.AttachmentType;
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

    /** Pill blessings waiting for the next Tribulation (protection, breakthrough). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ctd.ctdmod.tribulation.TribulationBlessing>> TRIBULATION_BLESSING =
        DR.register("tribulation_blessing", () ->
            AttachmentType.builder(() -> net.ctd.ctdmod.tribulation.TribulationBlessing.NONE)
                .serialize(net.ctd.ctdmod.tribulation.TribulationBlessing.CODEC)
                .copyOnDeath()
                .build()
        );
}
