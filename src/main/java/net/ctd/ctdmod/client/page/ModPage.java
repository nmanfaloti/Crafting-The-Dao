package net.ctd.ctdmod.client.page;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import net.ctd.ctdmod.client.combat.mastery.MasteryKeys;
import net.ctd.ctdmod.client.cultivation.CultivationKeys;
import net.ctd.ctdmod.client.formation.sect.SectScreen;
import net.ctd.ctdmod.client.guide.GuideScreen;
import net.ctd.ctdmod.client.skill.SkillKeys;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.network.PouvoirPayload;
import net.ctd.ctdmod.pouvoir.InventaireAme;
import net.ctd.ctdmod.pouvoir.Pouvoirs;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Les pages du mod, dans l'ordre de la barre du haut ({@link PageNav}). Une nouvelle page s'ajoute ici. */
public enum ModPage {
    CULTIVATION(CultivationKeys.NOM, player -> true, CultivationKeys::ouvrir),
    STYLES("key.ctdmod.mastery", player -> true, MasteryKeys::open),
    SKILLS("key.ctdmod.skills", player -> true, SkillKeys::open),
    FORMATIONS("key.ctdmod.formation_sect", player -> true, () -> Minecraft.getInstance().setScreen(new SectScreen())),
    /** Le serveur l'ouvre : c'est un inventaire. */
    SOUL(InventaireAme.TOUCHE, player -> Pouvoirs.aAtteint(player, CultivationTier.SOUL_FORMATION),
        () -> PacketDistributor.sendToServer(new PouvoirPayload(PouvoirPayload.Pouvoir.INVENTAIRE_AME))),
    /** Sans touche : c'est un livre, qu'il faut avoir sur soi. */
    GUIDE(null, player -> player.getInventory().contains(stack -> stack.is(CTDItems.FORMATION_TREATISE.asItem())), GuideScreen::open);

    private final String touche;
    private final Predicate<LocalPlayer> disponible;
    private final Runnable ouvrir;

    ModPage(String touche, Predicate<LocalPlayer> disponible, Runnable ouvrir) {
        this.touche = touche;
        this.disponible = disponible;
        this.ouvrir = ouvrir;
    }

    /** Celles que le joueur peut ouvrir, et celle où il est. */
    static List<ModPage> pour(LocalPlayer player, ModPage ouverte) {
        return Arrays.stream(values()).filter(page -> page == ouverte || page.disponible.test(player)).toList();
    }

    public Component nom() {
        return Component.translatable("page.ctdmod." + name().toLowerCase(Locale.ROOT));
    }

    /** Sa touche, telle que le joueur l'a réglée. */
    Optional<KeyMapping> touche() {
        return touche == null ? Optional.empty()
            : Arrays.stream(Minecraft.getInstance().options.keyMappings).filter(une -> une.getName().equals(touche)).findFirst();
    }

    /** Quitte la page en cours, avec son inventaire s'il y en a un, pour celle-ci. */
    void ouvrir() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player.containerMenu != player.inventoryMenu) {
            player.closeContainer();
        }
        ouvrir.run();
    }
}
