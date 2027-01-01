package net.ctd.ctdmod.village.murim.event.raid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.ctd.ctdmod.combat.foe.world.ArrivalRules;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Newcomers;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Where those who attack a village gather, and who they are. */
final class Muster {
    /** How much higher or lower than the village they may gather, in blocks. */
    private static final int HILL = 24;
    /** They stand this close to each other. */
    private static final int APART = 2;
    private static final int ACROSS = 4;
    /** Between two looks at the land they cross. */
    private static final int STRIDE = 3;
    /** Their cut of clothes is that of no region. */
    private static final String CUT = "plain";

    private Muster() {
    }

    static Optional<Raid> come(ServerLevel level, Village village, ResourceLocation name, RaidRules rules) {
        VillageLife life = VillageLife.of(level.registryAccess());
        Optional<String> size = life.calendar().size(village).filter(rules::suits);
        Optional<Holder.Reference<CultivatorPath>> path = level.registryAccess().registryOrThrow(CTDRegistries.CULTIVATOR_PATH).getHolder(ResourceKey.create(CTDRegistries.CULTIVATOR_PATH, rules.path()));
        Optional<BlockPos> place = size.isEmpty() || path.isEmpty() ? Optional.empty() : place(level, village, rules, life);
        if (place.isEmpty()) {
            return Optional.empty();
        }
        RandomSource random = level.getRandom();
        List<ServerPlayer> players = Raid.near(level, village, life);
        MasteryLevel best = players.stream().map(player -> StyleKnowledge.of(player).best()).max(Comparator.naturalOrder()).orElse(MasteryLevel.INITIATE);
        ArrivalRules arrivals = ArrivalRules.of(level.registryAccess());
        int men = rules.band().count(size.get(), players.size());
        Set<UUID> all = new HashSet<>();
        UUID chief = null;
        for (int i = 0; i <= men; i++) {
            boolean isChief = i == 0;
            DuelSkill skill = isChief ? rules.chief().skill(best) : arrivals.skill(best, random.nextFloat());
            WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(level);
            if (one == null) {
                continue;
            }
            one.beBorn(path.get(), skill, random);
            one.take(rules.path(), true);
            Optional<String> look = isChief ? rules.chief().look() : rules.band().looks().isEmpty() ? Optional.empty() : Optional.of(rules.band().looks().get(random.nextInt(rules.band().looks().size())));
            one.setData(CTDAttachments.RAIDER, new Raider(village.id(), level.getGameTime(), look.map(worn -> dress(life, worn, random)), isChief, List.of()));
            one.setCustomName(Component.translatable(name.toLanguageKey("village_event") + (isChief ? ".chief" : ".man"))
                    .withStyle(style -> isChief ? style.withColor(ChatFormatting.GOLD) : style.withColor(path.get().value().color())));
            BlockPos at = beside(level, place.get(), i);
            one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
            one.setPersistenceRequired();
            all.add(one.getUUID());
            chief = isChief ? one.getUUID() : chief;
            // it is only told whose raid it is once that is known
            level.addFreshEntity(one);
        }
        return Optional.of(new Raid(name, level, village, rules, all, Optional.ofNullable(chief)));
    }

    private static Raider.Look dress(VillageLife life, String worn, RandomSource random) {
        VillageLife.Face face = life.looks().draw(random);
        String hair = face.hairs().get(random.nextInt(face.hairs().size()));
        return new Raider.Look(outfit(worn + "_" + CUT + "_" + (face.woman() ? "woman" : "man")), outfit("head_" + face.face() + "_" + hair));
    }

    private static ResourceLocation outfit(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "village/" + name);
    }

    /** Next to the others, on the same ground as them if there is room. */
    private static BlockPos beside(ServerLevel level, BlockPos place, int number) {
        BlockPos at = place.offset((number % ACROSS) * APART, 0, (number / ACROSS) * APART);
        return Rooms.stand(level, at).orElse(place);
    }

    /** Beyond a gate if there is one, else beyond any house; where the world lives, and where no player looks. */
    private static Optional<BlockPos> place(ServerLevel level, Village village, RaidRules rules, VillageLife life) {
        Optional<BlockPos> middle = village.bounds().map(box -> box.getCenter());
        if (middle.isEmpty()) {
            return Optional.empty();
        }
        List<House> gates = new ArrayList<>(village.houses(Posts.GATES).toList());
        List<House> others = new ArrayList<>(village.houses());
        others.removeAll(gates);
        Collections.shuffle(gates);
        Collections.shuffle(others);
        gates.addAll(others);
        return gates.stream().flatMap(house -> beyond(level, village, middle.get(), house, rules.far()).stream()).filter(at -> Newcomers.isUnseen(level, at, life.newcomers().unseen())).findFirst()
                // no land around: they come by the streets as anyone does
                .or(() -> Newcomers.unseen(level, village, life.newcomers().unseen()));
    }

    private static Optional<BlockPos> beyond(ServerLevel level, Village village, BlockPos middle, House house, int far) {
        BlockPos from = house.box().getCenter();
        Vec3 way = new Vec3(from.getX() - middle.getX(), 0, from.getZ() - middle.getZ());
        way = way.lengthSqr() < 1 ? Vec3.atLowerCornerOf(house.front().getNormal()) : way.normalize();
        BlockPos at = from;
        // out of the village, from any house of it
        for (int i = 0; i < 2 * far && distance(village, at) < far; i++) {
            at = BlockPos.containing(from.getX() + way.x * i * 4, from.getY(), from.getZ() + way.z * i * 4);
        }
        if (!level.isPositionEntityTicking(at) || !isDry(level, at, from)) {
            return Optional.empty();
        }
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        return Rooms.stand(level, ground).filter(place -> Math.abs(place.getY() - house.ground()) <= HILL && level.getFluidState(place).isEmpty() && level.getFluidState(place.below()).isEmpty());
    }

    /** Nobody comes out of a river: its banks may be too high. */
    private static boolean isDry(ServerLevel level, BlockPos at, BlockPos house) {
        Vec3 way = Vec3.atLowerCornerOf(house.subtract(at));
        int steps = (int) (way.horizontalDistance() / STRIDE) + 1;
        return IntStream.range(0, steps).mapToObj(i -> BlockPos.containing(at.getX() + way.x * i / steps, 0, at.getZ() + way.z * i / steps))
                .allMatch(pos -> level.getFluidState(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).below()).isEmpty());
    }

    static double distance(Village village, BlockPos at) {
        return village.houses().stream().mapToDouble(house -> house.distance(at)).min().orElse(0);
    }
}
