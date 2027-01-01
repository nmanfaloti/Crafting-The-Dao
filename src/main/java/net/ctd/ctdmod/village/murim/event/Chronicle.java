package net.ctd.ctdmod.village.murim.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What happened in a village, what happens there and what will. */
public final class Chronicle {
    private static final long DAY = Level.TICKS_PER_DAY;
    /** Nobody asks what happened before that many times the longest rest. */
    private static final int LONG_AGO = 4;

    /** @param word for {@code news} in the talks */
    private record News(String word, long until) {
        private static final Codec<News> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.fieldOf("word").forGetter(News::word),
                Codec.LONG.fieldOf("until").forGetter(News::until)).apply(in, News::new));
    }

    private static final Codec<Set<UUID>> PEOPLE = UUIDUtil.CODEC.listOf().xmap(Set::copyOf, List::copyOf);

    public static final Codec<Chronicle> CODEC = RecordCodecBuilder.create(in -> in.group(
            Calendar.Plan.CODEC.optionalFieldOf("next").forGetter(all -> all.next),
            ResourceLocation.CODEC.optionalFieldOf("last").forGetter(all -> all.last),
            Happening.CODEC.optionalFieldOf("now").forGetter(all -> all.now),
            Aftermath.CODEC.optionalFieldOf("aftermath").forGetter(all -> all.aftermath),
            News.CODEC.optionalFieldOf("news").forGetter(all -> all.news),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Thanks.CODEC).fieldOf("thanks").forGetter(all -> Map.copyOf(all.thanks)),
            PEOPLE.fieldOf("friends").forGetter(all -> all.friends),
            Codec.LONG.fieldOf("seen").forGetter(all -> all.seen)).apply(in, Chronicle::new));

    private Optional<Calendar.Plan> next;
    private Optional<ResourceLocation> last;
    private Optional<Happening> now;
    private Optional<Aftermath> aftermath;
    private Optional<News> news;
    private final Map<UUID, Thanks> thanks;
    /** Those who helped once are never forgotten. */
    private final Set<UUID> friends;
    /** When a player was last near, by the clock of the world. */
    private long seen;
    /** Not kept: someone was there when what is planned could have begun, so that it did not happen out of sight. */
    private boolean isWitnessed;

    public Chronicle() {
        this(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Map.of(), Set.of(), 0);
    }

    private Chronicle(Optional<Calendar.Plan> next, Optional<ResourceLocation> last, Optional<Happening> now, Optional<Aftermath> aftermath, Optional<News> news, Map<UUID, Thanks> thanks, Set<UUID> friends, long seen) {
        this.next = next;
        this.last = last;
        this.now = now;
        this.aftermath = aftermath;
        this.news = news;
        this.thanks = new HashMap<>(thanks);
        this.friends = new HashSet<>(friends);
        this.seen = seen;
    }

    // ------------------------------------------------------------------ what happens

    /** Once a second while someone is near. */
    public void look(ServerLevel level, Village village, VillageLife life) {
        Calendar calendar = life.calendar();
        boolean isBack = level.getGameTime() - seen > calendar.away();
        seen = level.getGameTime();
        Villages.of(level).setDirty();
        thanks.values().removeIf(owed -> owed.until() < level.getDayTime());
        if (now.isPresent()) {
            if (isBack) {
                now.get().leave(level, village).ifPresent(left -> leave(level, left, calendar, level.getDayTime()));
                now = Optional.empty();
            } else if (now.get().look(level, village)) {
                now = Optional.empty();
            }
            return;
        }
        aftermath = aftermath.map(left -> left.apply(level, village)).filter(left -> !left.isDone());
        plan(level, village, calendar);
    }

    private void plan(ServerLevel level, Village village, Calendar calendar) {
        long time = level.getDayTime();
        long day = time / DAY;
        if (next.isEmpty()) {
            next = Optional.of(draw(level, village, calendar, day));
        } else if (time - next.get().at() > LONG_AGO * calendar.most() * DAY) {
            next = Optional.of(draw(level, village, calendar, day - 2L * calendar.most()));
        }
        Optional<Calendar.Plan> missed = Optional.empty();
        while (time > until(level, next.get())) {
            if (next.get().event().isPresent()) {
                missed = isWitnessed ? Optional.empty() : next;
            }
            isWitnessed = false;
            pass(level, village, calendar);
        }
        missed.filter(plan -> time - plan.at() < calendar.traces() * DAY)
                .ifPresent(plan -> plan.event().flatMap(name -> VillageEvent.of(level.registryAccess(), name)).flatMap(event -> event.missed(level, village)).ifPresent(left -> leave(level, left, calendar, plan.at())));
        if (time >= next.get().at()) {
            isWitnessed = true;
            next.get().event().filter(name -> begin(level, village, name)).ifPresent(name -> {
                isWitnessed = false;
                pass(level, village, calendar);
            });
        }
    }

    private Calendar.Plan draw(ServerLevel level, Village village, Calendar calendar, long day) {
        return calendar.draw(level.registryAccess(), calendar.size(village), last, day, level.getRandom());
    }

    /** What was planned is behind. */
    private void pass(ServerLevel level, Village village, Calendar calendar) {
        Calendar.Plan before = next.orElseThrow();
        last = before.event();
        next = Optional.of(draw(level, village, calendar, before.at() / DAY));
    }

    private static long until(ServerLevel level, Calendar.Plan plan) {
        return plan.event().flatMap(name -> VillageEvent.of(level.registryAccess(), name)).map(event -> plan.at() + Math.max(0, event.timing().until() - event.timing().from())).orElse(plan.at());
    }

    private void leave(ServerLevel level, Aftermath left, Calendar calendar, long at) {
        aftermath = Optional.of(left).filter(one -> !one.isDone());
        tell(left.news(), at + calendar.traces() * DAY);
    }

    /** @return whether it began; nothing else happens until it is over */
    public boolean begin(ServerLevel level, Village village, ResourceLocation event) {
        if (now.isPresent()) {
            return false;
        }
        seen = level.getGameTime();
        now = VillageEvent.of(level.registryAccess(), event).flatMap(rules -> rules.begin(level, village, event));
        Villages.of(level).setDirty();
        return now.isPresent();
    }

    public Optional<Happening> now() {
        return now;
    }

    public Optional<Calendar.Plan> next() {
        return next;
    }

    public Optional<Aftermath> aftermath() {
        return aftermath;
    }

    // ------------------------------------------------------------------ what is told of it

    public void tell(String word, long until) {
        news = Optional.of(new News(word, until));
    }

    /** What people talk of now. */
    public List<String> news(ServerLevel level) {
        List<String> all = new ArrayList<>();
        long time = level.getDayTime();
        news.filter(told -> told.until() > time).map(News::word).ifPresent(all::add);
        next.filter(plan -> plan.at() > time && plan.at() - time <= DAY).flatMap(Calendar.Plan::event).flatMap(name -> VillageEvent.of(level.registryAccess(), name)).flatMap(event -> event.timing().omen()).ifPresent(all::add);
        return all;
    }

    // ------------------------------------------------------------------ those who helped

    public void thank(UUID player, Thanks owed) {
        thanks.put(player, owed);
        friends.add(player);
    }

    public boolean isFriend(Player player) {
        return friends.contains(player.getUUID());
    }

    /** For a few days after they helped. */
    public boolean isThankful(Player player) {
        return Optional.ofNullable(thanks.get(player.getUUID())).filter(owed -> owed.until() >= player.level().getDayTime()).isPresent();
    }

    /** What they are to be given: only once. */
    public List<ItemStack> gift(Player player) {
        return isThankful(player) ? thanks.get(player.getUUID()).gift() : List.of();
    }

    public List<ItemStack> give(Player player) {
        List<ItemStack> gift = gift(player);
        thanks.computeIfPresent(player.getUUID(), (who, owed) -> new Thanks(owed.until(), List.of()));
        return gift.stream().map(ItemStack::copy).toList();
    }
}
