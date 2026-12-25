package net.ctd.ctdmod.client.combat.anim;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** The movements of the fight, from {@code assets/<namespace>/combat_anim/<style>/<movement>.json}. */
public final class CombatAnimations extends SimpleJsonResourceReloadListener {
    private static final Map<String, CombatAnimation> ALL = new HashMap<>();

    private CombatAnimations() {
        super(new Gson(), "combat_anim");
    }

    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new CombatAnimations());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        ALL.clear();
        files.forEach((id, json) -> {
            try {
                ALL.put(id.getPath(), CombatAnimation.read(json.getAsJsonObject()));
            } catch (JsonParseException | IllegalStateException e) {
                LogUtils.getLogger().error("Could not read the combat animation {}", id, e);
            }
        });
    }

    /** @param name {@code <style>/<movement>} */
    @Nullable
    public static CombatAnimation get(String name) {
        return ALL.get(name);
    }

    public static Collection<String> names() {
        return ALL.keySet();
    }
}
