package net.ctd.ctdmod.village.murim.event.raid;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.village.murim.event.Aftermath;
import net.ctd.ctdmod.village.murim.event.EventType;
import net.ctd.ctdmod.village.murim.event.EventTypes;
import net.ctd.ctdmod.village.murim.event.Happening;
import net.ctd.ctdmod.village.murim.event.VillageEvent;
import net.ctd.ctdmod.village.murim.folk.Slot;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * People come to attack a village.
 *
 * @param path  the one they follow
 * @param aim   what they come for
 * @param far   how far from the houses they gather, in blocks
 */
public record RaidRules(Timing timing, ResourceLocation path, Aim aim, int far, Band band, Chief chief, End end, Spoils spoils) implements VillageEvent {
    public enum Aim implements StringRepresentable {
        /** What is in the houses, that nobody has opened. */
        CHESTS,
        /** Those who live there. */
        PEOPLE;

        static final Codec<Aim> CODEC = StringRepresentable.fromEnum(Aim::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * @param men   how many come besides their chief, by size of the village
     * @param more  with each player after the first one
     * @param most  with their chief
     * @param looks what they wear, or nothing to dress as their path tells
     */
    public record Band(Map<String, Integer> men, int more, int most, List<String> looks) {
        private static final Codec<Band> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT).fieldOf("men").forGetter(Band::men),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("more").forGetter(Band::more),
                ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(Band::most),
                Codec.STRING.listOf().optionalFieldOf("looks", List.of()).forGetter(Band::looks)).apply(in, Band::new));

        /** @return how many men, without their chief */
        public int count(String size, int players) {
            return Math.min(most - 1, men.getOrDefault(size, 0) + more * Math.max(0, players - 1));
        }
    }

    /** @param better against players who have gone far: only then */
    public record Chief(DuelSkill skill, Optional<Better> better, Optional<String> look) {
        public record Better(MasteryLevel from, DuelSkill skill) {
            private static final Codec<Better> CODEC = RecordCodecBuilder.create(in -> in.group(
                    MasteryLevel.CODEC.fieldOf("from").forGetter(Better::from),
                    DuelSkill.CODEC.fieldOf("skill").forGetter(Better::skill)).apply(in, Better::new));
        }

        private static final Codec<Chief> CODEC = RecordCodecBuilder.create(in -> in.group(
                DuelSkill.CODEC.fieldOf("skill").forGetter(Chief::skill),
                Better.CODEC.optionalFieldOf("better").forGetter(Chief::better),
                Codec.STRING.optionalFieldOf("look").forGetter(Chief::look)).apply(in, Chief::new));

        DuelSkill skill(MasteryLevel best) {
            return better.filter(more -> best.reaches(more.from())).map(Better::skill).orElse(skill);
        }
    }

    /**
     * @param loots they have won once they emptied so many chests, by size of the village, and {@code takes} so many ticks for each
     * @param toll  or once this share of the villagers died
     * @param routs they run away when their chief is dead and less than this share of them is left
     * @param dawn  they leave at this time of the day
     * @param holds chance that a village with all its disciples wins when nobody sees it
     * @param leave they are gone after so many ticks, and past {@code gone} blocks from the houses
     */
    public record End(Map<String, Integer> loots, int takes, float toll, float routs, int dawn, float holds, int leave, int gone) {
        private static final Codec<Float> SHARE = Codec.floatRange(0, 1);
        private static final Codec<End> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT).fieldOf("loots").forGetter(End::loots),
                ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(End::takes),
                SHARE.fieldOf("toll").forGetter(End::toll),
                SHARE.fieldOf("routs").forGetter(End::routs),
                Codec.intRange(0, 23999).fieldOf("dawn").forGetter(End::dawn),
                SHARE.fieldOf("holds").forGetter(End::holds),
                ExtraCodecs.POSITIVE_INT.fieldOf("leave").forGetter(End::leave),
                ExtraCodecs.POSITIVE_INT.fieldOf("gone").forGetter(End::gone)).apply(in, End::new));
    }

    /**
     * @param man     what each of them leaves, and {@code chief} what he does
     * @param plunder what they take where each player finds their own things
     * @param gifts   of the master of the dojo to those who helped, by size of the village; half of it once it is lost
     */
    public record Spoils(ResourceKey<LootTable> man, ResourceKey<LootTable> chief, ResourceKey<LootTable> plunder, Map<String, List<ItemStack>> gifts) {
        private static final Codec<ResourceKey<LootTable>> TABLE = ResourceKey.codec(Registries.LOOT_TABLE);
        private static final Codec<Spoils> CODEC = RecordCodecBuilder.create(in -> in.group(
                TABLE.fieldOf("man").forGetter(Spoils::man),
                TABLE.fieldOf("chief").forGetter(Spoils::chief),
                TABLE.fieldOf("plunder").forGetter(Spoils::plunder),
                Codec.unboundedMap(Codec.STRING, ItemStack.CODEC.listOf()).fieldOf("gifts").forGetter(Spoils::gifts)).apply(in, Spoils::new));

        List<ItemStack> gift(String size, boolean isWon) {
            return gifts.getOrDefault(size, List.of()).stream().map(stack -> isWon ? stack.copy() : stack.copyWithCount((stack.getCount() + 1) / 2)).toList();
        }
    }

    public static final MapCodec<RaidRules> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Timing.CODEC.forGetter(RaidRules::timing),
            ResourceLocation.CODEC.fieldOf("path").forGetter(RaidRules::path),
            Aim.CODEC.fieldOf("aim").forGetter(RaidRules::aim),
            ExtraCodecs.POSITIVE_INT.fieldOf("far").forGetter(RaidRules::far),
            Band.CODEC.fieldOf("band").forGetter(RaidRules::band),
            Chief.CODEC.fieldOf("chief").forGetter(RaidRules::chief),
            End.CODEC.fieldOf("end").forGetter(RaidRules::end),
            Spoils.CODEC.fieldOf("spoils").forGetter(RaidRules::spoils)).apply(in, RaidRules::new));
    /** What the talks call what it leaves. */
    public static final String SAVED = "saved";
    public static final String PLUNDERED = "plundered";

    @Override
    public EventType type() {
        return EventTypes.RAID.get();
    }

    @Override
    public boolean suits(String size) {
        return band.men().containsKey(size);
    }

    @Override
    public Optional<Happening> begin(ServerLevel level, Village village, ResourceLocation name) {
        return level.getDifficulty() == Difficulty.PEACEFUL ? Optional.empty() : Muster.come(level, village, name, this).map(raid -> raid);
    }

    @Override
    public Optional<Aftermath> missed(ServerLevel level, Village village) {
        return level.getDifficulty() == Difficulty.PEACEFUL ? Optional.empty() : Optional.of(settle(level, village, 1));
    }

    /** Who won when nobody saw it. @param left the share of the attackers who still fought */
    Aftermath settle(ServerLevel level, Village village, float left) {
        RandomSource random = level.getRandom();
        boolean isHeld = random.nextFloat() < holds(village, left);
        int residents = (int) village.slots().stream().filter(slot -> slot.rank().isEmpty() && slot.lost().isEmpty()).count();
        int toll = (int) (residents * end.toll());
        int dead = isHeld ? random.nextInt(2) : toll == 0 ? 0 : 1 + random.nextInt(toll);
        return new Aftermath(isHeld ? SAVED : PLUNDERED, Math.min(dead, toll), isHeld || aim != Aim.CHESTS ? 0 : loots(level, village));
    }

    /** How many chests they want. */
    int loots(ServerLevel level, Village village) {
        return VillageLife.of(level.registryAccess()).calendar().size(village).map(end.loots()::get).orElse(1);
    }

    /** Chance that its disciples hold it, from those who are left. */
    public float holds(Village village, float left) {
        List<Slot> all = village.slots().stream().filter(slot -> slot.rank().isPresent()).toList();
        if (all.isEmpty()) {
            return 0;
        }
        float there = all.stream().filter(slot -> slot.lost().isEmpty()).count() / (float) all.size();
        return 1 - (1 - end.holds() * there * there) * left;
    }
}
