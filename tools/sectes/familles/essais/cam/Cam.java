package cam;
import java.nio.file.*; import java.util.*;
import net.minecraft.client.*; import net.neoforged.api.distmarker.Dist; import net.neoforged.fml.common.Mod; import net.neoforged.neoforge.client.event.ClientTickEvent; import net.neoforged.neoforge.common.NeoForge;
@Mod(value = "ctdcam", dist = Dist.CLIENT)
public class Cam {
    List<String[]> shots = new ArrayList<>(); int i = -1, wait = 0; boolean hidden; long last;
    public Cam() { try { for (String l : Files.readAllLines(Path.of("shots.txt"))) if (!l.isBlank()) shots.add(l.trim().split(" ")); } catch (Exception e) { throw new RuntimeException(e); }
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick()); }
    void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!hidden) { hidden = true; org.lwjgl.glfw.GLFW.glfwHideWindow(mc.getWindow().getWindow()); mc.options.pauseOnLostFocus = false; mc.options.hideGui = true; }
        if (mc.level == null || mc.player == null) return;
        if (mc.screen != null) mc.setScreen(null);
        wait++;
        if (i < 0) { if (wait == 40) for (String c : new String[] {"gamemode spectator", "gamerule doDaylightCycle false", "time set 4000", "weather clear", "effect give @s minecraft:night_vision infinite 0 true"}) if (!c.startsWith("effect")) mc.player.connection.sendCommand(c); if (wait > 60) { i = 0; go(mc); } return; }
        if (shots.get(i)[0].contains("clic")) {
            if (wait == 80) { System.out.println("CLIC " + mc.hitResult.getType() + " " + mc.hitResult.getLocation()); if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult h) mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, h); }
            if (wait == 60) { mc.player.connection.sendCommand("clear @s"); }
            if (wait == 79) System.out.println("MAIN " + mc.player.getMainHandItem() + " mode " + mc.gameMode.getPlayerMode());
            if (wait > 80 && wait % 20 == 0) { try { var f = net.minecraft.client.gui.Gui.class.getDeclaredField("overlayMessageString"); f.setAccessible(true); var t = (net.minecraft.network.chat.Component) f.get(mc.gui); System.out.println("BARRE " + wait + " " + (t == null ? "" : t.getString()) + " " + mc.player.position()); } catch (Exception e) { System.out.println("BARRE " + e); } }
            if (wait == 170) mc.player.setXRot(0);
            if (wait == 175) net.minecraft.client.Screenshot.grab(mc.gameDirectory, shots.get(i)[0] + "_faille.png", mc.getMainRenderTarget(), m -> {});
            if (wait == 185) mc.options.keyUp.setDown(true);
            if (wait == 215) mc.options.keyUp.setDown(false);
            if (wait < 320) return;
        }
        if (shots.get(i)[0].contains("film")) {
            if (wait >= 300 && wait < 336 && wait % 4 == 0) { int k = (wait - 300) / 4; String m = shots.get(i)[0] + k + ".png"; System.out.println("IPS " + m + " " + mc.getFps()); net.minecraft.client.Screenshot.grab(mc.gameDirectory, m, mc.getMainRenderTarget(), t -> {}); }
            if (wait < 340) return;
        }
        if (wait < 50 || (wait < 700 && !(mc.levelRenderer.hasRenderedAllSections() && wait > 90))) return;
        String n = shots.get(i)[0];
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, n + ".png", mc.getMainRenderTarget(), m -> System.out.println("PHOTO " + n + " " + mc.player.position()));
        if (++i >= shots.size()) { mc.stop(); return; }
        go(mc);
    }
    void go(Minecraft mc) { String[] s = shots.get(i); wait = 0; if (s[0].startsWith("niv")) mc.player.connection.sendCommand("formation level " + s[0].charAt(3)); mc.player.connection.sendCommand(s[0].endsWith("_survie") ? "gamemode survival" : "gamemode spectator"); mc.player.connection.sendCommand("tp @s " + s[1] + " " + s[2] + " " + s[3] + " " + s[4] + " " + s[5]); }
}
