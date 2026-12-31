package net.ctd.ctdmod.village.murim.talk;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

/** The beds that are let for the night. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Lodging {
    /** Until this time of the next day. */
    private static final int MORNING = 1000;
    /** From here one wakes up in the morning. */
    private static final int DAWN = 23400;
    /** How far they see which bed is theirs. */
    private static final double SEEN = 32;

    private Lodging() {
    }

    public static Optional<BlockPos> bed(Village village, Player player) {
        return village.dealings().leases().entrySet().stream().filter(lease -> lease.getValue().who().equals(player.getUUID())).map(Map.Entry::getKey).findFirst();
    }

    /** One where nobody sleeps; those who live in the village leave theirs to the guests, except the one who lets it. */
    public static Optional<BlockPos> free(ServerLevel level, Village village, House inn, Villager host) {
        Optional<BlockPos> own = host.getBrain().getMemory(MemoryModuleType.HOME).map(GlobalPos::pos);
        return village.watch().rooms(level, inn).beds().stream().filter(bed -> !village.dealings().leases().containsKey(bed) && own.filter(bed::equals).isEmpty() && isEmpty(level, bed))
                .min(Comparator.<BlockPos>comparingInt(bed -> level.getPoiManager().getFreeTickets(bed) > 0 ? 0 : 1).thenComparing(Comparator.naturalOrder()));
    }

    private static boolean isEmpty(ServerLevel level, BlockPos bed) {
        BlockState state = level.getBlockState(bed);
        return state.getBlock() instanceof BedBlock && !state.getValue(BedBlock.OCCUPIED);
    }

    public static void let(ServerLevel level, Village village, BlockPos bed, Player player) {
        village.bounds().ifPresent(box -> level.getEntitiesOfClass(Villager.class, AABB.of(box).inflate(SEEN), one -> one.getBrain().getMemory(MemoryModuleType.HOME).filter(home -> home.pos().equals(bed)).isPresent())
                .forEach(one -> one.releasePoi(MemoryModuleType.HOME)));
        // Nobody else will find it free
        level.getPoiManager().take(kind -> kind.is(PoiTypes.HOME), (kind, pos) -> pos.equals(bed), bed, 1);
        long day = Notable.day(level);
        village.dealings().leases().put(bed, new Dealings.Lease(player.getUUID(), (day + 1) * Level.TICKS_PER_DAY + MORNING));
        Villages.of(level).setDirty();
    }

    /** Those that are over, and a sign on the others for those who pay for them. */
    static void look(ServerLevel level, Village village) {
        List.copyOf(village.dealings().leases().entrySet()).forEach(lease -> {
            BlockPos bed = lease.getKey();
            if (level.getDayTime() >= lease.getValue().until() || level.isLoaded(bed) && !(level.getBlockState(bed).getBlock() instanceof BedBlock)) {
                end(level, village, bed);
            } else if (level.getPlayerByUUID(lease.getValue().who()) instanceof ServerPlayer player && player.connection != null && !player.isSleeping() && bed.closerToCenterThan(player.position(), SEEN)) {
                level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, bed.getX() + 0.5, bed.getY() + 1, bed.getZ() + 0.5, 4, 0.4, 0.3, 0.4, 0);
            }
        });
    }

    private static void end(ServerLevel level, Village village, BlockPos bed) {
        village.dealings().leases().remove(bed);
        PoiManager places = level.getPoiManager();
        if (places.getType(bed).isPresent()) {
            places.release(bed);
        }
        Villages.of(level).setDirty();
    }

    private static Optional<Village> village(Level level, BlockPos bed) {
        return level instanceof ServerLevel world ? Villages.of(world).all().stream().filter(village -> village.dealings().leases().containsKey(bed)).findFirst() : Optional.empty();
    }

    @SubscribeEvent
    static void onSleep(CanPlayerSleepEvent event) {
        if (village(event.getLevel(), event.getPos()).filter(village -> !village.dealings().leases().get(event.getPos()).who().equals(event.getEntity().getUUID())).isPresent()) {
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
            event.getEntity().displayClientMessage(Component.translatable("message.ctdmod.village.bed_let"), true);
        }
    }

    /** They still come back to life at home. */
    @SubscribeEvent
    static void onSpawn(PlayerSetSpawnEvent event) {
        if (!event.isForced() && event.getNewSpawn() != null && village(event.getEntity().level(), event.getNewSpawn()).isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getSleepingPos().isPresent()) {
            BlockPos bed = player.getSleepingPos().get();
            int time = Notable.time(player.level());
            if (time >= DAWN || time < MORNING) {
                village(player.level(), bed).filter(village -> village.dealings().leases().get(bed).who().equals(player.getUUID())).ifPresent(village -> {
                    refresh(player);
                    end(player.serverLevel(), village, bed);
                });
            }
        }
    }

    public static void refresh(ServerPlayer player) {
        VillageLife.Night night = VillageLife.of(player.registryAccess()).night();
        ReserveQi.rendre(player, ReserveQi.max(player));
        player.addEffect(new MobEffectInstance(CTDMobEffects.QI_SPRING, night.lasts(), night.strength() - 1));
    }
}
