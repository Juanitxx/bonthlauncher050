package bonth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Lo que cambia entre versiones de Minecraft, para 26.x (nombres oficiales de Mojang). Lo dudoso va por reflexion y, si no existe, no hace nada. */
public final class Compat {
    private Compat() { }

    // blit con "pipeline" de textura de interfaz: la clase RenderPipelines cambia de paquete entre versiones (26.4), asi que se busca sola.
    private static java.lang.reflect.Method BLIT; private static Object PIPE; private static boolean blitTried;
    private static final String[] PIPE_CLASSES = { "net.minecraft.client.renderer.RenderPipelines", "net.minecraft.client.renderer.pipeline.RenderPipelines",
        "net.minecraft.client.renderer.rendertype.RenderPipelines", "net.minecraft.client.gui.render.RenderPipelines", "com.mojang.blaze3d.pipeline.RenderPipelines" };
    private static java.lang.reflect.Method BLIT9; // blit(Identifier, x0, y0, x1, y1, u0, u1, v0, v1) sin pipeline (26.4)
    private static void findBlit() {
        blitTried = true;
        StringBuilder seen = new StringBuilder();
        for (java.lang.reflect.Method m : GuiGraphicsExtractor.class.getMethods()) {
            Class<?>[] t = m.getParameterTypes();
            if (!m.getName().equals("blit")) continue;
            seen.append("\n  ").append(m);
            if (t.length == 9 && t[0] == Identifier.class && t[1] == int.class && t[5] == float.class) BLIT9 = m;
            if (BLIT != null || t.length != 12 || t[1] != Identifier.class) continue;
            Object pipe = pipeFor(t[0]);
            if (pipe != null) { BLIT = m; PIPE = pipe; }
        }
        if (BLIT != null) System.out.println("[Bonth] blit con pipeline: " + PIPE);
        else if (BLIT9 != null) System.out.println("[Bonth] blit sin pipeline: " + BLIT9);
        else System.out.println("[Bonth] No encontre como dibujar imagenes (blit). Metodos vistos:" + seen);
    }
    /** Busca el valor "GUI_TEXTURED" del tipo que pide blit (RenderPipeline hasta 26.3, GuiPipeline en 26.4). */
    private static Object pipeFor(Class<?> type) {
        java.util.List<String> names = new java.util.ArrayList<>(java.util.List.of(PIPE_CLASSES));
        names.add(0, type.getName());
        names.add(1, type.getName() + "s");
        names.add(2, type.getPackageName() + ".RenderPipelines");
        names.add(3, type.getPackageName() + ".GuiPipelines");
        for (String n : names) { Object o = staticGui(n, type); if (o != null) return o; }
        if (type == java.util.function.Function.class) {
            for (String n : new String[] { "net.minecraft.client.renderer.RenderType", "net.minecraft.client.renderer.rendertype.RenderTypes" }) {
                try { var gm = Class.forName(n).getMethod("guiTextured", Identifier.class); return (java.util.function.Function<Object, Object>) id -> { try { return gm.invoke(null, id); } catch (Throwable e) { return null; } }; } catch (Throwable e) { }
            }
        }
        for (String n : R26.classesNamed("RenderPipelines", "GuiPipeline")) { Object o = staticGui(n, type); if (o != null) return o; }
        return null;
    }
    private static Object staticGui(String cls, Class<?> type) {
        try {
            Class<?> c = Class.forName(cls);
            Object best = null, any = null;
            for (java.lang.reflect.Field f : c.getFields()) {
                if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !type.isAssignableFrom(f.getType())) continue;
                String n = f.getName();
                if (n.equals("GUI_TEXTURED")) return f.get(null);
                if (best == null && (n.equals("TEXTURED") || n.startsWith("GUI_TEXTURED"))) best = f.get(null);
                if (any == null && n.contains("TEXTURED") && !n.contains("PREMULT") && !n.contains("OVERLAY")) any = f.get(null);
            }
            return best != null ? best : any;
        } catch (Throwable e) { return null; }
    }
    private static boolean blitErr;
    public static void tex(GuiGraphicsExtractor c, Identifier id, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th) {
        if (!blitTried) findBlit();
        if (BLIT == null) {
            if (BLIT9 == null) return;
            try { BLIT9.invoke(c, id, x, y, x + w, y + h, u / tw, (u + rw) / tw, v / th, (v + rh) / th); }
            catch (Throwable e) { if (!blitErr) { blitErr = true; System.out.println("[Bonth] blit fallo: " + e); } }
            return;
        }
        try {
            Class<?>[] t = BLIT.getParameterTypes();
            if (t[4] == float.class) BLIT.invoke(c, PIPE, id, x, y, u, v, w, h, rw, rh, tw, th);
            else BLIT.invoke(c, PIPE, id, x, y, (int) u, (int) v, w, h, rw, rh, tw, th);
        } catch (Throwable e) { if (!blitErr) { blitErr = true; System.out.println("[Bonth] blit fallo: " + e); } }
    }

    public static void push(GuiGraphicsExtractor c, float x, float y, float scale) { var m = c.pose(); m.pushMatrix(); m.translate(x, y); m.scale(scale, scale); }
    public static void pop(GuiGraphicsExtractor c) { c.pose().popMatrix(); }
    /** Gira lo que se dibuje despues (entre push y pop), en grados. */
    public static void rotate(GuiGraphicsExtractor c, float deg) { c.pose().rotate((float) Math.toRadians(deg)); }
    public static void scissor(GuiGraphicsExtractor c, float ox, float oy, float sc, int x1, int y1, int x2, int y2) { c.enableScissor(x1, y1, x2, y2); }

    /** Particula del lado cliente (el nombre del metodo cambia entre versiones). */
    public static void particle(net.minecraft.client.multiplayer.ClientLevel w, net.minecraft.core.particles.ParticleOptions fx, double x, double y, double z, double vx, double vy, double vz) {
        if (!R26.invoke(w, "addParticle", fx, x, y, z, vx, vy, vz)) R26.invoke(w, "addParticleClient", fx, x, y, z, vx, vy, vz);
    }

    /** Copia la pose de una parte del modelo a otra. */
    public static void copy(net.minecraft.client.model.geom.ModelPart dst, net.minecraft.client.model.geom.ModelPart src) { dst.loadPose(src.storePose()); }

    /** Registra una imagen como textura dinamica (el constructor de DynamicTexture cambia entre versiones). */
    // Textura propia a partir de una imagen: DynamicTexture hasta 26.3; en 26.4 la clase cambio, asi que se busca sola
    // (cualquier textura concreta del juego que se pueda crear con una NativeImage y registrar en el TextureManager).
    private static Class<?> TEX_CLASS; private static boolean texSearched, texDiag;
    private static java.lang.reflect.Method REG;
    public static boolean registerImage(Identifier id, com.mojang.blaze3d.platform.NativeImage img) {
        Minecraft mc = Minecraft.getInstance();
        Object tm = mc.getTextureManager();
        if (REG == null) for (java.lang.reflect.Method m : tm.getClass().getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 2 && p[0] == Identifier.class && !p[1].isPrimitive() && m.getName().toLowerCase(java.util.Locale.ROOT).contains("register")) { REG = m; break; }
        }
        Class<?> base = REG != null ? REG.getParameterTypes()[1] : Object.class;
        Object tex = null;
        if (TEX_CLASS == null && !texSearched) {
            texSearched = true;
            Class<?> dt = null;
            try { dt = Class.forName("net.minecraft.client.renderer.texture.DynamicTexture"); } catch (Throwable e) { }
            // 26.4: DynamicTexture se elimino; ahora es TextureResources.from2dImage(Supplier<String>, NativeImage)
            Class<?> tr = null;
            try { tr = Class.forName("net.minecraft.client.renderer.texture.TextureResources"); } catch (Throwable e) { }
            if (dt != null && (tex = newTex(dt, id, img)) != null) TEX_CLASS = dt;
            else if (tr != null && (tex = newTex(tr, id, img)) != null) { TEX_CLASS = tr; System.out.println("[Bonth] textura dinamica: TextureResources"); }
            else for (String n : R26.classesNamed("Texture")) {
                try {
                    Class<?> c = Class.forName(n, false, Compat.class.getClassLoader());
                    if (c.isInterface() || java.lang.reflect.Modifier.isAbstract(c.getModifiers())) continue;
                    if ((tex = newTex(c, id, img)) != null) { TEX_CLASS = c; System.out.println("[Bonth] textura dinamica: " + n); break; }
                } catch (Throwable e) { }
            }
        } else if (TEX_CLASS != null) tex = newTex(TEX_CLASS, id, img);
        if (tex == null) { diagTex(tm, base); return false; }
        // 26.4: TextureManager.registerProvider(Identifier, TextureProvider): la textura se envuelve en ExternalTextureProvider(TextureResources)
        if (REG != null && !REG.getParameterTypes()[1].isInstance(tex)) {
            try {
                Class<?> ext = Class.forName("net.minecraft.client.renderer.texture.ExternalTextureProvider");
                for (java.lang.reflect.Constructor<?> k : ext.getConstructors()) {
                    Class<?>[] p = k.getParameterTypes();
                    if (p.length == 1 && p[0].isInstance(tex) && REG.getParameterTypes()[1].isAssignableFrom(ext)) { tex = k.newInstance(tex); break; }
                }
            } catch (Throwable e) { R26.miss("ExternalTextureProvider: " + e); }
        }
        if (REG == null || !REG.getParameterTypes()[1].isInstance(tex)) {
            for (java.lang.reflect.Method m : tm.getClass().getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 2 && p[0] == Identifier.class && p[1].isInstance(tex) && m.getName().toLowerCase(java.util.Locale.ROOT).contains("register")) { REG = m; break; }
            }
        }
        if (REG != null) { try { REG.invoke(tm, id, tex); return true; } catch (Throwable e) { R26.miss("TextureManager." + REG.getName() + ": " + e); } }
        for (String n : new String[] { "register", "registerAndLoad", "registerTexture", "put" }) if (R26.invoke(tm, n, id, tex)) return true;
        R26.miss("TextureManager.register");
        return false;
    }
    /** Crea la textura con el constructor (o metodo estatico) que reciba una NativeImage. */
    private static Object newTex(Class<?> c, Identifier id, com.mojang.blaze3d.platform.NativeImage img) {
        for (java.lang.reflect.Constructor<?> k : c.getConstructors()) {
            Object[] a = texArgs(k.getParameterTypes(), id, img);
            if (a != null) try { return k.newInstance(a); } catch (Throwable ignored) { }
        }
        for (java.lang.reflect.Method m : c.getMethods()) {
            if (!java.lang.reflect.Modifier.isStatic(m.getModifiers()) || !c.isAssignableFrom(m.getReturnType())) continue;
            Object[] a = texArgs(m.getParameterTypes(), id, img);
            if (a != null) try { return m.invoke(null, a); } catch (Throwable ignored) { }
        }
        return null;
    }
    private static Object[] texArgs(Class<?>[] p, Identifier id, com.mojang.blaze3d.platform.NativeImage img) {
        Object[] a = new Object[p.length]; boolean ok = false;
        for (int i = 0; i < p.length; i++) {
            if (p[i].isInstance(img)) { a[i] = img; ok = true; }
            else if (p[i] == java.util.function.Supplier.class) a[i] = (java.util.function.Supplier<String>) id::toString;
            else if (p[i] == String.class) a[i] = id.toString();
            else if (p[i] == Identifier.class) a[i] = id;
            else if (p[i] == boolean.class) a[i] = false;
            else return null;
        }
        return ok ? a : null;
    }
    /** Una sola vez: escribe en el registro que hay en esta version para crear texturas (para arreglarlo si no se encontro). */
    private static void diagTex(Object tm, Class<?> base) {
        if (texDiag) return; texDiag = true;
        StringBuilder sb = new StringBuilder("[Bonth] No pude crear texturas propias. Registro: " + REG + " | base: " + base);
        try { sb.append("\n  jar: ").append(Minecraft.class.getProtectionDomain().getCodeSource().getLocation()); } catch (Throwable e) { }
        for (java.lang.reflect.Method m : tm.getClass().getMethods()) if (m.getDeclaringClass() != Object.class && m.getParameterCount() >= 1 && m.getParameterCount() <= 3) sb.append("\n  TM: ").append(m);
        int n = 0;
        for (String c : R26.classesNamed("Texture")) {
            if (!(c.contains("client.renderer.texture") || c.contains("renderpearl") || c.contains("blaze3d"))) continue;
            try { Class<?> k = Class.forName(c, false, Compat.class.getClassLoader()); sb.append("\n  C: ").append(c).append(" ").append(java.util.Arrays.toString(k.getConstructors())); } catch (Throwable e) { sb.append("\n  C: ").append(c); }
            if (++n > 60) break;
        }
        System.out.println(sb);
    }

    /** Cambia la cuenta en uso (Minecraft.user es un campo final: se reemplaza por reflexion). */
    public static void setSession(String name, java.util.UUID id, String token) {
        try {
            Minecraft mc = Minecraft.getInstance();
            Class<?> uc = Class.forName("net.minecraft.client.User");
            Object user = null;
            for (java.lang.reflect.Constructor<?> k : uc.getConstructors()) {
                Class<?>[] p = k.getParameterTypes();
                if (p.length < 3 || p[0] != String.class || p[1] != java.util.UUID.class || p[2] != String.class) continue;
                Object[] a = new Object[p.length];
                a[0] = name; a[1] = id; a[2] = token;
                for (int i = 3; i < p.length; i++) a[i] = p[i] == java.util.Optional.class ? java.util.Optional.empty() : null;
                user = k.newInstance(a);
                break;
            }
            if (user == null) return;
            for (Class<?> c = mc.getClass(); c != null; c = c.getSuperclass()) {
                try { java.lang.reflect.Field f = c.getDeclaredField("user"); f.setAccessible(true); f.set(mc, user);
                    try { Accounts.refreshKeys(mc, user, token, Class.forName("net.minecraft.client.multiplayer.ProfileKeyPairManager"), mc.gameDirectory.toPath()); } catch (Throwable t) { }
                    return; } catch (NoSuchFieldException ignored) { }
            }
        } catch (Throwable t) { System.err.println("[Bonth] Could not switch account: " + t); }
    }

    /** Pone una fuente (recurso) a un estilo de texto; el tipo del parametro cambia entre versiones. */
    public static net.minecraft.network.chat.Style font(net.minecraft.network.chat.Style s, String fontId) {
        Identifier id = Identifier.tryParse(fontId);
        for (java.lang.reflect.Method m : net.minecraft.network.chat.Style.class.getMethods()) {
            if (!m.getName().equals("withFont") || m.getParameterCount() != 1) continue;
            Class<?> pt = m.getParameterTypes()[0];
            try {
                if (pt == Identifier.class) return (net.minecraft.network.chat.Style) m.invoke(s, id);
                for (Class<?> nested : new Class<?>[]{ Class.forName("net.minecraft.network.chat.FontDescription$Resource") }) {
                    if (pt.isAssignableFrom(nested)) return (net.minecraft.network.chat.Style) m.invoke(s, nested.getConstructor(Identifier.class).newInstance(id));
                }
            } catch (Throwable ignored) { }
        }
        return s;
    }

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
    private static final String[] ITEM_NAMES = { "item", "renderItem", "fakeItem", "renderFakeItem", "submitItem" };
    public static boolean item(GuiGraphicsExtractor c, ItemStack s, int x, int y) {
        for (String n : ITEM_NAMES) if (R26.invoke(c, n, s, x, y)) return true;
        return false;
    }
    public static void stackOverlay(GuiGraphicsExtractor c, net.minecraft.client.gui.Font f, ItemStack s, int x, int y) {
        if (R26.invoke(c, "itemDecorations", f, s, x, y)) return;
        R26.invoke(c, "renderItemDecorations", f, s, x, y);
    }

    public static KeyMapping key(String name, int code) { return new KeyMapping(name, code, Bonth26.category()); }
    public static boolean matches(KeyMapping k, int key, int scan) { Object e = keyEvent(key, scan); return e != null && Boolean.TRUE.equals(R26.call(k, "matches", e)); }
    /** KeyEvent(key, scan, mods) hasta 26.3; en 26.4 lleva ademas un boolean (repeticion). Se arma con el constructor que exista. */
    public static Object keyEvent(int key, int scan) {
        for (java.lang.reflect.Constructor<?> c : net.minecraft.client.input.KeyEvent.class.getConstructors()) {
            Class<?>[] t = c.getParameterTypes(); Object[] a = new Object[t.length]; int[] ints = { key, scan, 0 }; int i = 0; boolean ok = true;
            for (int j = 0; j < t.length; j++) {
                if (t[j] == int.class && i < 3) a[j] = ints[i++];
                else if (t[j] == boolean.class) a[j] = false;
                else { ok = false; break; }
            }
            if (!ok || i < 2) continue;
            try { return c.newInstance(a); } catch (Throwable e) { }
        }
        return null;
    }
    public static Object keyOf(int key, int scan) {
        for (java.lang.reflect.Method m : InputConstants.class.getMethods()) {
            if (!m.getName().equals("getKey") || !java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
            try {
                if (m.getParameterCount() == 2 && m.getParameterTypes()[0] == int.class) return m.invoke(null, key, scan);
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == net.minecraft.client.input.KeyEvent.class) { Object e = keyEvent(key, scan); if (e != null) return m.invoke(null, e); }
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
    public static final boolean TIME_OK = true, SHIELD_OK = false;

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
        if (cam == null) cam = R26.ofType(mc.gameRenderer, net.minecraft.client.Camera.class); // 26.4: otro nombre
        if (cam == null) cam = R26.ofType(mc, net.minecraft.client.Camera.class);
        return cam instanceof net.minecraft.client.Camera c ? c : null;
    }
    private static float num(Object o, float def) { return o instanceof Number n ? n.floatValue() : def; }
    public static float camYaw(net.minecraft.client.Camera c) { Object v = R26.call(c, "getYRot"); if (v == null) v = R26.call(c, "yRot"); return num(v, 0f); }
    public static float camPitch(net.minecraft.client.Camera c) { Object v = R26.call(c, "getXRot"); if (v == null) v = R26.call(c, "xRot"); return num(v, 0f); }

    public static String effectKey(net.minecraft.world.effect.MobEffectInstance e) {
        Object n = R26.call(e.getEffect(), "getRegisteredName");
        return n == null ? "minecraft:speed" : n.toString();
    }
    public static String effectName(net.minecraft.world.effect.MobEffectInstance e) { return V264.str(e.getEffect().value().getDisplayName()); }
    public static boolean effectIcon(net.minecraft.world.effect.MobEffectInstance e) {
        Object v = R26.call(e, "showIcon");
        if (v == null) v = R26.call(e, "isVisible");
        return !Boolean.FALSE.equals(v);
    }
    public static boolean cooling(net.minecraft.world.entity.player.Player p, net.minecraft.world.item.Item it) {
        Object cd = R26.call(p, "getCooldowns");
        Object r = R26.call(cd, "isOnCooldown", Draw.stack(it));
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
        return t == null ? "" : V264.str(t);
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
        // 26.1 cambio getDayTime por el sistema de relojes del mundo.
        for (String n : new String[]{"getOverworldClockTime", "getDefaultClockTime", "getDayTime"}) {
            Object v = R26.call(mc.level, n);
            if (v instanceof Number num) return num.longValue();
        }
        return 0L;
    }
}
