package net.ctd.ctdmod.command;

import java.util.List;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.village.murim.MurimVillageStructure;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.plan.Relief;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /ctd dev village <style> <size> [sect]}: a village in front of the player. {@code /ctd dev village event <name>}: something happens in the nearest one. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class VillageDevCommands {
    private static final String STYLE = "style";
    private static final String SIZE = "size";
    private static final String SECT = "sect";
    private static final String EVENT = "event";
    private static final int DISTANCE = 40;

    private VillageDevCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2)).then(Commands.literal("dev").then(Commands.literal("village")
                .then(Commands.literal(EVENT).then(Commands.argument(EVENT, ResourceLocationArgument.id()).suggests((context, builder) -> SharedSuggestionProvider.suggest(names(context, CTDRegistries.VILLAGE_EVENT), builder))
                        .executes(VillageDevCommands::happen)))
                .then(Commands.argument(STYLE, ResourceLocationArgument.id()).suggests((context, builder) -> SharedSuggestionProvider.suggest(names(context, CTDRegistries.VILLAGE_STYLE), builder))
                        .then(Commands.argument(SIZE, ResourceLocationArgument.id()).suggests((context, builder) -> SharedSuggestionProvider.suggest(names(context, CTDRegistries.VILLAGE_SIZE), builder))
                                .executes(context -> build(context, null))
                                .then(Commands.argument(SECT, ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Sect.all(context.getSource().registryAccess()).map(sect -> sect.key().location().getPath()), builder))
                                        .executes(context -> build(context, id(context, CTDRegistries.SECT, SECT).orElse(null)))))))));
    }

    private static Stream<String> names(CommandContext<CommandSourceStack> context, ResourceKey<? extends Registry<?>> registry) {
        return context.getSource().registryAccess().registryOrThrow(registry).keySet().stream().map(ResourceLocation::getPath);
    }

    /** By its name alone. */
    private static Optional<ResourceLocation> id(CommandContext<CommandSourceStack> context, ResourceKey<? extends Registry<?>> registry, String argument) {
        String name = ResourceLocationArgument.getId(context, argument).getPath();
        return context.getSource().registryAccess().registryOrThrow(registry).keySet().stream().filter(id -> id.getPath().equals(name)).findFirst();
    }

    private static int happen(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Optional<ResourceLocation> event = id(context, CTDRegistries.VILLAGE_EVENT, EVENT);
        Optional<Village> village = Villages.of(player.serverLevel()).all().stream().filter(one -> one.bounds().isPresent())
                .min(Comparator.comparingDouble(one -> one.bounds().get().getCenter().distSqr(player.blockPosition())));
        if (event.isEmpty() || village.isEmpty()) {
            return fail(context, "message.ctdmod.village.unknown_event");
        }
        if (!village.get().chronicle().begin(player.serverLevel(), village.get(), event.get())) {
            return fail(context, "message.ctdmod.village.no_event");
        }
        context.getSource().sendSuccess(() -> Component.translatable(event.get().toLanguageKey("village_event")), false);
        return 1;
    }

    private static int build(CommandContext<CommandSourceStack> context, @Nullable ResourceLocation sect) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        Optional<ResourceLocation> style = id(context, CTDRegistries.VILLAGE_STYLE, STYLE);
        Optional<ResourceLocation> size = id(context, CTDRegistries.VILLAGE_SIZE, SIZE);
        if (style.isEmpty() || size.isEmpty()) {
            return fail(context, "message.ctdmod.village.unknown");
        }
        BlockPos centre = player.blockPosition().relative(player.getDirection(), DISTANCE);
        var chunks = level.getChunkSource();
        var village = new MurimVillageStructure(new Structure.StructureSettings(HolderSet.direct()), ResourceKey.create(CTDRegistries.VILLAGE_STYLE, style.get()), ResourceKey.create(CTDRegistries.VILLAGE_SIZE, size.get()));
        // The world is there already: its ground is known
        IntBinaryOperator ground = (x, z) -> level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
        // Another one each time
        var generation = new Structure.GenerationContext(level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState(), level.getStructureManager(),
                level.getSeed() + level.getGameTime(), new ChunkPos(centre), level, biome -> true);
        Relief relief = new Relief(ground);
        Optional<MurimVillageStructure.Site> site = village.choose(generation, relief, List.of(centre), List.of(centre));
        Optional<ResourceLocation> guardian = Optional.ofNullable(sect).or(() -> village.sect(generation, centre));
        if (site.isEmpty() || guardian.isEmpty()) {
            return fail(context, "message.ctdmod.village.no_place");
        }
        List<StructurePiece> pieces = village.pieces(generation, site.get(), guardian.get());
        // The land is shaped after what is next to it
        BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow().inflatedBy(1);
        ChunkPos.rangeClosed(new ChunkPos(all.minX() >> 4, all.minZ() >> 4), new ChunkPos(all.maxX() >> 4, all.maxZ() >> 4)).forEach(chunk -> level.getChunk(chunk.x, chunk.z));
        for (StructurePiece piece : pieces) {
            BoundingBox box = piece.getBoundingBox();
            ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).forEach(chunk -> {
                piece.postProcess(level, level.structureManager(), chunks.getGenerator(), level.getRandom(),
                        new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ()), chunk, centre);
            });
        }
        BlockPos entrance = site.get().plan().entrance();
        context.getSource().sendSuccess(() -> Component.translatable("message.ctdmod.village.built", Component.translatable(guardian.get().toLanguageKey("sect")), entrance.getX(), entrance.getY() + 1, entrance.getZ()), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.translatable(message));
        return 0;
    }
}
