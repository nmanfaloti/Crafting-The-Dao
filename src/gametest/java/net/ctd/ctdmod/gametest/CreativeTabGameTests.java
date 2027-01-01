package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.CreativeTabs;
import net.ctd.ctdmod.forge.Forge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The creative tabs show every item of the mod, and none of them is empty. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public final class CreativeTabGameTests {
    private static final List<ResourceKey<CreativeModeTab>> TABS = List.of(CreativeTabs.CULTIVATION, CreativeTabs.ALCHEMY, CreativeTabs.GARDEN, CreativeTabs.COOKING,
            CreativeTabs.FORMATIONS, CreativeTabs.FORGE, CreativeTabs.WEAPONS, CreativeTabs.ARMOR, CreativeTabs.EGGS, CreativeTabs.DECOR);

    private CreativeTabGameTests() {
    }

    private static List<ItemStack> shown(GameTestHelper h, ResourceKey<CreativeModeTab> key) {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key);
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(), true, h.getLevel().registryAccess()));
        return List.copyOf(tab.getDisplayItems());
    }

    @GameTest(template = "empty")
    public static void everyItemIsInOneTab(GameTestHelper h) {
        List<Set<Item>> tabs = TABS.stream().map(tab -> shown(h, tab).stream().map(ItemStack::getItem).collect(Collectors.toSet())).toList();
        for (int i = 0; i < TABS.size(); i++) {
            if (tabs.get(i).isEmpty()) {
                h.fail("nothing in " + TABS.get(i).location());
            }
        }
        List<String> wrong = BuiltInRegistries.ITEM.entrySet().stream().filter(item -> item.getKey().location().getNamespace().equals(CTDMod.MODID))
                .filter(item -> item.getValue() != Forge.MOLTEN_METAL.get()) // only comes out of the hearth
                .flatMap(item -> {
                    long in = tabs.stream().filter(tab -> tab.contains(item.getValue())).count();
                    return in == 1 ? Stream.empty() : Stream.of(item.getKey().location().getPath() + " in " + in);
                }).sorted().toList();
        if (!wrong.isEmpty()) {
            h.fail("not in one tab: " + wrong);
        }
        h.succeed();
    }
}
