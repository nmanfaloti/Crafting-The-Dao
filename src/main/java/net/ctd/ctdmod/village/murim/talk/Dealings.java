package net.ctd.ctdmod.village.murim.talk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.ctd.ctdmod.village.murim.talk.site.Site;
import net.ctd.ctdmod.village.murim.talk.site.SiteSearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a village has let, sold and heard of. */
public final class Dealings {
    /** @param until by the time of the day of the world, that a night of sleep moves */
    public record Lease(UUID who, long until) {
    }

    private record Let(BlockPos bed, UUID who, long until) {
        private static final Codec<Let> CODEC = RecordCodecBuilder.create(in -> in.group(
                BlockPos.CODEC.fieldOf("bed").forGetter(Let::bed),
                UUIDUtil.CODEC.fieldOf("who").forGetter(Let::who),
                Codec.LONG.fieldOf("until").forGetter(Let::until)).apply(in, Let::new));
    }

    /** One of a kind: the first who pays has it. */
    public record Ware(ItemStack stack, Price price, boolean isSold) {
        private static final Codec<Ware> CODEC = RecordCodecBuilder.create(in -> in.group(
                ItemStack.CODEC.fieldOf("stack").forGetter(Ware::stack),
                Price.CODEC.fieldOf("price").forGetter(Ware::price),
                Codec.BOOL.fieldOf("sold").forGetter(Ware::isSold)).apply(in, Ware::new));
    }

    /** @param round the wares are new with each one */
    public record Stock(long round, List<Ware> wares) {
        private static final Codec<Stock> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.LONG.fieldOf("round").forGetter(Stock::round),
                Ware.CODEC.listOf().fieldOf("wares").forGetter(Stock::wares)).apply(in, Stock::new));

        public Stock sell(int number) {
            List<Ware> after = new ArrayList<>(wares);
            Ware ware = after.get(number);
            after.set(number, new Ware(ware.stack(), ware.price(), true));
            return new Stock(round, List.copyOf(after));
        }
    }

    public static final Codec<Dealings> CODEC = RecordCodecBuilder.create(in -> in.group(
            Let.CODEC.listOf().fieldOf("leases").forGetter(all -> all.leases.entrySet().stream().map(lease -> new Let(lease.getKey(), lease.getValue().who(), lease.getValue().until())).toList()),
            Stock.CODEC.optionalFieldOf("stock").forGetter(all -> all.stock),
            Site.CODEC.listOf().optionalFieldOf("sites").forGetter(all -> all.sites)).apply(in, Dealings::new));

    private final Map<BlockPos, Lease> leases = new HashMap<>();
    private Optional<Stock> stock;
    /** Nothing until they were all looked for. */
    private Optional<List<Site>> sites;
    @Nullable
    private SiteSearch search;
    /** Not kept: what each player was told on this day. */
    private final Map<UUID, Set<String>> told = new HashMap<>();
    private long day;

    public Dealings() {
        this(List.of(), Optional.empty(), Optional.empty());
    }

    private Dealings(List<Let> leases, Optional<Stock> stock, Optional<List<Site>> sites) {
        leases.forEach(lease -> this.leases.put(lease.bed(), new Lease(lease.who(), lease.until())));
        this.stock = stock;
        this.sites = sites;
    }

    public Map<BlockPos, Lease> leases() {
        return leases;
    }

    public Optional<Stock> stock() {
        return stock;
    }

    public void stock(Stock now) {
        stock = Optional.of(now);
    }

    public List<Site> sites() {
        return sites.orElse(List.of());
    }

    public void sites(List<Site> known) {
        sites = Optional.of(List.copyOf(known));
    }

    /** What this player was told today, by the name each reply gives to it. */
    public Set<String> told(Player player, long today) {
        if (day != today) {
            told.clear();
            day = today;
        }
        return told.computeIfAbsent(player.getUUID(), who -> new HashSet<>());
    }

    /** While someone is near. */
    public void look(ServerLevel level, Village village, VillageLife life) {
        Lodging.look(level, village);
        if (sites.isPresent() || village.bounds().isEmpty() || Notable.all(level.registryAccess()).stream().noneMatch(one -> one.getValue().livesIn(village))) {
            return;
        }
        if (search == null) {
            search = new SiteSearch(level, village.id(), village.bounds().get().getCenter(), life.news());
        }
        search.go(level).ifPresent(found -> {
            sites = Optional.of(found);
            search = null;
            Villages.of(level).setDirty();
        });
    }
}
