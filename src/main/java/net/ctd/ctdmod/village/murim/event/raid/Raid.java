package net.ctd.ctdmod.village.murim.event.raid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.event.Aftermath;
import net.ctd.ctdmod.village.murim.event.Calendar;
import net.ctd.ctdmod.village.murim.event.EventType;
import net.ctd.ctdmod.village.murim.event.EventTypes;
import net.ctd.ctdmod.village.murim.event.Happening;
import net.ctd.ctdmod.village.murim.event.Stores;
import net.ctd.ctdmod.village.murim.event.Thanks;
import net.ctd.ctdmod.village.murim.event.VillageEvent;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.furniture.FurnitureBlock;
import net.ctd.ctdmod.village.murim.furniture.Struck;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** An attack that goes on: nothing is decided beforehand, those who fight decide it. */
public final class Raid implements Happening {
    /** They must rest before the sun rises, unless they came just before it. */
    private static final int SHORTEST = 3000;
    /** Those who are lost far from the village are counted out after so many ticks. */
    private static final int LOST = 1200;
    private static final float GONG = 3;
    private static final float DEEP = 0.5f;

    private static final Codec<Set<UUID>> PEOPLE = UUIDUtil.CODEC.listOf().xmap(Set::copyOf, List::copyOf);

    /** @param at by the clock of the world */
    private record Outcome(boolean isWon, long at) {
        private static final Codec<Outcome> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.BOOL.fieldOf("won").forGetter(Outcome::isWon),
                Codec.LONG.fieldOf("at").forGetter(Outcome::at)).apply(in, Outcome::new));
    }

    public static final MapCodec<Raid> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ResourceLocation.CODEC.fieldOf("event").forGetter(raid -> raid.event),
            Codec.LONG.fieldOf("id").forGetter(raid -> raid.id),
            Codec.LONG.fieldOf("until").forGetter(raid -> raid.until),
            Codec.INT.fieldOf("strength").forGetter(raid -> raid.strength),
            Codec.INT.fieldOf("folk").forGetter(raid -> raid.folk),
            PEOPLE.fieldOf("raiders").forGetter(raid -> raid.raiders),
            UUIDUtil.CODEC.optionalFieldOf("chief").forGetter(raid -> raid.chief),
            PEOPLE.fieldOf("helpers").forGetter(raid -> raid.helpers),
            BlockPos.CODEC.listOf().fieldOf("looted").forGetter(raid -> List.copyOf(raid.looted)),
            Codec.INT.fieldOf("fallen").forGetter(raid -> raid.fallen),
            Codec.BOOL.fieldOf("seen").forGetter(raid -> raid.isSeen),
            Outcome.CODEC.optionalFieldOf("outcome").forGetter(raid -> raid.outcome)).apply(in, Raid::new));

    private final ResourceLocation event;
    private final long id;
    /** By the time of the day of the world. */
    private final long until;
    private final int strength;
    /** How many villagers there were. */
    private final int folk;
    private final Set<UUID> raiders;
    private final Optional<UUID> chief;
    private final Set<UUID> helpers;
    private final Set<BlockPos> looted;
    private int fallen;
    private boolean isSeen;
    private Optional<Outcome> outcome;
    /** Not kept: what they can still take, and when one of them was last there. */
    private List<RandomizableContainerBlockEntity> chests = List.of();
    private long there;

    private Raid(ResourceLocation event, long id, long until, int strength, int folk, Set<UUID> raiders, Optional<UUID> chief, Set<UUID> helpers, List<BlockPos> looted, int fallen, boolean isSeen, Optional<Outcome> outcome) {
        this.event = event;
        this.id = id;
        this.until = until;
        this.strength = strength;
        this.folk = folk;
        this.raiders = new HashSet<>(raiders);
        this.chief = chief;
        this.helpers = new HashSet<>(helpers);
        this.looted = new HashSet<>(looted);
        this.fallen = fallen;
        this.isSeen = isSeen;
        this.outcome = outcome;
    }

    Raid(ResourceLocation event, ServerLevel level, Village village, RaidRules rules, Set<UUID> raiders, Optional<UUID> chief) {
        this(event, level.getGameTime(), dawn(level.getDayTime(), rules.end().dawn()), raiders.size(), village.residents(level).size(), raiders, chief, Set.of(), List.of(), 0, false, Optional.empty());
        chests = rules.aim() == RaidRules.Aim.CHESTS ? chests(level, village) : List.of();
        there = id;
    }

    private static long dawn(long now, int dawn) {
        long next = Math.floorDiv(now, (long) Level.TICKS_PER_DAY) * Level.TICKS_PER_DAY + dawn;
        return next - now < SHORTEST ? next + Level.TICKS_PER_DAY : next;
    }

    @Override
    public EventType type() {
        return EventTypes.RAID.get();
    }

    // ------------------------------------------------------------------ how it goes on

    @Override
    public boolean look(ServerLevel level, Village village) {
        Optional<RaidRules> known = rules(level);
        if (known.isEmpty() || level.getDifficulty() == Difficulty.PEACEFUL) {
            dismiss(level);
            return true;
        }
        RaidRules rules = known.get();
        chests = rules.aim() == RaidRules.Aim.CHESTS ? chests(level, village) : List.of();
        List<WanderingCultivator> band = band(level);
        if (!band.isEmpty() || there == 0) {
            there = level.getGameTime();
        }
        if (outcome.isEmpty()) {
            if (!isSeen && band.stream().anyMatch(one -> village.watch().foes().contains(one))) {
                isSeen = true;
                alarm(level, village);
            }
            if (isBroken(rules) || level.getGameTime() - there > LOST) {
                finish(level, village, rules, true);
            } else if (isPaid(level, village, rules)) {
                finish(level, village, rules, false);
            }
        } else {
            for (WanderingCultivator one : band) {
                if (Muster.distance(village, one.blockPosition()) > rules.end().gone()) {
                    vanish(one);
                }
            }
        }
        if (outcome.isPresent() && (raiders.isEmpty() || level.getGameTime() - outcome.get().at() > rules.end().leave())) {
            dismiss(level);
            return true;
        }
        return false;
    }

    private boolean isBroken(RaidRules rules) {
        return raiders.isEmpty() || chief.filter(raiders::contains).isEmpty() && raiders.size() < strength * rules.end().routs();
    }

    /** They have what they came for, or cannot stay. */
    private boolean isPaid(ServerLevel level, Village village, RaidRules rules) {
        return looted.size() >= rules.loots(level, village) || level.getDayTime() >= until || folk > 0 && fallen >= Math.max(1, folk * rules.end().toll()) && rules.aim() == RaidRules.Aim.PEOPLE
                || rules.aim() == RaidRules.Aim.CHESTS && chests.isEmpty() && village.members(level).isEmpty();
    }

    private void finish(ServerLevel level, Village village, RaidRules rules, boolean isWon) {
        outcome = Optional.of(new Outcome(isWon, level.getGameTime()));
        VillageLife life = VillageLife.of(level.registryAccess());
        Calendar calendar = life.calendar();
        long end = level.getDayTime() + (long) calendar.thanks() * Level.TICKS_PER_DAY;
        village.chronicle().tell(isWon ? RaidRules.SAVED : RaidRules.PLUNDERED, level.getDayTime() + (long) calendar.traces() * Level.TICKS_PER_DAY);
        List<ItemStack> gift = calendar.size(village).map(size -> rules.spoils().gift(size, isWon)).orElse(List.of());
        helpers.forEach(who -> village.chronicle().thank(who, new Thanks(end, gift)));
        near(level, village, life).forEach(player -> {
            player.displayClientMessage(word(isWon ? "won" : "lost"), false);
            if (helpers.contains(player.getUUID())) {
                player.displayClientMessage(Component.translatable("message.ctdmod.village.thanks"), false);
            }
        });
    }

    private void alarm(ServerLevel level, Village village) {
        near(level, village, VillageLife.of(level.registryAccess())).forEach(player -> player.displayClientMessage(word("begins"), false));
        List<BlockPos> gongs = new ArrayList<>();
        Posts.dojo(village).ifPresent(dojo -> BlockPos.betweenClosedStream(dojo.box()).filter(at -> level.isLoaded(at) && gong(level.getBlockState(at)).isPresent() && level.getBlockEntity(at) != null).map(BlockPos::immutable).forEach(gongs::add));
        gongs.stream().findFirst().ifPresentOrElse(at -> {
            BlockState state = level.getBlockState(at);
            gong(state).orElseThrow().struck(state, level, at, state.getValue(FurnitureBlock.FACING));
        }, () -> village.bounds().ifPresent(box -> level.playSound(null, box.getCenter(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, GONG, DEEP)));
    }

    private static Optional<Struck> gong(BlockState state) {
        return state.getBlock() instanceof FurnitureBlock block && block.role() instanceof Struck struck && struck.framed() ? Optional.of(struck) : Optional.empty();
    }

    private Component word(String what) {
        return Component.translatable(event.toLanguageKey("village_event") + "." + what);
    }

    @Override
    public Optional<Aftermath> leave(ServerLevel level, Village village) {
        Optional<Aftermath> left = outcome.isPresent() || level.getDifficulty() == Difficulty.PEACEFUL ? Optional.empty()
                : rules(level).map(rules -> rules.settle(level, village, raiders.size() / (float) Math.max(1, strength)));
        dismiss(level);
        return left;
    }

    /** Those who are not there go away as they come back: see {@link Raids}. */
    private void dismiss(ServerLevel level) {
        band(level).forEach(Raid::vanish);
        raiders.clear();
    }

    private static void vanish(WanderingCultivator one) {
        one.discard();
    }

    // ------------------------------------------------------------------ who and what is there

    static List<ServerPlayer> near(ServerLevel level, Village village, VillageLife life) {
        return village.bounds().map(box -> box.inflatedBy(life.awake())).map(box -> level.players().stream().filter(player -> !player.isSpectator() && box.isInside(player.blockPosition())).toList()).orElse(List.of());
    }

    Optional<RaidRules> rules(ServerLevel level) {
        return VillageEvent.of(level.registryAccess(), event).filter(RaidRules.class::isInstance).map(RaidRules.class::cast);
    }

    /** Those who are still in the fight, where the world is loaded. */
    public List<WanderingCultivator> band(ServerLevel level) {
        List<WanderingCultivator> all = new ArrayList<>();
        for (UUID who : raiders) {
            if (level.getEntity(who) instanceof WanderingCultivator one && one.isAlive()) {
                all.add(one);
            }
        }
        return all;
    }

    private List<RandomizableContainerBlockEntity> chests(ServerLevel level, Village village) {
        return Stores.untouched(level, village).stream().filter(chest -> !looted.contains(chest.getBlockPos())).toList();
    }

    /** What can still be taken, the nearest first. */
    List<RandomizableContainerBlockEntity> chests(BlockPos from) {
        return chests.stream().filter(this::isLeft).sorted(Comparator.comparingDouble(chest -> chest.getBlockPos().distSqr(from))).toList();
    }

    boolean isLeft(RandomizableContainerBlockEntity chest) {
        return Stores.isUntouched(chest) && !looted.contains(chest.getBlockPos());
    }

    public boolean isOf(Raider raider) {
        return raider.raid() == id;
    }

    /** Nothing while they still fight. */
    public Optional<Boolean> isWon() {
        return outcome.map(Outcome::isWon);
    }

    boolean isOver() {
        return outcome.isPresent();
    }

    public int looted() {
        return looted.size();
    }

    // ------------------------------------------------------------------ what they do

    /** One of them empties a chest, and carries it away. */
    void plunder(ServerLevel level, WanderingCultivator one, RandomizableContainerBlockEntity chest) {
        if (!Stores.isUntouched(chest) || !looted.add(chest.getBlockPos().immutable())) {
            return;
        }
        List<ItemStack> all = Stores.isForEach(chest) ? rules(level).map(rules -> roll(level, one, rules.spoils().plunder())).orElse(List.of()) : Stores.empty(chest);
        one.setData(CTDAttachments.RAIDER, one.getData(CTDAttachments.RAIDER).carrying(all));
    }

    void struck(Player by) {
        if (outcome.isEmpty()) {
            helpers.add(by.getUUID());
        }
    }

    /** Someone who lived there died. */
    void mourn() {
        fallen++;
    }

    /** They leave what they took, and something of their own. */
    void fall(ServerLevel level, WanderingCultivator one, Raider raider) {
        if (!raiders.remove(one.getUUID())) {
            return;
        }
        List<ItemStack> left = new ArrayList<>(raider.stolen());
        rules(level).ifPresent(rules -> left.addAll(roll(level, one, raider.isChief() ? rules.spoils().chief() : rules.spoils().man())));
        one.setData(CTDAttachments.RAIDER, new Raider(raider.village(), raider.raid(), raider.look(), raider.isChief(), List.of()));
        left.forEach(one::spawnAtLocation);
    }

    void lose(LivingEntity one) {
        raiders.remove(one.getUUID());
    }

    private static List<ItemStack> roll(ServerLevel level, WanderingCultivator one, ResourceKey<LootTable> table) {
        Vec3 at = one.position();
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).create(LootContextParamSets.CHEST));
    }
}
