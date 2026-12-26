package net.ctd.ctdmod.command;

import net.ctd.ctdmod.combat.foe.Temperament;
import java.util.Arrays;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.world.phys.Vec3;
import java.util.stream.Stream;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.combat.mastery.StyleProgress;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.combat.style.StyleManualItem;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /ctd dev combat}: the forged weapons, the manuals of the styles, and a training dummy in front of the player, with a lever beside it. {@code /ctd dev style <style>}: learns a style. {@code /ctd dev foe <skill> <style> [temperament]}: a cultivator to fight. {@code /ctd dev bag [health]}: one that only takes blows. {@code /ctd dev mastery <style> <level> [points]}: learns a style up to a level. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CombatDevCommands {
    private static final int DISTANCE = 3;
    private static final String STYLE = "style";
    private static final String SKILL = "skill";
    private static final String HEALTH = "health";
    private static final String LEVEL = "level";
    private static final String POINTS = "points";
    private static final int BAG = 1000;
    /** The game lets nobody have more. */
    private static final int MOST = 1024;

    private CombatDevCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(Commands.literal("dev").then(Commands.literal("combat").executes(CombatDevCommands::prepare))
                        .then(Commands.literal("style").then(Commands.argument(STYLE, StringArgumentType.greedyString())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(styles(context), builder)).executes(CombatDevCommands::learn)))
                        .then(Commands.literal("mastery").then(Commands.argument(STYLE, ResourceLocationArgument.id())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(CombatStyles.learnable(context.getSource().registryAccess()), builder))
                                .then(Commands.argument(LEVEL, StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(MasteryLevel.values()).map(MasteryLevel::getSerializedName), builder))
                                        .executes(context -> master(context, -1))
                                        .then(Commands.argument(POINTS, IntegerArgumentType.integer(0)).executes(context -> master(context, IntegerArgumentType.getInteger(context, POINTS)))))))
                        .then(Commands.literal("bag").executes(context -> hang(context, BAG))
                                .then(Commands.argument(HEALTH, IntegerArgumentType.integer(1, MOST)).executes(context -> hang(context, IntegerArgumentType.getInteger(context, HEALTH)))))
                        .then(Commands.literal("foe").then(Commands.argument(SKILL, StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(DuelSkill.values()).map(DuelSkill::getSerializedName), builder))
                                .then(Commands.argument(STYLE, StringArgumentType.greedyString())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(opponents(context), builder)).executes(CombatDevCommands::challenge))))));
    }

    /** All the styles, the plain ones too. */
    private static Stream<String> styles(CommandContext<CommandSourceStack> context) {
        return context.getSource().registryAccess().registryOrThrow(CTDRegistries.COMBAT_STYLE).keySet().stream().map(ResourceLocation::getPath);
    }

    /** Each style, alone and with each temperament. */
    private static Stream<String> opponents(CommandContext<CommandSourceStack> context) {
        return styles(context).flatMap(style -> Stream.concat(Stream.of(style), Arrays.stream(Temperament.values()).map(one -> style + " " + one.getSerializedName())));
    }

    /** Learns a style and takes it. */
    private static int learn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String style = StringArgumentType.getString(context, STYLE);
        if (styles(context).noneMatch(style::equals)) {
            return 0;
        }
        PlayerStyles known = StyleKnowledge.of(player);
        StyleKnowledge.set(player, CombatStyles.weapon(style).equals(style) ? known.using(style) : known.with(style));
        context.getSource().sendSuccess(() -> CombatStyles.title(style), false);
        return 1;
    }

    /** Gives a style, a level in it, and as many points as it asks for unless told otherwise. */
    private static int master(CommandContext<CommandSourceStack> context, int points) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String style = ResourceLocationArgument.getId(context, STYLE).getPath();
        MasteryLevel level = MasteryLevel.CODEC.byName(StringArgumentType.getString(context, LEVEL));
        if (level == null || CombatStyles.learnable(player.registryAccess()).noneMatch(style::equals)) {
            return 0;
        }
        StyleProgress progress = new StyleProgress(level, points < 0 ? MasteryRules.of(player.registryAccess()).asks(level) : points);
        StyleKnowledge.set(player, StyleKnowledge.of(player).with(style).with(style, progress));
        context.getSource().sendSuccess(() -> CombatStyles.title(style).copy().append(" : ").append(level.title()), false);
        return 1;
    }

    /** Sets a cultivator of this skill before the player. */
    private static int challenge(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        DuelSkill skill = DuelSkill.CODEC.byName(StringArgumentType.getString(context, SKILL));
        String[] asked = StringArgumentType.getString(context, STYLE).split(" ", 2);
        String style = asked[0];
        Temperament temperament = asked.length > 1 ? Temperament.CODEC.byName(asked[1]) : Temperament.EVEN;
        WanderingCultivator foe = CTDEntities.WANDERING_CULTIVATOR.get().create(player.serverLevel());
        if (skill == null || temperament == null || foe == null || styles(context).noneMatch(style::equals)) {
            return 0;
        }
        foe.moveTo(player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(2 * DISTANCE)));
        foe.setYRot(player.getYRot() + 180);
        foe.become(skill, style);
        foe.setTemperament(temperament);
        player.serverLevel().addFreshEntity(foe);
        return 1;
    }

    /** Sets before the player someone who wants nothing, but whom blows push, throw up and break as anyone. */
    private static int hang(CommandContext<CommandSourceStack> context, int health) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        WanderingCultivator bag = CTDEntities.WANDERING_CULTIVATOR.get().create(player.serverLevel());
        if (bag == null) {
            return 0;
        }
        bag.moveTo(player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(DISTANCE)));
        bag.setYRot(player.getYRot() + 180);
        bag.setYHeadRot(bag.getYRot());
        // without a weapon they would not count as a fighter: neither thrown nor broken
        bag.become(DuelSkill.DISCIPLE, CombatStyles.SWORD);
        bag.makeIdle();
        bag.setPersistenceRequired();
        bag.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        bag.setHealth(health);
        bag.setCustomName(Component.translatable("entity.ctdmod.wandering_cultivator.bag"));
        player.serverLevel().addFreshEntity(bag);
        return 1;
    }

    private static int prepare(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ForgeWeapons.ALL.forEach(item -> player.getInventory().add(item.toStack()));
        CombatStyles.learnable(player.registryAccess()).forEach(style -> player.getInventory().add(StyleManualItem.of(style)));
        BlockPos pos = player.blockPosition().relative(player.getDirection(), DISTANCE);
        if (!player.level().getBlockState(pos).canBeReplaced()) {
            return 0;
        }
        player.level().setBlockAndUpdate(pos, CTDBlocks.TRAINING_DUMMY.block().defaultBlockState());
        BlockPos beside = pos.relative(player.getDirection().getClockWise());
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, player.getDirection());
        if (player.level().getBlockState(beside).canBeReplaced() && lever.canSurvive(player.level(), beside)) {
            player.level().setBlockAndUpdate(beside, lever);
        }
        return 1;
    }
}
