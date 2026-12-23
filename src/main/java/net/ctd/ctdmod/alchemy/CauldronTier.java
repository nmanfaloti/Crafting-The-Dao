package net.ctd.ctdmod.alchemy;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A kind of alchemy cauldron (clay, bronze, jade, dragon...), read from datapack JSON
 * ({@code data/<namespace>/ctdmod/cauldron_tier/<name>.json}). A cauldron block is linked to its
 * tier by {@code core}; adding a cauldron means adding a tier, a block and models, not code.
 *
 * @param core           the cauldron block (the controller of the structure)
 * @param maxRank        highest pill rank it can refine (1-4)
 * @param greenZoneBonus how much wider the green zone of the refining mini-game is (0.1 = +10 %)
 * @param durability     explosions it can take with {@code ctdmod:wear}; 0 when it does not wear
 * @param onExplosion    what it suffers when a refining explodes
 * @param structure      the multiblock it must be built into, if any
 * @param formedModel    the models drawn over the formed structure, if any (client)
 * @param collision      boxes of the formed cauldron's body, in blocks relative to the core's
 *                       corner; each block of the structure collides with the part inside it
 */
public record CauldronTier(Block core, int maxRank, float greenZoneBonus, int durability,
        ExplosionReaction onExplosion, Optional<ResourceKey<MultiblockPattern>> structure,
        Optional<FormedModel> formedModel, List<AABB> collision) {

    /**
     * The look of the formed structure. Meshes stand on the ground, one block under the core, with their
     * origin in the middle of the core's column.
     *
     * @param body mesh of the body (in {@code models/mesh/})
     */
    public record FormedModel(ResourceLocation body, Optional<Lid> lid) {
        public static final Codec<FormedModel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("body").forGetter(FormedModel::body),
                Lid.CODEC.optionalFieldOf("lid").forGetter(FormedModel::lid)
        ).apply(instance, FormedModel::new));
    }

    /**
     * The lid: on the pot while refining, set aside otherwise. Its mesh has its origin in the middle of its underside.
     *
     * @param closed where it is on the pot, from the origin of the body
     * @param open   where it is when set aside
     * @param tilt   how much it leans when set aside, in degrees towards the pot
     */
    public record Lid(ResourceLocation mesh, Vec3 closed, Vec3 open, float tilt) {
        public static final Codec<Lid> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("mesh").forGetter(Lid::mesh),
                Vec3.CODEC.fieldOf("closed").forGetter(Lid::closed),
                Vec3.CODEC.fieldOf("open").forGetter(Lid::open),
                Codec.FLOAT.optionalFieldOf("tilt", 0f).forGetter(Lid::tilt)
        ).apply(instance, Lid::new));
    }

    /** A box as {@code [minX, minY, minZ, maxX, maxY, maxZ]}, in blocks. */
    private static final Codec<AABB> BOX_CODEC = Codec.DOUBLE.listOf(6, 6).xmap(
            v -> new AABB(v.get(0), v.get(1), v.get(2), v.get(3), v.get(4), v.get(5)),
            box -> List.of(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ));

    public static final Codec<CauldronTier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("core").forGetter(CauldronTier::core),
            Codec.intRange(1, 4).fieldOf("max_rank").forGetter(CauldronTier::maxRank),
            Codec.floatRange(0f, 1f).optionalFieldOf("green_zone_bonus", 0f).forGetter(CauldronTier::greenZoneBonus),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("durability", 0).forGetter(CauldronTier::durability),
            ExplosionReaction.CODEC.fieldOf("on_explosion").forGetter(CauldronTier::onExplosion),
            ResourceKey.codec(CTDRegistries.MULTIBLOCK_PATTERN).optionalFieldOf("structure").forGetter(CauldronTier::structure),
            FormedModel.CODEC.optionalFieldOf("formed_model").forGetter(CauldronTier::formedModel),
            BOX_CODEC.listOf().optionalFieldOf("collision", List.of()).forGetter(CauldronTier::collision)
    ).apply(instance, CauldronTier::new));

    /** Used for a cauldron block that no tier names: a plain rank-1 cauldron that shatters. */
    public static CauldronTier fallback(Block core) {
        return new CauldronTier(core, 1, 0f, 0, ExplosionReactions.SHATTER.get(), Optional.empty(), Optional.empty(),
                List.of());
    }

    /** The tier of a cauldron block. */
    public static CauldronTier of(Level level, Block core) {
        return level.registryAccess().registry(CTDRegistries.CAULDRON_TIER)
                .flatMap(registry -> registry.holders()
                        .map(Holder::value)
                        .filter(tier -> tier.core() == core)
                        .findFirst())
                .orElseGet(() -> fallback(core));
    }

    public boolean wears() {
        return durability > 0;
    }
}
