package net.ctd.ctdmod.cultivation.flight;

import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * An item that carries whoever stands on it, in {@code data/<namespace>/ctdmod/flying_artifact/}.
 *
 * @param realm     from which one may ride it
 * @param speeds    of each grade, in blocks per second at that realm
 * @param eachRealm what each realm above adds, as a share of it
 * @param climb     how fast it goes up and down, as a share of its speed
 * @param qi        spent each second
 * @param handling  how it is steered
 */
public record FlyingArtifact(Item item, int realm, Map<ItemGrade, Float> speeds, float eachRealm, float climb, float qi, Handling handling) {
    public static final Codec<FlyingArtifact> CODEC = RecordCodecBuilder.create(in -> in.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(FlyingArtifact::item),
            ExtraCodecs.POSITIVE_INT.fieldOf("realm").forGetter(FlyingArtifact::realm),
            Codec.simpleMap(ItemGrade.CODEC, ExtraCodecs.POSITIVE_FLOAT, StringRepresentable.keys(ItemGrade.values())).fieldOf("speeds").forGetter(FlyingArtifact::speeds),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("each_realm").forGetter(FlyingArtifact::eachRealm),
            Codec.floatRange(0, 1).fieldOf("climb").forGetter(FlyingArtifact::climb),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("qi").forGetter(FlyingArtifact::qi),
            Handling.CODEC.fieldOf("handling").forGetter(FlyingArtifact::handling)
    ).apply(in, FlyingArtifact::new));

    /** What an item does, if it flies. Also known on the client. */
    public static Optional<FlyingArtifact> of(RegistryAccess registries, ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : registries.registryOrThrow(CTDRegistries.FLYING_ARTIFACT).stream().filter(artifact -> stack.is(artifact.item)).findFirst();
    }

    /** In blocks per second. */
    public float speed(ItemStack stack, Player rider) {
        int above = CultivationTier.getTierIndexFromSublevel(rider.getData(CTDAttachments.CULTIVATION).level()) - realm;
        return speeds.getOrDefault(ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(stack)), 0f) * (1 + eachRealm * Math.max(0, above));
    }
}
