package net.ctd.ctdmod.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Dev command to look at a formed cauldron without building it or refining:
 * {@code /ctd dev cauldron <tier> [lid_closed]} builds the whole structure (with a campfire under the
 * core) a few blocks in front of the player, lid closed by default.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CauldronDevCommands {
    /** How far in front of the player the core is placed. */
    private static final int DISTANCE = 4;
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
                                                .executes(ctx -> spawn(ctx, BoolArgumentType.getBool(ctx, "lid_closed"))))))));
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
            cauldron.setLidPreviewClosed(lidClosed);
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Spawned " + id + " at " + core.toShortString()
                + (lidClosed ? " (lid closed)" : "")), false);
        return 1;
    }

    private static java.util.Optional<MultiblockPattern> pattern(ServerLevel level, ResourceKey<MultiblockPattern> key) {
        return level.registryAccess().registryOrThrow(CTDRegistries.MULTIBLOCK_PATTERN).getOptional(key);
    }
}
