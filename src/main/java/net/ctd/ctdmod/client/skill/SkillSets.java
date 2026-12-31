package net.ctd.ctdmod.client.skill;

import java.util.Optional;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.ctd.ctdmod.network.UseSkillSetPayload;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Which set of skills the player wants at hand. One that is asked too early comes as soon as it can. */
final class SkillSets {
    private static final int NOTHING = -1;
    private static int wanted = NOTHING;

    private SkillSets() {
    }

    /** The one at hand, or the one that is about to be. */
    static int chosen(LocalPlayer player) {
        return wanted != NOTHING ? wanted : SkillKnowledge.of(player).set();
    }

    static void choose(int set) {
        wanted = set;
    }

    /** The next one that has something in it. */
    static void next(LocalPlayer player) {
        PlayerSkills skills = SkillKnowledge.of(player);
        for (int by = 1; by < PlayerSkills.SETS; by++) {
            int set = (chosen(player) + by) % PlayerSkills.SETS;
            if (!skills.isEmpty(set)) {
                choose(set);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("message.ctdmod.skill_set.alone", SkillKeys.SCREEN.getTranslatedKeyMessage()), true);
    }

    static void tick(@Nullable LocalPlayer player) {
        if (player == null || wanted == SkillKnowledge.of(player).set()) {
            wanted = NOTHING;
        }
        if (wanted == NOTHING || !SkillCaster.of(player).changeSet(wanted)) {
            return;
        }
        PacketDistributor.sendToServer(new UseSkillSetPayload(wanted));
        wanted = NOTHING;
        // The interface of the fight and the page show it already
        if (!CombatHud.showsFight() && Minecraft.getInstance().screen == null) {
            PlayerSkills skills = SkillKnowledge.of(player);
            player.displayClientMessage(Component.translatable("message.ctdmod.skill_set", skills.set() + 1,
                    skills.slots().stream().flatMap(Optional::stream).map(skill -> Skills.title(skill).getString()).collect(Collectors.joining(" · "))), true);
        }
    }
}
