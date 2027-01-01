package net.ctd.ctdmod.village.murim.notable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.Newcomers;
import net.ctd.ctdmod.village.murim.folk.Resident;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;

/** Who comes to be the {@link Notable} of a village. */
public final class Notables {
    private Notables() {
    }

    /** One at a time. Their place is taken when they come in the world. */
    public static void come(ServerLevel level, Village village, VillageLife life) {
        for (Map.Entry<ResourceKey<Notable>, Notable> each : Notable.all(level.registryAccess())) {
            ResourceLocation role = each.getKey().location();
            List<Notable.Stay> stays = each.getValue().stays(village, Notable.day(level));
            Optional<Tenant> before = village.tenant(role);
            if (stays.isEmpty() || before.filter(one -> one.lost().filter(lost -> level.getGameTime() - lost >= life.newcomers().resident()).isEmpty()).isPresent()) {
                continue;
            }
            // The first one was always there; the others come by the street
            Optional<BlockPos> there = Notable.at(stays, Notable.time(level)).flatMap(stay -> Spot.of(level, village, stay)).map(Spot.Place::at);
            if (there.isEmpty()) {
                continue;
            }
            boolean isFirst = before.isEmpty() && each.getValue().livesIn(village) && Newcomers.isUnseen(level, there.get(), life.newcomers().unseen());
            Optional<BlockPos> at = isFirst ? there : Newcomers.unseen(level, village, life.newcomers().unseen());
            if (at.isPresent()) {
                create(level, village, life, role, at.get());
                return;
            }
        }
    }

    public static void create(ServerLevel level, Village village, VillageLife life, ResourceLocation role, BlockPos at) {
        Villager one = EntityType.VILLAGER.create(level);
        if (one != null) {
            one.setData(CTDAttachments.RESIDENT, Resident.draw(life.looks(), village.id(), Optional.empty(), village.cut(), level.getRandom()).as(role));
            one.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            // no other trade
            one.setVillagerData(one.getVillagerData().setProfession(VillagerProfession.NITWIT));
            one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
            one.setPersistenceRequired();
            level.addFreshEntity(one);
        }
    }

    public static Optional<ResourceLocation> role(LivingEntity one) {
        return one.hasData(CTDAttachments.RESIDENT) ? one.getData(CTDAttachments.RESIDENT).role() : Optional.empty();
    }

    /** Only told to those who talk to them. */
    public static Component name(ServerLevel level, LivingEntity one) {
        Names names = VillageLife.of(level.registryAccess()).names();
        boolean isWoman = one.hasData(CTDAttachments.RESIDENT) && one.getData(CTDAttachments.RESIDENT).woman();
        String full = names.full(one.getUUID(), isWoman);
        return role(one).flatMap(role -> Notable.of(level.registryAccess(), role).filter(rules -> rules.names() > 0)
                .<Component>map(rules -> Component.translatable(Notable.key(role) + ".name." + (1 + RandomSource.create(one.getUUID().getMostSignificantBits()).nextInt(rules.names())), names.family(one.getUUID()), full)))
                .orElseGet(() -> Component.literal(full));
    }
}
