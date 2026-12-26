package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.pill.JadeVialItem;
import net.ctd.ctdmod.alchemy.pill.Pill;
import net.ctd.ctdmod.alchemy.pill.PillConsumption;
import net.ctd.ctdmod.alchemy.pill.VialContents;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.ctd.ctdmod.toxicity.Toxicity;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class PillGameTests {
    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setData(CTDAttachments.TOXICITY, Toxicity.NONE);
        p.setData(CTDAttachments.CULTIVATION, CultivationData.DEFAULT);
        return p;
    }

    private static ItemStack pill(net.ctd.ctdmod.core.definition.ItemDefinition<?> item, int grade) {
        return GradedItemStack.createFromStack(item.stack(), grade).getStack();
    }

    @GameTest(template = "empty")
    public static void everyPillHasADefinition(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, registries.registryOrThrow(CTDRegistries.PILL).size() == 14, "14 pills");
        for (var item : CTDItems.pills()) {
            check(h, Pill.of(registries, item.get()).isPresent(), "definition for " + item.id());
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void healingPillHealsAndPoisons(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setHealth(10);
        check(h, PillConsumption.swallow(p, pill(CTDItems.HEALING_PILL, 1)), "swallowed");
        check(h, Math.abs(p.getHealth() - 14) < 0.01, "4 HP at once: " + p.getHealth());
        check(h, p.hasEffect(CTDMobEffects.MENDING), "heals over time");
        check(h, Math.abs(ToxicityManager.get(p).value() - 15) < 0.01, "25 x 0.6 toxicity: " + ToxicityManager.get(p));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gradeAndToxicityChangePotency(GameTestHelper h) {
        ServerPlayer p = player(h);
        float max = p.getData(CTDAttachments.CULTIVATION).maxQi();
        float before = p.getData(CTDAttachments.CULTIVATION).qi();
        PillConsumption.swallow(p, pill(CTDItems.QI_RECOVERY_PILL, 2));
        float gained = p.getData(CTDAttachments.CULTIVATION).qi() - before;
        check(h, Math.abs(gained - max * 0.2f * 1.25f) < 0.01, "earthly = 125%: " + gained);
        p.setData(CTDAttachments.CULTIVATION, CultivationData.DEFAULT);
        ToxicityManager.set(p, new Toxicity(60, false));
        PillConsumption.swallow(p, pill(CTDItems.QI_RECOVERY_PILL, 2));
        float weak = p.getData(CTDAttachments.CULTIVATION).qi() - CultivationData.DEFAULT.qi();
        check(h, Math.abs(weak - max * 0.2f * 1.25f * 0.5f) < 0.01, "halved above 50: " + weak);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deviationBlocksPillsUntilUnder50(GameTestHelper h) {
        ServerPlayer p = player(h);
        float max = p.getData(CTDAttachments.CULTIVATION).maxQi();
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(max * 0.9f, max, 1));
        ToxicityManager.set(p, new Toxicity(80, false));
        PillConsumption.swallow(p, pill(CTDItems.BREAKTHROUGH_PILL_1, 1)); // +37.5
        check(h, ToxicityManager.get(p).deviated(), "deviated at 100: " + ToxicityManager.get(p));
        check(h, Math.abs(p.getData(CTDAttachments.CULTIVATION).qi() - max * 0.7f) < 0.01, "lost 20% of max Qi");
        check(h, !PillConsumption.swallow(p, pill(CTDItems.HEALING_PILL, 1)), "pills refused");
        ToxicityManager.add(p, -55);
        check(h, !ToxicityManager.get(p).deviated(), "settled under 50");
        check(h, PillConsumption.swallow(p, pill(CTDItems.HEALING_PILL, 1)), "pills accepted again");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void purifyingPillCleans(GameTestHelper h) {
        ServerPlayer p = player(h);
        ToxicityManager.set(p, new Toxicity(45, false));
        PillConsumption.swallow(p, pill(CTDItems.PURIFYING_PILL, 1));
        check(h, Math.abs(ToxicityManager.get(p).value() - 5) < 0.01, "45 - 40, not toxic itself: " + ToxicityManager.get(p));
        ToxicityManager.set(p, new Toxicity(60, false));
        PillConsumption.swallow(p, pill(CTDItems.PURIFYING_PILL, 1));
        check(h, Math.abs(ToxicityManager.get(p).value() - 40) < 0.01, "weakened above 50 too: " + ToxicityManager.get(p));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void realmLimitedPills(GameTestHelper h) {
        ServerPlayer p = player(h);
        check(h, !PillConsumption.swallow(p, pill(CTDItems.CELESTIAL_PROTECTION_PILL_2, 1)), "rank 2 refused in realm 1");
        check(h, PillConsumption.swallow(p, pill(CTDItems.CELESTIAL_PROTECTION_PILL_1, 3)), "rank 1 ok");
        check(h, Math.abs(TribulationBlessing.of(p).damageReduction() - 0.48f) < 0.01, "30% x 1.6");
        check(h, Math.abs(TribulationBlessing.strike(p, 10) - 5.2f) < 0.01, "strike reduced");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void meditationGainModifiers(GameTestHelper h) {
        ServerPlayer p = player(h);
        PillConsumption.swallow(p, pill(CTDItems.ACCUMULATION_PILL, 1));
        ToxicityManager.set(p, new Toxicity(85, false));
        float gain = NeoForge.EVENT_BUS.post(new MeditationGainEvent(p, 10)).getGain();
        check(h, Math.abs(gain - 10 * 1.5f * 0.5f) < 0.01, "+50% then halved above 80: " + gain);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void hundredVenomsBlocksPoison(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        PillConsumption.swallow(p, pill(CTDItems.HUNDRED_VENOMS_PILL, 1));
        check(h, !p.hasEffect(MobEffects.POISON), "poison removed");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        check(h, !p.hasEffect(MobEffects.POISON), "poison refused");
        h.succeed();
    }

    /** The game tells the night is over while everyone still sleeps and the light is still the one of the night. */
    @GameTest(template = "empty")
    public static void aNightOfSleepWashesToxicity(GameTestHelper h) {
        ServerPlayer sleeper = player(h);
        ServerPlayer awake = player(h);
        ToxicityManager.set(sleeper, new Toxicity(60, true));
        ToxicityManager.set(awake, new Toxicity(60, false));
        sleeper.startSleeping(sleeper.blockPosition());
        long night = 13000;
        EventHooks.onSleepFinished(h.getLevel(), 24000, night);
        sleeper.stopSleepInBed(false, false);
        check(h, Math.abs(ToxicityManager.get(sleeper).value() - 40) < 0.01, "60 - 20 after a night: " + ToxicityManager.get(sleeper));
        check(h, !ToxicityManager.get(sleeper).deviated(), "settled under 50");
        check(h, ToxicityManager.get(awake).value() == 60, "nothing for who did not sleep: " + ToxicityManager.get(awake));

        sleeper.startSleeping(sleeper.blockPosition());
        sleeper.stopSleepInBed(false, true);
        check(h, Math.abs(ToxicityManager.get(sleeper).value() - 40) < 0.01, "nothing for leaving the bed early: " + ToxicityManager.get(sleeper));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void jadeVial(GameTestHelper h) {
        ServerPlayer p = player(h);
        ItemStack vial = CTDItems.JADE_VIAL.stack();
        ItemStack heal = pill(CTDItems.HEALING_PILL, 1).copyWithCount(10);
        ItemStack qi = pill(CTDItems.QI_RECOVERY_PILL, 2).copyWithCount(10);
        VialContents c = JadeVialItem.contents(vial).insert(heal).contents();
        VialContents.Inserted second = c.insert(qi);
        check(h, second.amount() == 6, "only 16 fit: " + second.amount());
        c = second.contents();
        check(h, c.count() == 16 && c.pills().size() == 2, "two kinds");
        check(h, c.selectedPill().is(CTDItems.QI_RECOVERY_PILL.get()), "new kind selected");
        c = c.cycle(1);
        check(h, c.selectedPill().is(CTDItems.HEALING_PILL.get()), "cycled");
        JadeVialItem.setContents(vial, c);
        p.setHealth(10);
        vial.finishUsingItem(h.getLevel(), p);
        check(h, JadeVialItem.contents(vial).count() == 15 && p.getHealth() > 13, "swallowed one healing pill");
        check(h, !ItemStack.isSameItemSameComponents(pill(CTDItems.HEALING_PILL, 1), pill(CTDItems.HEALING_PILL, 2)),
                "grades do not stack");
        h.succeed();
    }
}
