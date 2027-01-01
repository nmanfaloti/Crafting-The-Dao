package net.ctd.ctdmod.village.murim.folk;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.event.Chronicle;
import net.ctd.ctdmod.village.murim.notable.Tenant;
import net.ctd.ctdmod.village.murim.talk.Dealings;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** What a village remembers: its buildings, who lives there and who is missing. */
public final class Village {
    public static final Codec<Village> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.LONG.fieldOf("id").forGetter(village -> village.id),
            ResourceLocation.CODEC.fieldOf("sect").forGetter(village -> village.sect),
            Codec.STRING.fieldOf("cut").forGetter(village -> village.cut),
            House.CODEC.listOf().fieldOf("houses").forGetter(village -> village.houses),
            Slot.CODEC.listOf().fieldOf("slots").forGetter(village -> List.copyOf(village.slots.values())),
            Codec.LONG.fieldOf("evening").forGetter(village -> village.evening),
            Codec.unboundedMap(ResourceLocation.CODEC, Tenant.CODEC).optionalFieldOf("notables", Map.of()).forGetter(village -> village.notables),
            Dealings.CODEC.optionalFieldOf("dealings").forGetter(village -> Optional.of(village.dealings)),
            Chronicle.CODEC.optionalFieldOf("chronicle").forGetter(village -> Optional.of(village.chronicle))).apply(in, Village::new));
    private static final long NEVER = -1;

    private final long id;
    private final ResourceLocation sect;
    private final String cut;
    private final List<House> houses;
    private final Map<BlockPos, Slot> slots = new LinkedHashMap<>();
    private final Map<ResourceLocation, Tenant> notables;
    private final Dealings dealings;
    private final Chronicle chronicle;
    /** The last day a guest could come. */
    private long evening;
    /** Not kept: how it is now. */
    private final Watch watch = new Watch(this);
    @Nullable
    private BoundingBox bounds;

    Village(long id, ResourceLocation sect, String cut) {
        this(id, sect, cut, List.of(), List.of(), NEVER, Map.of(), Optional.empty(), Optional.empty());
    }

    private Village(long id, ResourceLocation sect, String cut, List<House> houses, List<Slot> slots, long evening, Map<ResourceLocation, Tenant> notables, Optional<Dealings> dealings,
            Optional<Chronicle> chronicle) {
        this.id = id;
        this.sect = sect;
        this.cut = cut;
        this.houses = new ArrayList<>(houses);
        this.evening = evening;
        this.notables = new HashMap<>(notables);
        this.dealings = dealings.orElseGet(Dealings::new);
        this.chronicle = chronicle.orElseGet(Chronicle::new);
        slots.forEach(slot -> this.slots.put(slot.at(), slot));
    }

    public long id() {
        return id;
    }

    public ResourceLocation sect() {
        return sect;
    }

    public String cut() {
        return cut;
    }

    public Dealings dealings() {
        return dealings;
    }

    public Chronicle chronicle() {
        return chronicle;
    }

    public Watch watch() {
        return watch;
    }

    // ------------------------------------------------------------------ its buildings

    void add(House house) {
        if (!houses.contains(house)) {
            houses.add(house);
            bounds = null;
        }
    }

    public List<House> houses() {
        return houses;
    }

    public Stream<House> houses(Collection<String> kinds) {
        return houses.stream().filter(house -> kinds.contains(house.kind()));
    }

    /** Around all of its buildings. */
    public Optional<BoundingBox> bounds() {
        if (bounds == null) {
            bounds = BoundingBox.encapsulatingBoxes(houses.stream().map(House::box).toList()).orElse(null);
        }
        return Optional.ofNullable(bounds);
    }

    // ------------------------------------------------------------------ its people

    public Collection<Slot> slots() {
        return slots.values();
    }

    /** They have this place, if nobody else does. */
    public void enroll(BlockPos at, Optional<String> rank, UUID who) {
        Slot had = slots.get(at);
        if (had == null || had.lost().isPresent()) {
            slots.put(at, new Slot(at, rank, who, Optional.empty(), Optional.ofNullable(had).flatMap(Slot::bed)));
        }
    }

    public void lose(BlockPos at, UUID who, long now, Optional<BlockPos> bed) {
        Slot had = slots.get(at);
        if (had != null && had.who().equals(who) && had.lost().isEmpty()) {
            slots.put(at, new Slot(at, had.rank(), who, Optional.of(now), bed.or(had::bed)));
        }
    }

    /** The last one who had this role. */
    public Optional<Tenant> tenant(ResourceLocation role) {
        return Optional.ofNullable(notables.get(role));
    }

    void enroll(ResourceLocation role, UUID who) {
        if (tenant(role).filter(had -> had.lost().isEmpty()).isEmpty()) {
            notables.put(role, new Tenant(who, Optional.empty()));
        }
    }

    void lose(ResourceLocation role, UUID who, long now) {
        notables.computeIfPresent(role, (name, had) -> had.who().equals(who) && had.lost().isEmpty() ? new Tenant(who, Optional.of(now)) : had);
    }

    /** They only go away: another may come at any time. */
    public void dismiss(ResourceLocation role) {
        notables.remove(role);
    }

    /** The members of its sect who are there now. */
    public List<WanderingCultivator> members(ServerLevel level) {
        List<WanderingCultivator> there = new ArrayList<>();
        for (Slot slot : slots.values()) {
            if (slot.rank().isPresent() && slot.lost().isEmpty() && level.getEntity(slot.who()) instanceof WanderingCultivator one && one.isAlive()) {
                there.add(one);
            }
        }
        return there;
    }

    /** Those who live there, without those everybody knows. */
    public List<Villager> residents(ServerLevel level) {
        List<Villager> there = new ArrayList<>();
        for (Slot slot : slots.values()) {
            if (slot.rank().isEmpty() && slot.lost().isEmpty() && level.getEntity(slot.who()) instanceof Villager one && one.isAlive()) {
                there.add(one);
            }
        }
        return there;
    }

    /** Whether this is the first time it is asked for this day. */
    boolean isNewEvening(long day) {
        boolean isNew = evening != day;
        evening = day;
        return isNew;
    }
}
