package net.ctd.ctdmod.client.look;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.client.vfx.Aura;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * How an item looks in 3D: its mesh and the effects around it. One file per item in
 * {@code assets/<namespace>/item_looks/}.
 *
 * @param mesh   see {@link net.ctd.ctdmod.client.mesh.Meshes}; without one, the item is made of effects only
 * @param glow   strength of the shining parts of the mesh at the lowest grade; it grows with the grade
 * @param layers effects, drawn in order
 * @param opening its lid, for an item that opens
 * @param voidLight colour of the light in the void that fills the mesh, for a crystal: see {@link net.ctd.ctdmod.client.vfx.VoidCrystal}
 */
public record ItemLook(Optional<ResourceLocation> mesh, float glow, List<Layer> layers, Optional<Opening> opening,
        Optional<Integer> voidLight) {
    private static final Codec<Integer> COLOR = Codec.STRING.xmap(
            text -> Integer.parseInt(text.substring(1), 16), color -> String.format("#%06X", color));

    /**
     * For an {@link net.ctd.ctdmod.items.OpenableItem}.
     *
     * @param lid        its mesh, with the hinge at the origin and the lid towards the viewer
     * @param hinge      where the hinge is, in blocks from the centre of the item
     * @param angle      how far it opens, in degrees
     * @param insideY    height of the centre of what is inside
     * @param insideSize its scale
     */
    public record Opening(ResourceLocation lid, Vec3 hinge, float angle, float insideY, float insideSize) {
        public static final Codec<Opening> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("lid").forGetter(Opening::lid),
                Vec3.CODEC.fieldOf("hinge").forGetter(Opening::hinge),
                Codec.FLOAT.fieldOf("angle").forGetter(Opening::angle),
                Codec.FLOAT.fieldOf("inside_y").forGetter(Opening::insideY),
                Codec.FLOAT.fieldOf("inside_size").forGetter(Opening::insideSize)
        ).apply(instance, Opening::new));
    }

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
            Layer.CODEC.listOf().optionalFieldOf("layers", List.of()).forGetter(ItemLook::layers),
            Opening.CODEC.optionalFieldOf("opening").forGetter(ItemLook::opening),
            COLOR.optionalFieldOf("void").forGetter(ItemLook::voidLight)
    ).apply(instance, ItemLook::new));
}
