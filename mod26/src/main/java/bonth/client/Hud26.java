package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Dibujo del HUD de 26.x: lineas de texto, hitboxes y waypoints proyectados a la pantalla. */
public class Hud26 {
    private static double lx, lz, speed;
    private static long joined;
    private static final java.util.ArrayDeque<Long> LEFT = new java.util.ArrayDeque<>(), RIGHT = new java.util.ArrayDeque<>();
    private static boolean wasL, wasR;

    /** Clics por segundo {izquierdo, derecho}. */
    private static int[] cps(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = R26.down(R26.field(mc.options, "keyAttack")), r = R26.down(R26.field(mc.options, "keyUse"));
        if (l && !wasL) LEFT.addLast(now);
        if (r && !wasR) RIGHT.addLast(now);
        wasL = l; wasR = r;
        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.pollFirst();
        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.pollFirst();
        return new int[]{LEFT.size(), RIGHT.size()};
    }

    /** Teclas W A S D y espacio, iluminadas al pulsarlas. */
    private static void keys(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
        String[] names = {"keyUp", "keyLeft", "keyDown", "keyRight", "keyJump"}, label = {"W", "A", "S", "D", "_"};
        int[][] pos = {{22, 0}, {0, 22}, {22, 22}, {44, 22}, {0, 44}};
        for (int i = 0; i < 5; i++) {
            boolean on = R26.down(R26.field(mc.options, names[i]));
            int w = i == 4 ? 64 : 20, px = x + pos[i][0], py = y + pos[i][1];
            g.fill(px, py, px + w, py + 20, on ? 0xB0FFFFFF : 0x90000000);
            if (i == 4) g.fill(px + 14, py + 9, px + 50, py + 11, on ? 0xFF000000 : 0xFFFFFFFF);
            else g.text(mc.font, label[i], px + 10 - mc.font.width(label[i]) / 2, py + 6, on ? 0xFF000000 : 0xFFFFFFFF);
        }
    }

    static void border(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
    }
    static int alpha(int c, int a) { return (a << 24) | (c & 0xFFFFFF); }

    static void render(GuiGraphicsExtractor g, Minecraft mc) {
        speed = Math.hypot(mc.player.getX() - lx, mc.player.getZ() - lz) * 20;
        lx = mc.player.getX(); lz = mc.player.getZ();
        List<String> lines = new ArrayList<>();
        if (Bonth26.on("fps")) lines.add(mc.getFps() + " FPS");
        if (Bonth26.on("coords")) lines.add(String.format("XYZ: %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (Bonth26.on("dir")) { String[] d = {"Sur", "Oeste", "Norte", "Este"}; lines.add(Tr26.t(d[Math.floorMod(Math.round(mc.player.getYRot() / 90f), 4)])); }
        if (Bonth26.on("speed")) lines.add(String.format("%.1f b/s", speed));
        if (Bonth26.on("ping")) {
            try { var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID()); if (info != null) lines.add(info.getLatency() + " ms"); } catch (Throwable t) { }
        }
        if (Bonth26.on("cps")) { int[] c = cps(mc); lines.add(c[0] + " | " + c[1] + " CPS"); }
        if (Bonth26.on("memory")) { Runtime r = Runtime.getRuntime(); long used = (r.totalMemory() - r.freeMemory()) >> 20, max = r.maxMemory() >> 20; lines.add(used + "/" + max + " MB"); }
        if (Bonth26.on("yawpitch")) lines.add(String.format("%.1f / %.1f", mc.player.getYRot(), mc.player.getXRot()));
        if (Bonth26.on("playtime")) { if (joined == 0) joined = System.currentTimeMillis(); long s = (System.currentTimeMillis() - joined) / 1000; lines.add(String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)); }
        if (Bonth26.on("server")) { Object sd = mc.getCurrentServer(); Object ip = R26.field(sd, "ip"); lines.add(ip == null ? Tr26.t("Un jugador") : ip.toString()); }
        if (Bonth26.on("clock")) lines.add(java.time.LocalTime.now().withNano(0).toString());
        if (Bonth26.on("armor")) {
            EquipmentSlot[] sl = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot s : sl) {
                ItemStack it = mc.player.getItemBySlot(s);
                if (it.isEmpty()) continue;
                lines.add(it.getHoverName().getString() + (it.getMaxDamage() > 0 ? " " + (it.getMaxDamage() - it.getDamageValue()) + "/" + it.getMaxDamage() : ""));
            }
        }
        if (Bonth26.on("effects")) {
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                String t = e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + " ";
                int secs = e.getDuration() / 20;
                lines.add(t + (e.getDuration() < 0 || e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", secs / 60, secs % 60)));
            }
        }
        int y = 4;
        for (String l : lines) {
            g.fill(4, y, 12 + mc.font.width(l), y + 14, 0x90000000);
            g.text(mc.font, l, 8, y + 3, 0xFFFFFFFF);
            y += 16;
        }
        if (Bonth26.on("keys")) keys(g, mc, 8, y + 4);
        project(g, mc);
        Capturas26.render(g, mc);
    }

    private static void project(GuiGraphicsExtractor g, Minecraft mc) {
        boolean hb = Bonth26.on("hitbox"), wp = Bonth26.on("waypoints") && !Bonth26.WAYPOINTS.isEmpty();
        if (!hb && !wp) return;
        int W = mc.getWindow().getGuiScaledWidth(), H = mc.getWindow().getGuiScaledHeight();
        double tv = Math.tan(Math.toRadians(mc.options.fov().get()) / 2), th = tv * W / (double) H;
        double yaw = Math.toRadians(mc.player.getYRot()), pitch = Math.toRadians(mc.player.getXRot());
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        Vec3 eye = mc.player.getEyePosition();
        if (hb) Hitbox26.render(g, mc, W, H, mc.options.fov().get());
        if (wp) {
            String dim = Bonth26.dim(mc);
            for (Bonth26.Wp w : Bonth26.WAYPOINTS) {
                if (!w.on || !w.dim.equals(dim)) continue;
                double dx = w.x + 0.5 - eye.x, dy = w.y + 0.5 - eye.y, dz = w.z + 0.5 - eye.z;
                double z = dx * fx + dy * fy + dz * fz;
                if (z < 0.5) continue;
                double x = dx * rx + dz * rz, yy = dx * ux + dy * uy + dz * uz;
                int sx = (int) (W / 2.0 + (x / z) / th * (W / 2.0)), sy = (int) (H / 2.0 - (yy / z) / tv * (H / 2.0));
                if (sx < -40 || sx > W + 40 || sy < -40 || sy > H + 40) continue;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                int col = Bonth26.COLORS[Math.floorMod(w.color, Bonth26.COLORS.length)];
                int s = (int) Math.max(5, Math.min(14, 90 / Math.max(1, dist * 0.25 + 3)));
                g.fill(sx - 1, 0, sx + 1, sy - s, alpha(col, 0x70));
                g.fill(sx - s, sy - s, sx + s, sy + s, alpha(col, 0x55));
                border(g, sx - s, sy - s, s * 2, s * 2, col);
                String label = w.name + " [" + (int) dist + "m]";
                int tw = mc.font.width(label), ly = Math.max(2, sy - s - 16);
                g.fill(sx - tw / 2 - 4, ly, sx + tw / 2 + 4, ly + 12, 0xB0000000);
                border(g, sx - tw / 2 - 4, ly, tw + 8, 12, col);
                g.text(mc.font, label, sx - tw / 2, ly + 2, 0xFFFFFFFF);
            }
        }
    }
}
