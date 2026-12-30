package net.ctd.ctdmod.client.guide;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiItem;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.ManuscriptCopy;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneSupport;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.ctd.ctdmod.network.CopyManuscriptPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What a formation does, how to make its plan and what each rune does to it. All comes from its data.
 *
 * @param runes all the runes, in the order of the guide
 */
record FormationPage(ResourceKey<Formation> key, Formation formation, List<Holder.Reference<FormationRune>> runes)
        implements GuidePage {
    /** The strength of a rune alone. */
    private static final float NORMAL_STRENGTH = 1;
    /** How long each item is shown when an ingredient can be several ones. */
    private static final long MILLISECONDS_PER_ITEM = 1000;
    private static final int RECIPE_GAP = 2;

    static ResourceLocation idOf(ResourceKey<Formation> key) {
        return key.location().withPrefix("formation/");
    }

    @Override
    public ResourceLocation id() {
        return idOf(key);
    }

    @Override
    public Component title() {
        return Formation.displayName(key);
    }

    @Override
    public void write(GuideWriter writer) {
        String about = key.location().toLanguageKey("formation", "about");
        if (Language.getInstance().has(about)) {
            writer.paragraph(Component.translatable(about));
        }
        writeCopy(writer);
        writeRecipe(writer);
        writeConditions(writer);
        writeLevels(writer);
        writeRunes(writer);
    }

    /** Writes a manuscript for someone else, or says what is missing. */
    private void writeCopy(GuideWriter writer) {
        Player player = Minecraft.getInstance().player;
        Component cost = GuideWriter.text("copy.cost", ComponentUtils.formatList(
                ManuscriptCopy.cost(player, key).entrySet(), Component.literal(", "),
                asked -> GuideWriter.text("rune.ingredient", asked.getValue(), asked.getKey().getDescription())));
        writer.action(GuideWriter.text("copy"), () -> PacketDistributor.sendToServer(new CopyManuscriptPayload(key)),
                () -> ManuscriptCopy.problem(player, key).isEmpty(),
                () -> ManuscriptCopy.problem(player, key).orElse(cost));
    }

    private void writeRecipe(GuideWriter writer) {
        writer.heading(GuideWriter.text("recipe"));
        List<Ingredient> ingredients = PlanRecipes.ingredientsOf(key);
        if (ingredients.isEmpty()) {
            writer.hint(GuideWriter.text("recipe.unknown"));
            return;
        }
        Stream<UiElement> items = ingredients.stream()
                .map(ingredient -> new UiItem(() -> shownItem(ingredient)).framed());
        Stream<UiElement> result = Stream.of(Page.note(Component.literal("→")).color(UiTheme.BORDER),
                UiItem.of(FormationPlanItem.planOf(key)).framed());
        writer.row(RECIPE_GAP, Stream.concat(items, result).toArray(UiElement[]::new));
    }

    private static ItemStack shownItem(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY
                : items[(int) (Util.getMillis() / MILLISECONDS_PER_ITEM % items.length)];
    }

    private void writeConditions(GuideWriter writer) {
        writer.heading(GuideWriter.text("conditions"));
        writer.line(GuideWriter.text("min_level", formation.minLevel().displayName()));
        if (!formation.usesEnergy()) {
            writer.line(GuideWriter.text("energy.none"));
        } else if (formation.energyUse() == 1) {
            writer.line(GuideWriter.text("energy.normal"));
        } else {
            writer.line(GuideWriter.text("energy.times", RuneEffect.number(formation.energyUse())));
        }
        if (formation.onePerOwner()) {
            writer.line(GuideWriter.text("one_per_owner"));
        }
    }

    // LEVELS

    /** First what is the same at each level, then the rest level by level. */
    private void writeLevels(GuideWriter writer) {
        List<FormationLevel> levels = Arrays.stream(FormationLevel.values())
                .filter(level -> level.compareTo(formation.minLevel()) >= 0).toList();
        List<Component> common = formation.effect().describe(levels.getFirst()).stream()
                .filter(line -> levels.stream().allMatch(level -> formation.effect().describe(level).contains(line)))
                .toList();
        if (!common.isEmpty()) {
            writer.heading(GuideWriter.text("effects"));
            common.forEach(writer::line);
        }
        FormationLevel reached = Minecraft.getInstance().player.getData(CTDAttachments.FORMATION).level();
        for (FormationLevel level : levels) {
            if (level == reached) {
                writer.heading(GuideWriter.text("your_level", level.displayName()), UiTheme.GOOD_TEXT);
            } else {
                writer.heading(level.displayName());
            }
            formation.effect().describe(level).stream().filter(line -> !common.contains(line)).forEach(writer::line);
            writer.line(GuideWriter.text("size", formation.largestZone(BlockPos.ZERO, level).describe(),
                    formation.height(level)));
            if (formation.usesEnergy()) {
                writer.line(GuideWriter.text("crystal_time",
                        RuneEffect.number(formation.crystalTime(level) / formation.energyUse())));
            }
            writeSlots(writer, level);
        }
    }

    private void writeSlots(GuideWriter writer, FormationLevel level) {
        int slots = formation.runes().slotsAt(level);
        int rare = formation.runes().rareSlotsAt(level);
        if (rare > 0) {
            writer.line(GuideWriter.text("slots.rare", slots, rare));
        } else if (slots > 0) {
            writer.line(GuideWriter.text("slots", slots));
        }
    }

    // RUNES

    private void writeRunes(GuideWriter writer) {
        writer.heading(GuideWriter.text("runes"));
        if (formation.runes().effects().isEmpty()) {
            writer.paragraph(GuideWriter.text("runes.none"));
            return;
        }
        writer.hint(GuideWriter.text("runes.strength"));
        for (Holder.Reference<FormationRune> rune : runes) {
            List<Component> effects = effectsOf(rune.key(), formation.runes());
            if (!effects.isEmpty()) {
                writer.link(GuideWriter.runeName(rune.key(), rune.value()), RunePage.idOf(rune.key()));
                effects.forEach(writer::line);
            }
        }
    }

    /** What a rune does alone to a formation, one line for each effect. */
    static List<Component> effectsOf(ResourceKey<FormationRune> rune, RuneSupport support) {
        return support.effects().getOrDefault(rune, List.of()).stream()
                .map(effect -> effect.describe(NORMAL_STRENGTH)).toList();
    }
}
