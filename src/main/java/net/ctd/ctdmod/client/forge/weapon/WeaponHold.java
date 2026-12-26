package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.sect.weapon.SectWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** How an item is moved by its own model when a right hand holds it. */
public final class WeaponHold {
    private static final float SIZE = 1.2f;

    /** The part of a weapon that cuts, from the middle of its handle, in blocks. The swords of the forge are longer; a spear only has its head. {@code fromAside} and {@code aside}: how far beside the handle, for a blade that sticks out of it. */
    public record Edge(float from, float to, float fromAside, float aside) {
        public Edge(float from, float to) {
            this(from, to, 0, 0);
        }

        /** Whether it cuts the same on both sides. */
        public boolean isDouble() {
            return aside == 0;
        }
    }

    private static final Edge PLAIN = new Edge(0.3f, 0.95f);
    private static final Edge FORGED = new Edge(0.3f, 1.45f);
    /** By kind, for those that differ from {@link #FORGED}. */
    private static final Map<WeaponKind, Edge> EDGES = Map.of(
            WeaponKind.SPEAR, new Edge(0.55f, 1.45f),
            WeaponKind.KATANA, new Edge(0.3f, 1.6f),
            WeaponKind.BOW, new Edge(0.25f, 1.0f),
            WeaponKind.SCYTHE, new Edge(0.72f, 1.06f, 0.95f, 1.51f),
            WeaponKind.DAGGERS, new Edge(0.2f, 0.8f));
    /** By the code of the weapon, for a blade that is not as those of its kind. */
    private static final Map<Integer, Edge> OWN_EDGES = Map.of(SectWeapons.REAPER.code(), new Edge(0.91f, 0.17f, 1.01f, 1.45f));

    private static final Vector3f NEAR = new Vector3f();
    /** By kind, for the weapons too great to be seen from near. */
    private static final Map<WeaponKind, Vector3f> FURTHER = Map.of(WeaponKind.SCYTHE, new Vector3f(0.05f, -0.30f, -0.65f));

    /** By kind, how a weapon is seen by the one who holds it, when it is not as the others. */
    private static final Map<WeaponKind, Seen> OWN_EYES = Map.of(WeaponKind.KATANA, new Seen(1.2f, 0.76f, 1.25f));
    private static final Seen USUAL = new Seen(1, 1, 1);

    /** @param size how much greater than usual it is between the blows  @param arms how thick the arms are, 1 for those of the model  @param blade how many times longer its blade is out of a fight and on guard: pointing away or held far, it looks short */
    public record Seen(float size, float arms, float blade) {
    }

    private WeaponHold() {
    }

    /** Whether it is worn on both hands, and not held. */
    public static boolean isWorn(ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem weapon && weapon.kind() == WeaponKind.GAUNTLETS;
    }

    /** Whether it is two weapons, one in each hand. */
    public static boolean isPaired(ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem weapon && weapon.kind() == WeaponKind.DAGGERS;
    }

    /** Whether it is held in the left hand, the right one drawing its string. */
    public static boolean isBow(ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem weapon && weapon.kind() == WeaponKind.BOW;
    }

    public static Edge edge(ItemStack stack) {
        return !(stack.getItem() instanceof SpiritWeaponItem weapon) ? PLAIN : OWN_EDGES.getOrDefault(weapon.code(), EDGES.getOrDefault(weapon.kind(), FORGED));
    }

    /** How much further than usual the hands are shown to the one who strikes with it, in blocks: x to the right, y up, z back. */
    public static Vector3f further(ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem weapon ? FURTHER.getOrDefault(weapon.kind(), NEAR) : NEAR;
    }

    public static Seen ownEyes(ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem weapon ? OWN_EYES.getOrDefault(weapon.kind(), USUAL) : USUAL;
    }

    /** From where the hand is before the eyes of the player to the item, for a forged weapon as for those of the game. */
    public static Matrix4f beforeEyes(LivingEntity holder, ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem weapon ? Strike.inHand(weapon.kind(), 1).scale(Strike.sizeInHand(weapon.kind()))
                : display(holder, stack, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
    }

    /** The same in the hand of someone who is watched. Only for what is held by a handle. */
    public static Matrix4f inFist(LivingEntity holder, ItemStack stack) {
        return stack.getItem() instanceof SpiritWeaponItem
                ? new Matrix4f().translate(0, -0.125f, 0.08f).rotate(Axis.XP.rotationDegrees(-WeaponClient.wrist())).rotateY((float) Math.PI / 2).scale(SIZE)
                : display(holder, stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
    }

    /** The weapon itself, its blade along y and in its usual size, once the game has been told to draw it there. */
    public static Matrix4f drawn(Matrix4f place, LivingEntity holder, ItemStack stack) {
        return new Matrix4f(place).mul(inFist(holder, stack)).scale(1 / SIZE);
    }

    private static Matrix4f display(LivingEntity holder, ItemStack stack, ItemDisplayContext context) {
        PoseStack pose = new PoseStack();
        Minecraft.getInstance().getItemRenderer().getModel(stack, holder.level(), holder, 0).getTransforms().getTransform(context).apply(false, pose);
        return pose.last().pose();
    }
}
