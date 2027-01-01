package net.ctd.ctdmod.client.village;

import net.ctd.ctdmod.village.murim.talk.SpeechPayload;
import net.minecraft.client.Minecraft;

/** What the server tells of a talk. */
public final class ClientTalk {
    private ClientTalk() {
    }

    /** Unless the player looks at something else by now. */
    public static void hear(SpeechPayload speech) {
        Minecraft game = Minecraft.getInstance();
        if (game.screen instanceof TalkScreen screen) {
            screen.hear(speech);
        } else if (game.screen == null) {
            game.setScreen(new TalkScreen(speech));
        } else {
            TalkScreen.leave(speech.page());
        }
    }

    public static void end() {
        Minecraft game = Minecraft.getInstance();
        if (game.screen instanceof TalkScreen) {
            game.setScreen(null);
        }
    }
}
