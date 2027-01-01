package net.ctd.ctdmod.village.murim.event;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.Newcomers;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/**
 * What an event nobody saw leaves: it is done where no player looks, as the village comes back in the world.
 *
 * @param news   what is told of it
 * @param dead   villagers who are no longer there
 * @param chests how many are found empty
 */
public record Aftermath(String news, int dead, int chests) {
    static final Codec<Aftermath> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.fieldOf("news").forGetter(Aftermath::news),
            Codec.INT.fieldOf("dead").forGetter(Aftermath::dead),
            Codec.INT.fieldOf("chests").forGetter(Aftermath::chests)).apply(in, Aftermath::new));

    /** @return what is still to be done */
    Aftermath apply(ServerLevel level, Village village) {
        int unseen = VillageLife.of(level.registryAccess()).newcomers().unseen();
        int stillDead = dead;
        if (stillDead > 0) {
            List<Villager> there = village.residents(level).stream().filter(one -> one.getData(CTDAttachments.RESIDENT).role().isEmpty() && Newcomers.isUnseen(level, one.blockPosition(), unseen)).toList();
            for (Villager one : there.subList(0, Math.min(stillDead, there.size()))) {
                one.discard();
                stillDead--;
            }
        }
        int stillFull = chests;
        if (stillFull > 0) {
            for (RandomizableContainerBlockEntity chest : Stores.untouched(level, village)) {
                if (stillFull > 0 && Newcomers.isUnseen(level, chest.getBlockPos(), unseen)) {
                    Stores.empty(chest);
                    stillFull--;
                }
            }
        }
        return new Aftermath(news, stillDead, stillFull);
    }

    boolean isDone() {
        return dead <= 0 && chests <= 0;
    }
}
