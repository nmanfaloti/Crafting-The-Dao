package net.ctd.ctdmod.village.murim.talk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.DiscoveryRules;
import net.ctd.ctdmod.items.formation.FormationManuscriptItem;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** A family of what can be sold as a treasure, from {@code data/<namespace>/ctdmod/treasure/}: there is one of each family, and some more. */
public record Treasures(List<Entry> entries) {
    /**
     * One line: an item as it is, one drawn from a loot table, or the manuscript of a formation that wandering merchants may sell.
     *
     * @param chance compared with the others of the family
     */
    public record Entry(Optional<ItemStack> item, Optional<ResourceLocation> loot, boolean isManuscript, Price price, int chance) {
        private static final Codec<Entry> CODEC = RecordCodecBuilder.<Entry>create(in -> in.group(
                ItemStack.CODEC.optionalFieldOf("item").forGetter(Entry::item),
                ResourceLocation.CODEC.optionalFieldOf("loot").forGetter(Entry::loot),
                Codec.BOOL.optionalFieldOf("manuscript", false).forGetter(Entry::isManuscript),
                Price.CODEC.fieldOf("price").forGetter(Entry::price),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("chance", 1).forGetter(Entry::chance)).apply(in, Entry::new)).validate(entry ->
                (entry.item().isPresent() ? 1 : 0) + (entry.loot().isPresent() ? 1 : 0) + (entry.isManuscript() ? 1 : 0) == 1 ? DataResult.success(entry) : DataResult.error(() -> "One of item, loot and manuscript"));

        private Optional<ItemStack> make(ServerLevel level, RandomSource random) {
            if (isManuscript) {
                DiscoveryRules rules = DiscoveryRules.of(level.registryAccess());
                return Util.getRandomSafe(rules.merchants().stream().filter(merchant -> merchant.profession().isEmpty()).flatMap(merchant -> rules.soldBy(merchant, level.registryAccess()).stream()).toList(), random)
                        .map(FormationManuscriptItem::of);
            }
            return item.map(ItemStack::copy).or(() -> loot.flatMap(table -> draw(level, table)));
        }

        private static Optional<ItemStack> draw(ServerLevel level, ResourceLocation table) {
            LootTable found = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table));
            return found.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST)).stream().filter(stack -> !stack.isEmpty()).findFirst();
        }
    }

    public static final Codec<Treasures> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.nonEmptyList(Entry.CODEC.listOf()).fieldOf("entries").forGetter(Treasures::entries)).apply(in, Treasures::new));

    /** Before one gives up finding something that is not there yet. */
    private static final int TRIES = 12;

    /** Those of a village now. @param more besides one of each family @param days after which they are all new */
    public static Dealings.Stock stock(ServerLevel level, Village village, int more, int days) {
        long round = Math.floorDiv(Notable.day(level) + Math.floorMod(village.id(), days), days);
        Dealings.Stock now = village.dealings().stock().filter(stock -> stock.round() == round).orElse(null);
        if (now == null) {
            now = new Dealings.Stock(round, draw(level, more));
            village.dealings().stock(now);
            Villages.of(level).setDirty();
        }
        return now;
    }

    private static List<Dealings.Ware> draw(ServerLevel level, int more) {
        List<Treasures> families = level.registryAccess().registryOrThrow(CTDRegistries.TREASURE).entrySet().stream().sorted(Comparator.comparing(family -> family.getKey().location())).map(Map.Entry::getValue).toList();
        RandomSource random = level.getRandom();
        List<Dealings.Ware> wares = new ArrayList<>();
        families.forEach(family -> add(level, wares, family, random));
        for (int i = 0; i < more && !families.isEmpty(); i++) {
            add(level, wares, families.get(random.nextInt(families.size())), random);
        }
        return List.copyOf(wares);
    }

    private static void add(ServerLevel level, List<Dealings.Ware> wares, Treasures family, RandomSource random) {
        for (int i = 0; i < TRIES; i++) {
            Entry entry = family.pick(random);
            Optional<ItemStack> stack = entry.make(level, random);
            if (stack.isPresent() && wares.stream().noneMatch(ware -> ItemStack.isSameItemSameComponents(ware.stack(), stack.get()))) {
                wares.add(new Dealings.Ware(stack.get(), entry.price(), false));
                return;
            }
        }
    }

    private Entry pick(RandomSource random) {
        int left = random.nextInt(entries.stream().mapToInt(Entry::chance).sum());
        for (Entry entry : entries) {
            left -= entry.chance();
            if (left < 0) {
                return entry;
            }
        }
        return entries.getLast();
    }
}
