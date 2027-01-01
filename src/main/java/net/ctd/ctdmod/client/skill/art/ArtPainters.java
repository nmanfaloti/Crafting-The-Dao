package net.ctd.ctdmod.client.skill.art;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.client.skill.art.paint.DemonHells;
import net.ctd.ctdmod.client.skill.art.paint.DemonWonders;
import net.ctd.ctdmod.client.skill.art.paint.DemonicArts;
import net.ctd.ctdmod.client.skill.art.paint.DongyingArts;
import net.ctd.ctdmod.client.skill.art.paint.DongyingWonders;
import net.ctd.ctdmod.client.skill.art.paint.MontHuaArts;
import net.ctd.ctdmod.client.skill.art.paint.NamgungArts;
import net.ctd.ctdmod.client.skill.art.paint.NamgungWonders;
import net.ctd.ctdmod.client.skill.art.paint.PengArts;
import net.ctd.ctdmod.client.skill.art.paint.ShaolinArts;
import net.ctd.ctdmod.client.skill.art.paint.TangArts;
import net.ctd.ctdmod.client.skill.art.paint.TaoistArts;
import net.ctd.ctdmod.client.skill.art.paint.WudangArts;
import net.ctd.ctdmod.client.skill.art.paint.YangArts;

/** All the looks that an art may have, by the name that the data gives. */
public final class ArtPainters {
    private static final Map<String, ArtPainter> ALL = new HashMap<>();

    static {
        List.of(MontHuaArts.LOOKS, MontHuaArts.TRIALS, ShaolinArts.LOOKS, ShaolinArts.TRIALS, WudangArts.LOOKS, WudangArts.TRIALS, TaoistArts.LOOKS, TaoistArts.TRIALS, TaoistArts.WONDERS, TaoistArts.PHASES, NamgungArts.LOOKS, NamgungWonders.LOOKS, PengArts.LOOKS, PengArts.TRIALS, YangArts.LOOKS, YangArts.TRIALS, YangArts.WONDERS, TangArts.LOOKS, TangArts.TRIALS, TangArts.WONDERS, DemonicArts.LOOKS, DemonWonders.LOOKS, DemonHells.LOOKS, DongyingArts.LOOKS, DongyingWonders.LOOKS).forEach(ALL::putAll);
    }

    private ArtPainters() {
    }

    public static Optional<ArtPainter> of(String look) {
        return Optional.ofNullable(ALL.get(look));
    }
}
