package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/** No monster appears by itself in the zone. Spawners, raids and patrols still work. */
@EventBusSubscriber(modid = CTDMod.MODID)
public record NoNaturalMonstersEffect() implements RuneEffect {
    public static final MapCodec<NoNaturalMonstersEffect> CODEC = MapCodec.unit(new NoNaturalMonstersEffect());

    @Override
    public MapCodec<NoNaturalMonstersEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("no_natural_monsters");
    }

    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() == MobSpawnType.NATURAL && event.getEntity() instanceof Enemy
                && FormationManager.at(event.getLevel().getLevel(), new Vec3(event.getX(), event.getY(), event.getZ()))
                        .stream().anyMatch(formation -> formation.runes().effects(NoNaturalMonstersEffect.class)
                                .findAny().isPresent())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }
}
