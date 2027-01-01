package net.ctd.ctdmod.forge;

import net.ctd.ctdmod.alchemy.flame.FlameMastery;
import net.ctd.ctdmod.alchemy.flame.PlayerFlame;
import net.minecraft.world.entity.player.Player;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.forge.weapon.Inscription;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * The flame that melts the metal in the hearth: the one under it, as for the cauldrons, or else the one the smith carries.
 *
 * @param id   of a flame that players carry, which the weapon will remember; empty for an ordinary fire
 * @param calm how fast the temperature moves (1 = as usual)
 */
public record ForgeFlame(Optional<ResourceLocation> id, float calm, Gifts gifts) {
    /**
     * What it brings to the smith, in {@code data/ctdmod/data_maps/ctdmod/alchemy_flame/forging.json}.
     *
     * @param zones      how much wider everything to aim at is (0.1 = 10 %)
     * @param melting    how fast the metals melt (1 = as usual)
     * @param slag       how fast slag gathers
     * @param steam      how fast steam gathers in the quench
     * @param damage     added to what the hammering gave; the next three are added to the other numbers of the weapon
     * @param engravings more inscriptions than its rank gives
     * @param engraves   the inscription it always leaves
     * @param spared     chance that an explosion leaves the materials whole
     */
    public record Gifts(float zones, float melting, float slag, float steam, float damage, float guard, float speed, float recharge, int engravings,
            Optional<Inscription> engraves, float spared) {
        public static final Gifts NONE = new Gifts(0, 1, 1, 1, 0, 0, 0, 0, 0, Optional.empty(), 0);
        private static final Codec<Gifts> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("zones", 0f).forGetter(Gifts::zones),
                Codec.floatRange(0.1f, 10).optionalFieldOf("melting", 1f).forGetter(Gifts::melting),
                Codec.floatRange(0, 10).optionalFieldOf("slag", 1f).forGetter(Gifts::slag),
                Codec.floatRange(0, 10).optionalFieldOf("steam", 1f).forGetter(Gifts::steam),
                Codec.FLOAT.optionalFieldOf("damage", 0f).forGetter(Gifts::damage),
                Codec.FLOAT.optionalFieldOf("guard", 0f).forGetter(Gifts::guard),
                Codec.FLOAT.optionalFieldOf("speed", 0f).forGetter(Gifts::speed),
                Codec.FLOAT.optionalFieldOf("recharge", 0f).forGetter(Gifts::recharge),
                Codec.intRange(0, 3).optionalFieldOf("engravings", 0).forGetter(Gifts::engravings),
                Inscription.CODEC.optionalFieldOf("engraves").forGetter(Gifts::engraves),
                Codec.floatRange(0, 1).optionalFieldOf("spared", 0f).forGetter(Gifts::spared)).apply(i, Gifts::new));

        /** When the flame gives this share of its power, 0 to 1. It only engraves from half of it on. */
        Gifts at(float power) {
            boolean strong = power >= 0.5f;
            return new Gifts(zones * power, Mth.lerp(power, 1, melting), Mth.lerp(power, 1, slag), Mth.lerp(power, 1, steam), damage * power, guard * power,
                    speed * power, recharge * power, strong ? engravings : 0, strong ? engraves : Optional.empty(), spared * power);
        }

        /** One line for each gift, but for the zones, shown with all that changes them. */
        List<Component> describe() {
            List<Component> lines = new ArrayList<>();
            line(lines, "melting", melting - 1);
            line(lines, "slag", slag - 1);
            line(lines, "steam", steam - 1);
            line(lines, "damage", damage);
            if (guard != 0) {
                lines.add(Component.translatable(KEY + "guard", String.format("%+.1f", guard)));
            }
            line(lines, "speed", speed);
            line(lines, "recharge", recharge);
            if (engravings > 0) {
                lines.add(Component.translatable(KEY + "engravings", engravings));
            }
            engraves.ifPresent(one -> lines.add(Component.translatable(KEY + "engraves", one.displayName())));
            line(lines, "spared", spared);
            return lines;
        }

        private static void line(List<Component> lines, String name, float change) {
            int percent = Math.round(change * 100);
            if (percent != 0) {
                lines.add(Component.translatable(KEY + name, String.format("%+d", percent)));
            }
        }
    }

    private static final String KEY = "forge_flame.ctdmod.";
    /** For a flame of another datapack, which says nothing about forging: zones for each rank of pill it can refine. */
    private static final float ZONES_PER_RANK = 0.04f;

    public static final ForgeFlame NONE = new ForgeFlame(Optional.empty(), 1, Gifts.NONE);
    public static final DataMapType<AlchemyFlame, Gifts> GIFTS = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forging"),
            CTDRegistries.ALCHEMY_FLAME, Gifts.CODEC).synced(Gifts.CODEC, false).build();

    /** A flame, and the share of its power it gives, 0 to 1. */
    public record Burning(Holder.Reference<AlchemyFlame> flame, float power) {
        ForgeFlame gives() {
            return of(flame, power);
        }
    }

    // shortcut: the flame of the smith costs no Qi here, only the quench does; use PlayerFlame.burn if forging must cost more
    public static Optional<Burning> burning(Level level, BlockPos hearth, Player smith) {
        float power = level.getBlockEntity(hearth.below()) instanceof FlameHearthEntity brazier ? brazier.power() : 1;
        return AlchemyFlame.under(level, hearth).map(flame -> new Burning(flame, power))
                .or(() -> PlayerFlame.of(smith).filter(flame -> PlayerFlame.refusal(smith, flame.value()).isEmpty())
                        .map(flame -> new Burning(flame, FlameMastery.of(smith, flame.value()))));
    }

    /** @param power share of it that its owner draws, 0 to 1 */
    static ForgeFlame of(Holder.Reference<AlchemyFlame> flame, float power) {
        Gifts gifts = flame.getData(GIFTS);
        if (gifts == null) {
            gifts = new Gifts(ZONES_PER_RANK * flame.value().maxRank(), 1, 1, 1, 0, 0, 0, 0, 0, Optional.empty(), 0);
        }
        return new ForgeFlame(flame.value().carried().map(carried -> flame.key().location()), flame.value().influence().at(power).temperature(), gifts.at(power));
    }
}
