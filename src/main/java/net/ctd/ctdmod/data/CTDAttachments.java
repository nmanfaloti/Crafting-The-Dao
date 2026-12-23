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

    private CTDAttachments() {
        // Classe utilitaire : pas d'instanciation.
    }
}

