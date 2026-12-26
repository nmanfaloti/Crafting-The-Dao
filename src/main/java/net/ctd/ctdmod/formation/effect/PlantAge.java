package net.ctd.ctdmod.formation.effect;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collections;
import java.util.Optional;

/** Reads how grown a plant is. */
final class PlantAge {
    /** Name of the property of the plants of the game that tells it. */
    private static final String AGE = "age";

    private PlantAge() {
    }

    static Optional<IntegerProperty> of(BlockState plant) {
        for (Property<?> property : plant.getProperties()) {
            if (property instanceof IntegerProperty age && age.getName().equals(AGE)) {
                return Optional.of(age);
            }
        }
        return Optional.empty();
    }

    /** The same plant, on the same side of its support, when it starts to grow. */
    static BlockState youngest(BlockState plant) {
        return of(plant).map(age -> plant.setValue(age, Collections.min(age.getPossibleValues()))).orElse(plant);
    }

    static BlockState oldest(BlockState plant) {
        return of(plant).map(age -> plant.setValue(age, Collections.max(age.getPossibleValues()))).orElse(plant);
    }

    /** One stage more, or empty if there is none. */
    static Optional<BlockState> next(BlockState plant) {
        return of(plant).filter(age -> age.getPossibleValues().contains(plant.getValue(age) + 1))
                .map(age -> plant.setValue(age, plant.getValue(age) + 1));
    }
}
