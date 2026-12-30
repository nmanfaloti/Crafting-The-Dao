package net.ctd.ctdmod.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.Seasons;
import net.ctd.ctdmod.season.StarRain;
import net.ctd.ctdmod.season.beast.BeastVisits;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Admin commands for the sky.
 * <ul>
 * <li>{@code /ctd season spring|summer|autumn|winter}</li>
 * <li>{@code /ctd stars}: a night with a rain of stars</li>
 * <li>{@code /ctd stars fall}: one star falls close by</li>
 * <li>{@code /ctd dragon}: the Azure Dragon comes in front of you, whatever the season; {@code /ctd dragon leave} sends it back</li>
 * <li>{@code /ctd bird}: the same with the Vermilion Bird; {@code /ctd tiger}: with the White Tiger; {@code /ctd tortoise}: with the Black Tortoise</li>
 * </ul>
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SeasonCommands {
    private static final int NIGHT = 15_000;
    private static final double BEAST_AHEAD = 48;

    private SeasonCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> seasons = Commands.literal("season");
        for (Season season : Season.values()) {
            seasons.then(Commands.literal(season.id()).executes(ctx -> {
                Seasons.set(ctx.getSource().getServer().overworld(), season);
                ctx.getSource().sendSuccess(season::displayName, true);
                return 1;
            }));
        }
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(seasons)
                .then(Commands.literal("stars").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getServer().overworld();
                    level.setDayTime(level.getDayTime() - level.getDayTime() % Level.TICKS_PER_DAY + NIGHT);
                    level.setWeatherParameters(Level.TICKS_PER_DAY, 0, false, false);
                    StarRain.start(level);
                    return 1;
                }).then(Commands.literal("fall").executes(ctx -> {
                    StarRain.fall(ctx.getSource().getLevel(), BlockPos.containing(ctx.getSource().getPosition()), ctx.getSource().getLevel().getRandom());
                    return 1;
                })))
                .then(beast("dragon", DivineKind.AZURE_DRAGON))
                .then(beast("bird", DivineKind.VERMILION_BIRD))
                .then(beast("tiger", DivineKind.WHITE_TIGER))
                .then(beast("tortoise", DivineKind.BLACK_TORTOISE)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> beast(String name, DivineKind kind) {
        return Commands.literal(name).executes(ctx -> {
            Vec3 ahead = Vec3.directionFromRotation(0, ctx.getSource().getRotation().y).scale(BEAST_AHEAD);
            BeastVisits.come(ctx.getSource().getServer().overworld(), kind, BlockPos.containing(ctx.getSource().getPosition().add(ahead)));
            return 1;
        }).then(Commands.literal("leave").executes(ctx -> {
            BeastVisits.leave(ctx.getSource().getServer().overworld(), kind);
            return 1;
        }));
    }
}
