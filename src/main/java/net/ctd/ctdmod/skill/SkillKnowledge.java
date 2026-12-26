package net.ctd.ctdmod.skill;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.SyncSkillsPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The {@link PlayerSkills} of each player, which their own client knows too. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SkillKnowledge {
    private SkillKnowledge() {
    }

    public static PlayerSkills of(Player player) {
        return player.getData(CTDAttachments.SKILLS);
    }

    public static void set(ServerPlayer player, PlayerSkills skills) {
        if (!skills.equals(of(player))) {
            player.setData(CTDAttachments.SKILLS, skills);
            sync(player);
        }
    }

    /** From 1 on. */
    public static int rank(Player player, ResourceLocation id, Skill skill) {
        return skill.mastery().rank(of(player).uses(id));
    }

    /** A skill served its caster, who gets better at it. */
    static void used(ServerPlayer player, ResourceLocation id, Skill skill) {
        int before = rank(player, id, skill);
        set(player, of(player).used(id));
        int now = rank(player, id, skill);
        if (now > before) {
            player.displayClientMessage(Component.translatable("message.ctdmod.skill.rank", Skills.title(id), now), true);
        }
    }

    // the client's player is a new one each time, without the data
    private static void sync(Player player) {
        if (player instanceof ServerPlayer receiver && receiver.connection != null && receiver.connection.hasChannel(SyncSkillsPayload.TYPE)) {
            PacketDistributor.sendToPlayer(receiver, new SyncSkillsPayload(of(receiver)));
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }
}
