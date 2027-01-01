package net.ctd.ctdmod.village.murim.folk;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.sect.SectMember;
import net.ctd.ctdmod.village.murim.notable.Notables;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The villages of a world. Those made before they were remembered are not there: nothing changes for them. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Villages extends SavedData {
    private static final String FILE = "ctdmod_villages";
    private static final String ALL = "Villages";
    /** Each village is looked at once in this many ticks. */
    private static final int EVERY = 20;

    /** What a building tells when it is made: that may be while the world is, on another thread. */
    private record News(ResourceKey<Level> world, long village, ResourceLocation sect, String cut, House house) {
    }

    private static final Queue<News> NEWS = new ConcurrentLinkedQueue<>();

    private final Map<Long, Village> villages = new LinkedHashMap<>();

    private Villages() {
    }

    public static Villages of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(Villages::new, Villages::load), FILE);
    }

    private static Villages load(CompoundTag tag, HolderLookup.Provider registries) {
        Villages all = new Villages();
        Village.CODEC.listOf().parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(ALL)).resultOrPartial(CTDMod.LOGGER::error).ifPresent(kept -> kept.forEach(village -> all.villages.put(village.id(), village)));
        return all;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(ALL, Village.CODEC.listOf().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), java.util.List.copyOf(villages.values())).getOrThrow());
        return tag;
    }

    public Collection<Village> all() {
        return villages.values();
    }

    public Optional<Village> get(long id) {
        return Optional.ofNullable(villages.get(id));
    }

    /** That of this one, if they have one. */
    public static Optional<Village> of(Entity one) {
        return one.level() instanceof ServerLevel level ? enrolled(one).flatMap(enrolled -> of(level).get(enrolled.village())) : Optional.empty();
    }

    public static Optional<Enrolled> enrolled(Entity one) {
        return one.hasData(CTDAttachments.RESIDENT) ? Optional.of(one.getData(CTDAttachments.RESIDENT)) : one.hasData(CTDAttachments.DUTY) ? Optional.of(one.getData(CTDAttachments.DUTY)) : Optional.empty();
    }

    /** A building has just been made. On any thread. */
    public static void tell(ServerLevel level, long village, ResourceLocation sect, String cut, House house) {
        NEWS.add(new News(level.dimension(), village, sect, cut, house));
    }

    /** What was told until now. */
    public static void hear(ServerLevel level) {
        for (var each = NEWS.iterator(); each.hasNext();) {
            News news = each.next();
            if (news.world() == level.dimension()) {
                each.remove();
                Villages all = of(level);
                all.villages.computeIfAbsent(news.village(), id -> new Village(id, news.sect(), news.cut())).add(news.house());
                all.setDirty();
            }
        }
    }

    /** Someone comes in the world, or back to it. */
    static void enroll(ServerLevel level, Entity one) {
        hear(level);
        of(one).ifPresent(village -> enrolled(one).flatMap(Enrolled::place).ifPresent(at -> {
            village.enroll(at, one instanceof WanderingCultivator member ? member.member().map(SectMember::rank) : Optional.empty(), one.getUUID());
            of(level).setDirty();
        }));
        role(one).ifPresent(role -> of(one).ifPresent(village -> {
            village.enroll(role, one.getUUID());
            of(level).setDirty();
        }));
    }

    static void lose(ServerLevel level, Entity one) {
        of(one).ifPresent(village -> enrolled(one).flatMap(Enrolled::place).ifPresent(at -> {
            village.lose(at, one.getUUID(), level.getGameTime(), one instanceof Villager villager ? villager.getBrain().getMemory(MemoryModuleType.HOME).map(GlobalPos::pos) : Optional.empty());
            of(level).setDirty();
        }));
        role(one).ifPresent(role -> of(one).ifPresent(village -> {
            village.lose(role, one.getUUID(), level.getGameTime());
            of(level).setDirty();
        }));
    }

    private static Optional<ResourceLocation> role(Entity one) {
        return one instanceof Villager villager ? Notables.role(villager) : Optional.empty();
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!NEWS.isEmpty()) {
            hear(level);
        }
        Villages all = of(level);
        if (all.villages.isEmpty()) {
            return;
        }
        VillageLife life = VillageLife.of(level.registryAccess());
        for (Village village : all.villages.values()) {
            if (Math.floorMod(level.getGameTime() + Long.hashCode(village.id()), EVERY) == 0 && isAwake(level, village, life.awake())) {
                live(level, village);
            }
        }
    }

    /** What happens in a village while someone is near. */
    public static void live(ServerLevel level, Village village) {
        VillageLife life = VillageLife.of(level.registryAccess());
        village.watch().look(level, life);
        if (Newcomers.come(level, village, life)) {
            of(level).setDirty();
        }
        Notables.come(level, village, life);
        village.dealings().look(level, village, life);
        village.chronicle().look(level, village, life);
    }

    private static boolean isAwake(ServerLevel level, Village village, int distance) {
        Optional<BoundingBox> around = village.bounds().map(box -> box.inflatedBy(distance));
        return around.isPresent() && level.players().stream().anyMatch(player -> !player.isSpectator() && around.get().isInside(player.blockPosition()));
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        NEWS.clear();
    }
}
