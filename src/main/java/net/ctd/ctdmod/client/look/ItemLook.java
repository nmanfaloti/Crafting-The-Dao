package net.ctd.ctdmod.client.look;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.client.vfx.Aura;
import net.minecraft.resources.ResourceLocation;

/**
 * How an item looks in 3D: its mesh and the effects around it. One file per item in
 * {@code assets/<namespace>/item_looks/}.
 *
 * @param mesh   see {@link net.ctd.ctdmod.client.mesh.Meshes}; without one, the item is made of effects only
 * @param glow   strength of the shining parts of the mesh at the lowest grade; it grows with the grade
 * @param layers effects, drawn in order
 */
public record ItemLook(Optional<ResourceLocation> mesh, float glow, List<Layer> layers) {
    /**
     * @param size     half the side of the effect, in blocks
     * @param y        height of its centre above the centre of the item
     * @param front    how far it is moved towards the viewer; what is behind the item must be negative or 0
     * @param color    its colour; without one, the colour of the grade
     * @param minGrade lowest grade that shows it
     */
    public record Layer(Aura.Effect effect, float size, float y, float front, int color, float strength, int minGrade) {
        /** "The colour of the grade". */
        public static final int GRADE_COLOR = -1;
        private static final Codec<Integer> COLOR = Codec.STRING.xmap(
                text -> Integer.parseInt(text.substring(1), 16), color -> String.format("#%06X", color));

        public static final Codec<Layer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Aura.Effect.CODEC.fieldOf("effect").forGetter(Layer::effect),
                Codec.FLOAT.fieldOf("size").forGetter(Layer::size),
                Codec.FLOAT.optionalFieldOf("y", 0f).forGetter(Layer::y),
                Codec.FLOAT.optionalFieldOf("front", 0f).forGetter(Layer::front),
                COLOR.optionalFieldOf("color", GRADE_COLOR).forGetter(Layer::color),
                Codec.floatRange(0f, 1f).optionalFieldOf("strength", 1f).forGetter(Layer::strength),
                Codec.INT.optionalFieldOf("min_grade", 1).forGetter(Layer::minGrade)
        ).apply(instance, Layer::new));
    }

    public static final Codec<ItemLook> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("mesh").forGetter(ItemLook::mesh),
            Codec.FLOAT.optionalFieldOf("glow", 0f).forGetter(ItemLook::glow),
            Layer.CODEC.listOf().optionalFieldOf("layers", List.of()).forGetter(ItemLook::layers)
    ).apply(instance, ItemLook::new));
}
