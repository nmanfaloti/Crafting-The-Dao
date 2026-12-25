package net.ctd.ctdmod.command;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.alchemy.pill.Pill;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.ItemDefinition;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.PillBirthPayload;
import net.ctd.ctdmod.network.RefiningFailurePayload;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Dev command to look at a formed cauldron without building it or refining:
 * {@code /ctd dev cauldron <tier> [lid_closed]} builds the whole structure (with a campfire under the
 * core) a few blocks in front of the player, lid closed by default.
 * {@code /ctd dev wear <points>} wears out the nearest cauldron that can wear, down to one point at most.
 * {@code /ctd dev birth <pill> <grade> [rank]} and {@code /ctd dev fail sludge|explosion} show the effects of a refining.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CauldronDevCommands {
    /** How far in front of the player the core is placed. */
    private static final int DISTANCE = 4;
    /** How far the previews look for a cauldron. */
    private static final int SEARCH = 12;
    private static final DynamicCommandExceptionType UNKNOWN_TIER =
            new DynamicCommandExceptionType(id -> Component.literal("Unknown cauldron tier: " + id));

    private CauldronDevCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("dev")
                        .then(Commands.literal("cauldron")
                                .then(Commands.argument("tier", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                                                ctx.getSource().registryAccess().registryOrThrow(CTDRegistries.CAULDRON_TIER)
                                                        .keySet(), builder))
                                        .executes(ctx -> spawn(ctx, true))
                                        .then(Commands.argument("lid_closed", BoolArgumentType.bool())
                                                .executes(ctx -> spawn(ctx, BoolArgumentType.getBool(ctx, "lid_closed"))))))
                        .then(Commands.literal("wear")
                                .then(Commands.argument("points", IntegerArgumentType.integer(0))
                                        .executes(CauldronDevCommands::wear)))
                        .then(Commands.literal("birth")
                                .then(Commands.argument("pill", ItemArgument.item(event.getBuildContext()))
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                                                CTDItems.pills().stream().map(ItemDefinition::id), builder))
                                        .then(Commands.argument("grade", IntegerArgumentType.integer(1, 4))
                                                .executes(ctx -> birth(ctx, 1))
                                                .then(Commands.argument("rank", IntegerArgumentType.integer(1, 4))
                                                        .executes(ctx -> birth(ctx, IntegerArgumentType.getInteger(ctx, "rank")))))))
                        .then(Commands.literal("fail")
                                .then(Commands.literal("sludge").executes(ctx -> fail(ctx, false)))
                                .then(Commands.literal("explosion").executes(ctx -> fail(ctx, true))))));
    }

    /** Shows how a pill of this grade and rank is born, over the nearest cauldron; nothing is made. */
    private static int birth(CommandContext<CommandSourceStack> ctx, int rank) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        BlockPos pos = nearestCauldron(player);
        int grade = IntegerArgumentType.getInteger(ctx, "grade");
        ItemStack stack = GradedItemStack.createFromStack(ItemArgument.getItem(ctx, "pill").createItemStack(1, false), grade).getStack();
        int color = Pill.of(player.registryAccess(), stack.getItem()).map(Pill::color).orElse(Pill.PLAIN_QI);
        PillBirthPayload payload = new PillBirthPayload(pos, stack, rank, grade, color, player.getRandom().nextLong(), true);
        if (player.serverLevel().getBlockEntity(pos) instanceof AlchemyCauldronEntity cauldron) {
            cauldron.showBirth(payload, () -> { });
        } else {
            CTDNetworking.sendNear(player.serverLevel(), pos.getCenter(), payload.radius(), payload);
        }
        return 1;
    }

    /** Shows a failed refining over the nearest cauldron; nothing is harmed. */
    private static int fail(CommandContext<CommandSourceStack> ctx, boolean exploded) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        BlockPos pos = nearestCauldron(player);
        CTDNetworking.sendNear(player.serverLevel(), pos.getCenter(), RefiningFailurePayload.RADIUS,
                new RefiningFailurePayload(pos, exploded, Pill.PLAIN_QI));
        return 1;
    }

    /** Makes the nearest cauldron that can wear lose exactly this many points, from new. */
    private static int wear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        AlchemyCauldronEntity cauldron = findCauldron(player, pot -> pot.tier().wears())
                .map(pos -> (AlchemyCauldronEntity) player.serverLevel().getBlockEntity(pos)).orElse(null);
        if (cauldron == null) {
            String wearing = player.registryAccess().registryOrThrow(CTDRegistries.CAULDRON_TIER).holders()
                    .filter(tier -> tier.value().wears()).map(tier -> tier.key().location().toString())
                    .collect(Collectors.joining(", "));
            ctx.getSource().sendFailure(Component.literal("No cauldron that can wear within " + SEARCH
                    + " blocks. Only these do: " + wearing));
            return 0;
        }
        int max = cauldron.tier().durability();
        cauldron.repair(max);
        cauldron.damage(Math.min(IntegerArgumentType.getInteger(ctx, "points"), max - 1));
        ctx.getSource().sendSuccess(() -> Component.literal("Durability: " + cauldron.durabilityLeft() + "/" + max), false);
        return 1;
    }

    /** The nearest cauldron, or a place in front of the player when there is none. */
    private static BlockPos nearestCauldron(ServerPlayer player) {
        return findCauldron(player, pot -> true)
                .orElseGet(() -> player.blockPosition().relative(player.getDirection(), DISTANCE));
    }

    private static Optional<BlockPos> findCauldron(ServerPlayer player, Predicate<AlchemyCauldronEntity> wanted) {
        return BlockPos.findClosestMatch(player.blockPosition(), SEARCH, SEARCH,
                pos -> player.serverLevel().getBlockEntity(pos) instanceof AlchemyCauldronEntity pot && wanted.test(pot))
                .map(BlockPos::immutable);
    }

    private static int spawn(CommandContext<CommandSourceStack> ctx, boolean lidClosed) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "tier");
        CauldronTier tier = level.registryAccess().registryOrThrow(CTDRegistries.CAULDRON_TIER)
                .getOptional(id).orElseThrow(() -> UNKNOWN_TIER.create(id));
        BlockPos core = player.blockPosition().relative(player.getDirection(), DISTANCE).above();

        level.setBlockAndUpdate(core.below(), Blocks.CAMPFIRE.defaultBlockState());
        level.setBlockAndUpdate(core, tier.core().defaultBlockState());
        tier.structure().flatMap(key -> pattern(level, key)).ifPresent(pattern -> {
            for (MultiblockPattern.Part part : pattern.parts()) {
                part.blocks().stream().findFirst().map(Holder::value).ifPresent(block ->
                        level.setBlockAndUpdate(core.offset(part.offset()), block.defaultBlockState()));
            }
        });
        if (level.getBlockEntity(core) instanceof AlchemyCauldronEntity cauldron) {
            if (cauldron.structure() != null) {
                cauldron.structure().tryAssemble(level, core);
            }
            cauldron.setLidShut(lidClosed);
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Spawned " + id + " at " + core.toShortString()
                + (lidClosed ? " (lid closed)" : "")), false);
        return 1;
    }

    private static Optional<MultiblockPattern> pattern(ServerLevel level, ResourceKey<MultiblockPattern> key) {
        return level.registryAccess().registryOrThrow(CTDRegistries.MULTIBLOCK_PATTERN).getOptional(key);
    }
}
