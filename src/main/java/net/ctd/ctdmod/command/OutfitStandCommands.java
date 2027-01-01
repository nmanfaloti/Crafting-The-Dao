package net.ctd.ctdmod.command;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /ctd dev stands}: the outfits of no sect on stands before the player, a row for each style, from the lowest rank to the highest.
 * {@code /ctd dev stands <style>}: one style or sect; {@code all}: every outfit; {@code clear}: takes the stands away. New ones replace the last ones.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class OutfitStandCommands {
    private static final String STYLE = "style";
    private static final String ALL = "all";
    private static final String CLEAR = "clear";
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
                place(player.serverLevel(), middle.add(right.scale((i - (style.size() - 1) / 2.0) * APART)), ahead.getOpposite(), style.get(i));
                shown++;
            }
        }
        int count = shown;
        context.getSource().sendSuccess(() -> Component.translatable("message.ctdmod.outfit.shown", count), false);
        return shown;
    }

    private static void place(ServerLevel level, Vec3 where, Direction facing, Holder.Reference<Outfit> outfit) {
        ArmorStand stand = new ArmorStand(level, where.x, where.y, where.z);
        stand.setYRot(facing.toYRot());
        stand.setNoGravity(true);
        stand.addTag(TAG);
        stand.setCustomName(Component.translatable("message.ctdmod.outfit.whole", Outfit.title(outfit.key().location())));
        // its name shows when it is looked at: sixty of them at once cost more than what they wear
        stand.setCustomNameVisible(false);
        OutfitItem.all(outfit).forEach(piece -> stand.setItemSlot(stand.getEquipmentSlotForItem(piece), piece));
        level.addFreshEntity(stand);
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        int gone = clear(context.getSource().getLevel());
        context.getSource().sendSuccess(() -> Component.translatable("message.ctdmod.outfit.cleared", gone), false);
        return gone;
    }

    private static int clear(ServerLevel level) {
        List<? extends ArmorStand> stands = level.getEntities(EntityType.ARMOR_STAND, stand -> stand.getTags().contains(TAG));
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
