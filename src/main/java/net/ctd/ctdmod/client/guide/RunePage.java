package net.ctd.ctdmod.client.guide;

import java.util.List;

import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.client.ui.widget.UiItem;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiTexture;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * How to draw a rune, how it gets on with the others and what it does to each formation. All comes from its data.
 *
 * @param runes      all the runes, in the order of the guide
 * @param formations all the formations, in the order of the guide
 */
record RunePage(ResourceKey<FormationRune> key, FormationRune rune, List<Holder.Reference<FormationRune>> runes,
        List<Holder.Reference<Formation>> formations) implements GuidePage {
    private static final int SIGN_SIZE = 40;
    private static final int GAP = 6;

    static ResourceLocation idOf(ResourceKey<FormationRune> key) {
        return key.location().withPrefix("rune/");
    }

    @Override
    public ResourceLocation id() {
        return idOf(key);
    }

    @Override
    public Component title() {
        return GuideWriter.runeName(key, rune);
    }

    @Override
    public void write(GuideWriter writer) {
        ResourceLocation sign = FormationVertices.formationTexture(
                key.location().withPath(path -> "rune_" + path + "_lit"));
        ItemStack ingredient = new ItemStack(rune.ingredient(), rune.count());
        writer.row(GAP, UiTexture.region(sign, 0, 0, SIGN_SIZE, SIGN_SIZE, SIGN_SIZE, SIGN_SIZE),
                UiItem.of(ingredient).framed(),
                UiLabel.of(GuideWriter.text("rune.ingredient", rune.count(), ingredient.getHoverName())));
        writer.line(GuideWriter.text("min_level", rune.minLevel().displayName()));
        if (rune.rare()) {
            writer.line(GuideWriter.text("rune.rare"));
        }
        writeBonds(writer);
        writer.heading(GuideWriter.text("rune.effects"));
        writer.hint(GuideWriter.text("runes.strength"));
        for (Holder.Reference<Formation> formation : formations) {
            List<Component> effects = FormationPage.effectsOf(key, formation.value().runes());
            if (!effects.isEmpty()) {
                writer.link(Formation.displayName(formation.key()), FormationPage.idOf(formation.key()));
                effects.forEach(writer::line);
            }
        }
    }

    /** The runes it is in harmony or in conflict with, whichever of the two says so. */
    private void writeBonds(GuideWriter writer) {
        writer.heading(GuideWriter.text("rune.bonds"));
        for (Holder.Reference<FormationRune> other : runes) {
            Component name = GuideWriter.runeName(other.key(), other.value());
            if (rune.nourishes().filter(other.key()::equals).isPresent()
                    || other.value().nourishes().filter(key::equals).isPresent()) {
                writer.line(GuideWriter.text("rune.harmony", name));
            }
            if (rune.opposes().filter(other.key()::equals).isPresent()
                    || other.value().opposes().filter(key::equals).isPresent()) {
                writer.line(GuideWriter.text("rune.conflict", name));
            }
        }
    }
}
