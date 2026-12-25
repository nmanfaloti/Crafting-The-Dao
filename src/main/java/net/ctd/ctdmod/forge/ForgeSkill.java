package net.ctd.ctdmod.forge;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * How good a player is at forging: each level raises the best that the numbers of their weapons can reach. Kept on death.
 *
 * @param level 1 to {@link #MAX_LEVEL}
 * @param xp    gained since that level
 */
public record ForgeSkill(int level, int xp) {
    public static final int MAX_LEVEL = 20;
    /** How much further each level pushes the best of every number (0.02 = 2 %). */
    private static final float MASTERY = 0.02f;
    private static final int XP_PER_RANK = 12;
    /** From one level to the next: {@code BASE * level ^ CURVE}, as for the alchemists. */
    private static final double BASE = 60;
    private static final double CURVE = 1.5;
    public static final ForgeSkill BEGINNER = new ForgeSkill(1, 0);

    public static final Codec<ForgeSkill> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, MAX_LEVEL).optionalFieldOf("level", 1).forGetter(ForgeSkill::level),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(ForgeSkill::xp)).apply(i, ForgeSkill::new));
    private static final StreamCodec<ByteBuf, ForgeSkill> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ForgeSkill::level, ByteBufCodecs.VAR_INT, ForgeSkill::xp, ForgeSkill::new);

    public ForgeSkill {
        level = Math.clamp(level, 1, MAX_LEVEL);
        xp = level == MAX_LEVEL ? 0 : Math.max(0, xp);
    }

    /** On the client, only the one of the local player is known. */
    public static ForgeSkill of(Player player) {
        return player.getData(Forge.SKILL.get());
    }

    /** How much further than usual the best of a number is, 0 for a beginner. */
    public float mastery() {
        return MASTERY * (level - 1);
    }

    public int xpToNext() {
        return level >= MAX_LEVEL ? 0 : (int) Math.round(BASE * Math.pow(level, CURVE));
    }

    ForgeSkill gain(int amount) {
        ForgeSkill now = new ForgeSkill(level, xp + amount);
        while (now.level < MAX_LEVEL && now.xp >= now.xpToNext()) {
            now = new ForgeSkill(now.level + 1, now.xp - now.xpToNext());
        }
        return now;
    }

    /** What a finished weapon teaches: more for a higher rank and a better quality. */
    static int xpOf(int rank, int grade) {
        return XP_PER_RANK * (rank + 1) * (1 + grade);
    }

    static void reward(ServerPlayer player, int xp) {
        ForgeSkill before = of(player);
        if (before.level == MAX_LEVEL) {
            return;
        }
        ForgeSkill after = before.gain(xp);
        set(player, after);
        player.sendSystemMessage(Component.translatable("forge_skill.ctdmod.gained", xp, after.xp, after.xpToNext()).withStyle(ChatFormatting.GRAY));
        if (after.level > before.level) {
            player.sendSystemMessage(Component.translatable("forge_skill.ctdmod.level_up", after.level, Math.round(after.mastery() * 100)).withStyle(ChatFormatting.GOLD));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 0.8f);
            player.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6f, 1.4f);
        }
    }

    static void set(ServerPlayer player, ForgeSkill skill) {
        player.setData(Forge.SKILL.get(), skill);
        sync(player);
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer smith && smith.connection != null && smith.connection.hasChannel(Sync.TYPE)) {
            PacketDistributor.sendToPlayer(smith, new Sync(of(smith)));
        }
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> sync(event.getEntity()));
        gameBus.addListener((PlayerEvent.PlayerRespawnEvent event) -> sync(event.getEntity()));
        gameBus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> sync(event.getEntity()));
        gameBus.addListener((RegisterCommandsEvent event) -> event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(Commands.literal("smith").then(Commands.literal("level").then(Commands.argument("level", IntegerArgumentType.integer(1, MAX_LEVEL)).executes(context -> {
                    int level = IntegerArgumentType.getInteger(context, "level");
                    set(context.getSource().getPlayerOrException(), new ForgeSkill(level, 0));
                    context.getSource().sendSuccess(() -> Component.translatable("forge_skill.ctdmod.level", level), false);
                    return level;
                }))))));
    }

    /** Server to client. */
    record Sync(ForgeSkill skill) implements CustomPacketPayload {
        static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sync_forge_skill"));
        static final StreamCodec<RegistryFriendlyByteBuf, Sync> STREAM_CODEC = ForgeSkill.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().map(Sync::new, Sync::skill);


        @Override
        public Type<Sync> type() {
            return TYPE;
        }

        void handle(IPayloadContext context) {
            context.enqueueWork(() -> context.player().setData(Forge.SKILL.get(), skill));
        }
    }
}
