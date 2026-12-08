package bonth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Lo que cambia entre versiones de Minecraft, para 26.x (nombres oficiales de Mojang). Lo dudoso va por reflexion y, si no existe, no hace nada. */
public final class Compat {
    private Compat() { }

    public static void tex(GuiGraphicsExtractor c, Identifier id, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th) {
        c.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, rw, rh, tw, th);
    }

    public static void push(GuiGraphicsExtractor c, float x, float y, float scale) { var m = c.pose(); m.pushMatrix(); m.translate(x, y); m.scale(scale, scale); }
    public static void pop(GuiGraphicsExtractor c) { c.pose().popMatrix(); }
    /** Gira lo que se dibuje despues (entre push y pop), en grados. */
    public static void rotate(GuiGraphicsExtractor c, float deg) { c.pose().rotate((float) Math.toRadians(deg)); }
    public static void scissor(GuiGraphicsExtractor c, float ox, float oy, float sc, int x1, int y1, int x2, int y2) { c.enableScissor(x1, y1, x2, y2); }

    /** Un item por nombre de campo de Items; prueba varios nombres (algunos cambian entre 26.x). */
    public static net.minecraft.world.item.Item item(String... names) {
        for (String n : names) {
            try {
                Object o = net.minecraft.world.item.Items.class.getField(n).get(null);
                if (o instanceof net.minecraft.world.item.Item it) return it;
            } catch (Throwable ignored) { }
        }
        return net.minecraft.world.item.Items.BARRIER;
    }

    /** Dibuja un item (el nombre del metodo cambio entre 1.21.11 y 26.x). */
    public static void item(GuiGraphicsExtractor c, ItemStack s, int x, int y) {
        if (R26.invoke(c, "item", s, x, y)) return;
        R26.invoke(c, "renderItem", s, x, y);
    }
    public static void stackOverlay(GuiGraphicsExtractor c, net.minecraft.client.gui.Font f, ItemStack s, int x, int y) {
        if (R26.invoke(c, "itemDecorations", f, s, x, y)) return;
        R26.invoke(c, "renderItemDecorations", f, s, x, y);
    }

    public static KeyMapping key(String name, int code) { return new KeyMapping(name, code, Bonth26.category()); }
    public static boolean matches(KeyMapping k, int key, int scan) { return Boolean.TRUE.equals(R26.call(k, "matches", new net.minecraft.client.input.KeyEvent(key, scan, 0))); }
    public static Object keyOf(int key, int scan) {
        for (java.lang.reflect.Method m : InputConstants.class.getMethods()) {
            if (!m.getName().equals("getKey") || !java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
            try {
                if (m.getParameterCount() == 2 && m.getParameterTypes()[0] == int.class) return m.invoke(null, key, scan);
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == net.minecraft.client.input.KeyEvent.class) return m.invoke(null, new net.minecraft.client.input.KeyEvent(key, scan, 0));
            } catch (Throwable t) { }
        }
        return null;
    }

    public static String profileName(net.minecraft.client.multiplayer.PlayerInfo e) {
        Object p = e.getProfile();
        Object n = R26.call(p, "name");
        if (n == null) n = R26.call(p, "getName");
        return n == null ? "" : n.toString();
    }
    public static net.minecraft.world.phys.Vec3 camPos(net.minecraft.client.Camera c) {
        Object v = R26.call(c, "position");
        if (v == null) v = R26.call(c, "getPosition");
        return v instanceof net.minecraft.world.phys.Vec3 p ? p : net.minecraft.world.phys.Vec3.ZERO;
    }
    public static boolean vanillaHitbox(boolean on) { Hitbox26.set(Minecraft.getInstance(), on); return true; }
    public static final boolean TIME_OK = false, SHIELD_OK = false;

    // ---------- ayudas para el HUD y los menus (todo lo dudoso por reflexion) ----------
    public static String dimId(net.minecraft.world.level.Level lv) {
        if (lv == null) return "";
        Object key = lv.dimension();
        Object id = R26.call(key, "identifier");
        if (id == null) id = R26.call(key, "location");
        if (id != null) return id.toString();
        String s = String.valueOf(key);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([a-z0-9_.-]+:[a-z0-9_./-]+)\\]?\\s*$").matcher(s);
        return m.find() ? m.group(1) : s;
    }
    public static net.minecraft.client.Camera camera(Minecraft mc) {
        Object cam = R26.call(mc.gameRenderer, "getMainCamera");
        if (cam == null) cam = R26.call(mc.gameRenderer, "getCamera");
        return cam instanceof net.minecraft.client.Camera c ? c : null;
    }
    private static float num(Object o, float def) { return o instanceof Number n ? n.floatValue() : def; }
    public static float camYaw(net.minecraft.client.Camera c) { Object v = R26.call(c, "getYRot"); if (v == null) v = R26.call(c, "yRot"); return num(v, 0f); }
    public static float camPitch(net.minecraft.client.Camera c) { Object v = R26.call(c, "getXRot"); if (v == null) v = R26.call(c, "xRot"); return num(v, 0f); }

    public static String effectKey(net.minecraft.world.effect.MobEffectInstance e) {
        Object n = R26.call(e.getEffect(), "getRegisteredName");
        return n == null ? "minecraft:speed" : n.toString();
    }
    public static String effectName(net.minecraft.world.effect.MobEffectInstance e) { return e.getEffect().value().getDisplayName().getString(); }
    public static boolean effectIcon(net.minecraft.world.effect.MobEffectInstance e) {
        Object v = R26.call(e, "showIcon");
        if (v == null) v = R26.call(e, "isVisible");
        return !Boolean.FALSE.equals(v);
    }
    public static boolean cooling(net.minecraft.world.entity.player.Player p, net.minecraft.world.item.Item it) {
        Object cd = R26.call(p, "getCooldowns");
        Object r = R26.call(cd, "isOnCooldown", new ItemStack(it));
        return Boolean.TRUE.equals(r);
    }
    public static float cooldownProgress(net.minecraft.world.entity.player.Player p, ItemStack st) {
        Object cd = R26.call(p, "getCooldowns");
        Object r = R26.call(cd, "getCooldownPercent", st, 0f);
        return r instanceof Number n ? n.floatValue() : 0f;
    }
    public static net.minecraft.world.item.Item[] cooldownItems(net.minecraft.world.item.Item[] base) { return base; }
    public static String packId(Object pack) {
        Object id = R26.call(pack, "getId");
        return id == null ? "" : id.toString();
    }
    public static String packTitle(Object pack) {
        Object t = R26.call(pack, "getTitle");
        Object s = R26.call(t, "getString");
        return s == null ? "" : s.toString();
    }
    public static java.util.List<Object> enabledPacks(Minecraft mc) {
        Object repo = R26.call(mc, "getResourcePackRepository");
        Object sel = R26.call(repo, "getSelectedPacks");
        return sel instanceof java.util.Collection<?> c ? new java.util.ArrayList<>(c) : new java.util.ArrayList<>();
    }
    /** Asigna otra tecla a un KeyMapping y guarda las opciones. */
    public static void rebind(Minecraft mc, KeyMapping k, int key, int scan) {
        Object kk = keyOf(key, scan);
        if (kk == null) return;
        for (java.lang.reflect.Method m : KeyMapping.class.getMethods()) {
            if (m.getName().equals("setKey") && m.getParameterCount() == 1) { try { m.invoke(k, kk); } catch (Throwable t) { } break; }
        }
        for (java.lang.reflect.Method m : KeyMapping.class.getMethods()) {
            if (m.getName().equals("resetMapping") && m.getParameterCount() == 0) { try { m.invoke(null); } catch (Throwable t) { } break; }
        }
        R26.call(mc.options, "save");
    }
    public static String clipboard(Minecraft mc) {
        Object s = R26.call(R26.field(mc, "keyboardHandler"), "getClipboard");
        return s == null ? "" : s.toString();
    }
    public static void setClipboard(Minecraft mc, String s) { R26.clipboard(mc, s); }
    public static float saturation(net.minecraft.world.entity.player.Player p) {
        Object f = R26.call(p, "getFoodData");
        Object s = R26.call(f, "getSaturationLevel");
        return s instanceof Number n ? n.floatValue() : 0f;
    }
    public static long dayTime(Minecraft mc) {
        Object v = R26.call(mc.level, "getDayTime");
        return v instanceof Number n ? n.longValue() : 0L;
    }
}
