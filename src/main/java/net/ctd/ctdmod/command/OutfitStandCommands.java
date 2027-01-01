package net.ctd.ctdmod.command;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.sect.outfit.Outfit;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.ctd.ctdmod.sect.outfit.SectOutfits;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /ctd dev stands}: the outfits of no sect on stands before the player, a row for each style, from the lowest rank to the highest.
 * {@code /ctd dev stands <style>}: one style or sect; {@code all}: every outfit; {@code clear}: takes the stands away. New ones replace the last ones.
 * To compare what they cost: {@code vanilla} and {@code bare} place as many stands as {@code all}, in armour of the game or in nothing, and {@code names} shows or hides the names of those that are there.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class OutfitStandCommands {
    private static final String STYLE = "style";
    private static final String ALL = "all";
    private static final String CLEAR = "clear";
    private static final String VANILLA = "vanilla";
    private static final String BARE = "bare";
    private static final String NAMES = "names";
    /** What stands wear in turn when they are in armour of the game. */
    private static final List<List<Item>> SETS = List.of(List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS),
            List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS),
            List.of(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS));
    /** Marks the stands that these commands have placed: no other is ever taken away. */
    private static final String TAG = "ctdmod.outfit_stand";
    /** What the names of outfits end with, in the order they are shown. Others come after. */
    private static final List<String> RANKS = List.of("earthly", "heavenly", "divine", "immortal", "primordial", "night", "dawn", "disciple", "expert", "master", "leader");
    /** In blocks: to the first row, between rows, and between two stands. */
    private static final int DISTANCE = 5;
    private static final int ROWS = 4;
    private static final int APART = 3;

    private OutfitStandCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2)).then(Commands.literal("dev").then(Commands.literal("stands")
                .executes(context -> show(context, SectOutfits.withoutSect(context.getSource().registryAccess())))
                .then(Commands.literal(ALL).executes(context -> show(context, Outfit.all(context.getSource().registryAccess()))))
                .then(Commands.literal(VANILLA).executes(context -> show(context, Outfit.all(context.getSource().registryAccess()), (outfit, place) -> SETS.get(place % SETS.size()).stream().map(ItemStack::new))))
                .then(Commands.literal(BARE).executes(context -> show(context, Outfit.all(context.getSource().registryAccess()), (outfit, place) -> Stream.empty())))
                .then(Commands.literal(NAMES).executes(OutfitStandCommands::toggleNames))
                .then(Commands.literal(CLEAR).executes(OutfitStandCommands::clear))
                .then(Commands.argument(STYLE, StringArgumentType.word()).suggests(OutfitStandCommands::styles).executes(OutfitStandCommands::showStyle)))));
    }

    private static CompletableFuture<Suggestions> styles(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        return SharedSuggestionProvider.suggest(Outfit.all(context.getSource().registryAccess()).map(OutfitStandCommands::style).distinct(), builder);
    }

    private static int showStyle(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String style = StringArgumentType.getString(context, STYLE);
        return show(context, Outfit.all(context.getSource().registryAccess()).filter(outfit -> style(outfit).equals(style)));
    }

    private static int show(CommandContext<CommandSourceStack> context, Stream<Holder.Reference<Outfit>> outfits) throws CommandSyntaxException {
        return show(context, outfits, (outfit, place) -> OutfitItem.all(outfit).stream());
    }

    /** @param clothes what the stand of each outfit wears, from the outfit and how many stands there are before it */
    private static int show(CommandContext<CommandSourceStack> context, Stream<Holder.Reference<Outfit>> outfits, BiFunction<Holder.Reference<Outfit>, Integer, Stream<ItemStack>> clothes)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Map<String, List<Holder.Reference<Outfit>>> rows = outfits.sorted(Comparator.comparingInt(OutfitStandCommands::rank)).collect(Collectors.groupingBy(OutfitStandCommands::style, TreeMap::new, Collectors.toList()));
        if (rows.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("message.ctdmod.outfit.none"));
            return 0;
        }
        clear(player.serverLevel());
        Direction ahead = player.getDirection();
        Vec3 right = Vec3.atLowerCornerOf(ahead.getClockWise().getNormal());
        Vec3 start = player.position().add(Vec3.atLowerCornerOf(ahead.getNormal()).scale(DISTANCE));
        int shown = 0;
        int row = 0;
        for (List<Holder.Reference<Outfit>> style : rows.values()) {
            Vec3 middle = start.add(Vec3.atLowerCornerOf(ahead.getNormal()).scale(row++ * ROWS));
            for (int i = 0; i < style.size(); i++) {
                place(player.serverLevel(), middle.add(right.scale((i - (style.size() - 1) / 2.0) * APART)), ahead.getOpposite(), style.get(i), clothes.apply(style.get(i), shown));
                shown++;
            }
        }
        int count = shown;
        context.getSource().sendSuccess(() -> Component.translatable("message.ctdmod.outfit.shown", count), false);
        return shown;
    }

    private static void place(ServerLevel level, Vec3 where, Direction facing, Holder.Reference<Outfit> outfit, Stream<ItemStack> clothes) {
        ArmorStand stand = new ArmorStand(level, where.x, where.y, where.z);
        stand.setYRot(facing.toYRot());
        stand.setNoGravity(true);
        stand.addTag(TAG);
        stand.setCustomName(Component.translatable("message.ctdmod.outfit.whole", Outfit.title(outfit.key().location())));
        // sixty names at once cost more than what the stands wear: they show when asked for
        stand.setCustomNameVisible(false);
        clothes.forEach(piece -> stand.setItemSlot(stand.getEquipmentSlotForItem(piece), piece));
        level.addFreshEntity(stand);
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        int gone = clear(context.getSource().getLevel());
        context.getSource().sendSuccess(() -> Component.translatable("message.ctdmod.outfit.cleared", gone), false);
        return gone;
    }

    private static int toggleNames(CommandContext<CommandSourceStack> context) {
        List<? extends ArmorStand> stands = placed(context.getSource().getLevel());
        boolean areShown = stands.stream().noneMatch(ArmorStand::isCustomNameVisible);
        stands.forEach(stand -> stand.setCustomNameVisible(areShown));
        context.getSource().sendSuccess(() -> Component.translatable(areShown ? "message.ctdmod.outfit.names_shown" : "message.ctdmod.outfit.names_hidden"), false);
        return stands.size();
    }

    private static List<? extends ArmorStand> placed(ServerLevel level) {
        return level.getEntities(EntityType.ARMOR_STAND, stand -> stand.getTags().contains(TAG));
    }

    private static int clear(ServerLevel level) {
        List<? extends ArmorStand> stands = placed(level);
        stands.forEach(ArmorStand::discard);
        return stands.size();
    }

    /** What comes before the rank in the name of an outfit: its style, or its sect. */
    private static String style(Holder.Reference<Outfit> outfit) {
        String name = outfit.key().location().getPath();
        int end = name.lastIndexOf('_');
        return end < 0 ? name : name.substring(0, end);
    }

    private static int rank(Holder.Reference<Outfit> outfit) {
        String name = outfit.key().location().getPath();
        int rank = RANKS.indexOf(name.substring(name.lastIndexOf('_') + 1));
        return rank < 0 ? RANKS.size() : rank;
    }
}
