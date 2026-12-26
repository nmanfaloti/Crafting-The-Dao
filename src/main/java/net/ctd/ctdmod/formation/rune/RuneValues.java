package net.ctd.ctdmod.formation.rune;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceLocation;

/**
 * Names of the values of a formation that runes can change, see
 * {@link net.ctd.ctdmod.formation.rune.effect.ChangeValueEffect}. Runes add a share to them, or to
 * a factor of 1. Their names are translated by {@code rune_value.<namespace>.<name>}.
 */
public final class RuneValues {
    /** Energy used all the time. */
    public static final ResourceLocation ENERGY_USE = value("energy_use");

    // Qi Gathering
    /** What the Qi gain is multiplied by in the end. Runes change it through the bonus: only its limit is used. */
    public static final ResourceLocation QI_GAIN = value("qi_gain");
    /** What the formation adds to the Qi gain. */
    public static final ResourceLocation QI_BONUS = value("qi_bonus");
    /** Share of that left at the edge of the zone. */
    public static final ResourceLocation EDGE_SHARE = value("edge_share");

    // Celestial Shield
    public static final ResourceLocation ABSORPTION = value("absorption");
    public static final ResourceLocation BREAK_CHANCE = value("break_chance");
    public static final ResourceLocation EXPLOSION_DAMAGE = value("explosion_damage");
    /** Energy used by each projectile. */
    public static final ResourceLocation PROJECTILE_COST = value("projectile_cost");
    /** Share of its speed a projectile keeps. */
    public static final ResourceLocation PROJECTILE_SPEED = value("projectile_speed");

    // Combat and watch
    public static final ResourceLocation STRIKE_DAMAGE = value("strike_damage");
    /** Share of their speed the enemies lose. */
    public static final ResourceLocation SLOWNESS = value("slowness");
    public static final ResourceLocation WATCH_RADIUS = value("watch_radius");

    // Eternal Spring
    /** What the speed of the plants is multiplied by in the end. Runes change the growth: only its limit is used. */
    public static final ResourceLocation PLANT_SPEED = value("plant_speed");
    public static final ResourceLocation PLANT_GROWTH = value("plant_growth");
    /** Chance of one more item in a harvest. */
    public static final ResourceLocation HARVEST_CHANCE = value("harvest_chance");
    /** Chance that farmland resists when someone falls on it. */
    public static final ResourceLocation FARMLAND_CHANCE = value("farmland_chance");

    // Serene Heart
    /** How fast its bonus grows. */
    public static final ResourceLocation SERENITY_SPEED = value("serenity_speed");
    /** The largest bonus. */
    public static final ResourceLocation SERENITY_MAX = value("serenity_max");
    /** Share of the bonus left after a move. */
    public static final ResourceLocation SERENITY_KEPT = value("serenity_kept");
    public static final ResourceLocation MEDITATION_DAMAGE = value("meditation_damage");

    // River of Time
    /** What the speed of a machine is multiplied by in the end. Only its limit is used. */
    public static final ResourceLocation TIME_SPEED = value("time_speed");
    public static final ResourceLocation MACHINE_SPEED = value("machine_speed");
    public static final ResourceLocation BREWING_SPEED = value("brewing_speed");
    public static final ResourceLocation FURNACE_FUEL = value("furnace_fuel");

    // Formations that ask for Qi
    /** What a player pays for the formation to act again at once, see {@link net.ctd.ctdmod.formation.QiPrice}. */
    public static final ResourceLocation QI_COST = value("qi_cost");

    // Nine Thunders
    /** Time before the formation can act again without Qi. */
    public static final ResourceLocation RECHARGE = value("recharge");

    // Phoenix Nirvana
    /** Share of their health the saved player gets back. */
    public static final ResourceLocation REBIRTH_HEALTH = value("rebirth_health");
    /** Chance of not losing a corner. */
    public static final ResourceLocation CORNER_CHANCE = value("corner_chance");

    // Blood Sacrifice
    /** Share added to the damage of the owner. */
    public static final ResourceLocation SACRIFICE_DAMAGE = value("sacrifice_damage");
    public static final ResourceLocation DAMAGE_TAKEN = value("damage_taken");
    /** Share of the armour of the enemies that is ignored. */
    public static final ResourceLocation ARMOR_PIERCING = value("armor_piercing");
    /** Health taken from the owner. */
    public static final ResourceLocation BLOOD_COST = value("blood_cost");

    // Concealment
    /** How many blocks above the centre are hidden. */
    public static final ResourceLocation HIDDEN_HEIGHT = value("hidden_height");
    /** How far the sounds of the zone go. */
    public static final ResourceLocation SOUND_REACH = value("sound_reach");

    // Labyrinth
    /** Minutes before an enemy can leave from everywhere. */
    public static final ResourceLocation FREE_EXIT = value("free_exit");
    /** How often the good door changes. */
    public static final ResourceLocation DOOR_CHANGES = value("door_changes");
    /** How well the good door is seen. */
    public static final ResourceLocation DOOR_HINT = value("door_hint");
    /** Chance that an ender pearl does not take an enemy out. */
    public static final ResourceLocation PEARL_FAILURE = value("pearl_failure");

    // Mist
    /** How far the enemies see. */
    public static final ResourceLocation SIGHT = value("sight");
    /** How many monsters each enemy believes to see. */
    public static final ResourceLocation FAKE_MONSTERS = value("fake_monsters");

    // Prison
    /** Energy used by each enemy locked up. */
    public static final ResourceLocation CAPTURE_COST = value("capture_cost");
    /** How long it holds, in seconds, in the end. Runes change it through its time: only its limit is used. */
    public static final ResourceLocation PRISON_SECONDS = value("prison_seconds");
    public static final ResourceLocation PRISON_TIME = value("prison_time");
    /** What the prisoners do to others. */
    public static final ResourceLocation PRISONER_DAMAGE = value("prisoner_damage");
    /** What the prisoners get when they heal. */
    public static final ResourceLocation PRISONER_HEALING = value("prisoner_healing");

    // Extermination of Immortals
    /** Damage a giant sword takes before it falls. */
    public static final ResourceLocation SWORD_HEALTH = value("sword_health");
    /** Time before a fallen sword stands again. */
    public static final ResourceLocation SWORD_RETURN = value("sword_return");

    // Great Protection
    /** How many formations it can be linked to. */
    public static final ResourceLocation LINKS = value("links");
    /** How far they can be. */
    public static final ResourceLocation LINK_RANGE = value("link_range");
    /** Energy used by the linked formations. */
    public static final ResourceLocation LINKED_ENERGY = value("linked_energy");
    /** Damage of the linked formations. */
    public static final ResourceLocation LINKED_DAMAGE = value("linked_damage");
    /** Share of the damage the linked shields absorb. */
    public static final ResourceLocation LINKED_ABSORPTION = value("linked_absorption");

    // Spiritual Source
    /** How fast it collects Qi. */
    public static final ResourceLocation COLLECTION = value("collection");
    /** Added to it when there is water in the zone. */
    public static final ResourceLocation WATER_COLLECTION = value("water_collection");
    /** Added to it high in the sky. */
    public static final ResourceLocation HIGH_COLLECTION = value("high_collection");
    /** Seconds of collection given by each monster killed in the zone. */
    public static final ResourceLocation KILL_COLLECTION = value("kill_collection");
    /** How much Qi it can keep. */
    public static final ResourceLocation QI_RESERVE = value("qi_reserve");
    /** Qi taken by the formations it feeds. */
    public static final ResourceLocation COLLECTED_USE = value("collected_use");

    // Puppet Army
    public static final ResourceLocation PUPPET_HEALTH = value("puppet_health");
    public static final ResourceLocation PUPPET_SPEED = value("puppet_speed");
    /** Health the puppets get back out of a fight. */
    public static final ResourceLocation PUPPET_REPAIR = value("puppet_repair");
    /** Share of it they also get in a fight. */
    public static final ResourceLocation PUPPET_COMBAT_REPAIR = value("puppet_combat_repair");
    /** Share of their health all of them get back for each enemy they kill. */
    public static final ResourceLocation PUPPET_KILL_REPAIR = value("puppet_kill_repair");
    /** Time before a destroyed one is whole again. */
    public static final ResourceLocation PUPPET_RETURN = value("puppet_return");

    // Any formation
    /** Minutes it goes on after it lost a corner. */
    public static final ResourceLocation LOST_CORNER = value("lost_corner");
    /** What its owner learns from it. */
    public static final ResourceLocation MASTERY = value("mastery");
    /** Seconds its effect lasts after someone left the zone. */
    public static final ResourceLocation LINGER = value("linger");
    /** What the enemies of the zone do to others. */
    public static final ResourceLocation ENEMY_DAMAGE = value("enemy_damage");
    /** Share of the armour its hits ignore. */
    public static final ResourceLocation STRIKE_PIERCING = value("strike_piercing");

    // Rare runes
    /** Lightnings added to a series of the Nine Thunders. */
    public static final ResourceLocation MORE_STRIKES = value("more_strikes");
    /** How well the circle that warns of a lightning is seen. */
    public static final ResourceLocation WARNING_VISIBILITY = value("warning_visibility");
    /** Share of their speed the projectiles of the enemies keep in the zone. */
    public static final ResourceLocation ENEMY_PROJECTILE_SPEED = value("enemy_projectile_speed");
    /** Share of their health under which the enemies are finished. */
    public static final ResourceLocation EXECUTION_THRESHOLD = value("execution_threshold");
    /** How long nothing can hurt someone who was saved. */
    public static final ResourceLocation INVULNERABLE_SECONDS = value("invulnerable_seconds");

    // Rare runes of life and of the sect
    /** Chance that a harvested plant is put back with one of its seeds. */
    public static final ResourceLocation REPLANT_CHANCE = value("replant_chance");
    /** What meditation gains in the end in a Serene Heart, friends included. Only its limit is used. */
    public static final ResourceLocation SERENITY_BONUS = value("serenity_bonus");
    /** How fast the bad effects of those who meditate go away. */
    public static final ResourceLocation CLEANSING_SPEED = value("cleansing_speed");
    /** Speed of the hoppers, on top of the one of all the machines. */
    public static final ResourceLocation HOPPER_SPEED = value("hopper_speed");
    /** Experience given by the furnaces. */
    public static final ResourceLocation FURNACE_EXPERIENCE = value("furnace_experience");
    /** Time before the linked formations can act again. */
    public static final ResourceLocation LINKED_RECHARGE = value("linked_recharge");
    public static final ResourceLocation LINKED_QI_COST = value("linked_qi_cost");

    // Rare runes of the traps and hiding places
    /** How fast the monsters of a mist run. */
    public static final ResourceLocation FAKE_MONSTER_SPEED = value("fake_monster_speed");

    // Storage
    /** How many blocks above the zone chests are linked too. */
    public static final ResourceLocation CHEST_HEIGHT = value("chest_height");
    /** How long a stranger takes to break a chest of the zone. */
    public static final ResourceLocation CHEST_BREAK_TIME = value("chest_break_time");
    /** Speed of the hoppers that use its centre. */
    public static final ResourceLocation CENTER_HOPPER_SPEED = value("center_hopper_speed");

    // Teleportation
    /** How far a rift can lead. */
    public static final ResourceLocation RIFT_RANGE = value("rift_range");
    /** Seconds a rift stays open. */
    public static final ResourceLocation RIFT_TIME = value("rift_time");
    /** Health lost by a backlash. */
    public static final ResourceLocation BACKLASH = value("backlash");

    // Phantom Wall
    /** How many blocks it can have. */
    public static final ResourceLocation PHANTOM_BLOCKS = value("phantom_blocks");

    private RuneValues() {
    }

    private static ResourceLocation value(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name);
    }
}
