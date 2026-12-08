package bonth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Arranque de Bonth Client para Minecraft 26.x (nombres oficiales de Mojang). Misma interfaz y modulos que en 1.21.11. */
public class Bonth26 implements ClientModInitializer {
    public static KeyMapping menuKey;
    private static KeyMapping.Category cat;
    public static KeyMapping.Category category() {
        if (cat == null) cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bonthclient", "keys"));
        return cat;
    }

    /** Modulos por su id antiguo (lo usan Capturas26 y ChatCopy26). */
    public static boolean on(String id) {
        return switch (id) {
            case "screenshots" -> Module.SCREENSHOTS.on();
            case "chatcopy" -> Module.CHATCOPY.on();
            default -> false;
        };
    }

    private static KeyMapping reg(String name, int code) { return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, code, category())); }

    private boolean sprinting, sneaking, bright, shiftDown;
    private double lastX, lastZ;

    @Override
    public void onInitializeClient() {
        Config.load();
        Bonth.menuKey = menuKey = reg("Abrir menu", InputConstants.KEY_RSHIFT);
        Bonth.zoomKey = reg("Zoom", InputConstants.KEY_C);
        Bonth.lookKey = reg("Free look", InputConstants.KEY_V);
        Bonth.stopwatchKey = reg("Cronometro", -1);
        Bonth.emoteKey = reg("Emotes", InputConstants.KEY_B);
        Bonth.wpMenuKey = reg("Waypoints (menu)", InputConstants.KEY_M);
        Bonth.wpAddKey = reg("Marcar waypoint (tecla 1)", -1);
        Bonth.wpModKey = reg("Marcar waypoint (tecla 2)", -1);
        Bonth.shotOpenKey = Capturas26.kOpen = reg("Captura: abrir", InputConstants.KEY_F6);
        Bonth.shotCopyKey = Capturas26.kCopy = reg("Captura: copiar", InputConstants.KEY_F7);
        Bonth.shotDelKey = Capturas26.kDel = reg("Captura: borrar", InputConstants.KEY_F8);
        Bonth.chatCopyKey = reg("Copiar chat", InputConstants.KEY_END);
        System.err.println("[Bonth] Mod 26.x iniciado");

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide() && player == Minecraft.getInstance().player) { Stats.combo++; Stats.reach = player.distanceTo(entity); }
            return InteractionResult.PASS;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { Config.save(); MenuMusic.stop(); });
        ClientTickEvents.START_CLIENT_TICK.register(FreeLook::beforeTick);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientTickEvents.END_CLIENT_TICK.register(FreeLook::afterTick);
        // Cosmeticos de Bonth: capa de render que se agrega al jugador.
        try {
            net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
                if (entityType == net.minecraft.world.entity.EntityType.PLAYER) helper.register(newLayer(renderer));
            });
        } catch (Throwable t) { System.err.println("[Bonth] capa de cosmeticos: " + t); }

        // Boton "Bonth Client" en el menu principal (arriba a la izquierda): abre el menu de mods.
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof net.minecraft.client.gui.screens.TitleScreen)) return;
            try {
                net.minecraft.client.gui.components.Button b = net.minecraft.client.gui.components.Button.builder(
                    net.minecraft.network.chat.Component.literal("Bonth Client"), btn -> open(client, new ModMenuScreen(screen))).bounds(6, 6, 110, 20).build();
                addWidget(screen, b);
            } catch (Throwable t) { System.err.println("[Bonth] boton del menu principal: " + t); }
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("bonthclient", "hud"),
            (g, delta) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) return;
                if (!logged) { logged = true; System.err.println("[Bonth] HUD 26.x activo"); }
                try { Hud.render(g); } catch (Throwable t) { if (!failed) { failed = true; System.err.println("[Bonth] HUD: " + t); t.printStackTrace(); } }
            });
    }
    private static boolean logged, failed;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static net.minecraft.client.renderer.entity.layers.RenderLayer newLayer(Object renderer) {
        return new CosmeticsLayer((net.minecraft.client.renderer.entity.RenderLayerParent) renderer);
    }

    /** Screen.addRenderableWidget es protegido: se llama por reflexion. */
    private static void addWidget(net.minecraft.client.gui.screens.Screen screen, Object widget) throws Exception {
        for (Class<?> c = screen.getClass(); c != null; c = c.getSuperclass())
            for (java.lang.reflect.Method m : c.getDeclaredMethods())
                if (m.getName().equals("addRenderableWidget") && m.getParameterCount() == 1) { m.setAccessible(true); m.invoke(screen, widget); return; }
        throw new IllegalStateException("addRenderableWidget no encontrado");
    }

    private static boolean pressed(KeyMapping k) { return k != null && R26.down(k); }
    private static boolean unbound(KeyMapping k) { return k == null || Boolean.TRUE.equals(R26.call(k, "isUnbound")); }

    private void tick(Minecraft mc) {
        Config.syncLauncher();
        MenuMusic.tick(mc);
        try { Capturas26.tick(mc); } catch (Throwable t) { }
        Fx.tick(mc);
        Emotes.tick(mc);
        Looks.reloadIfChanged();
        Closet.reloadIfChanged();
        // Menu principal de Bonth en lugar del de Minecraft.
        if (!Bonth.titleFailed && screen(mc) instanceof net.minecraft.client.gui.screens.TitleScreen) open(mc, new BonthTitleScreen());
        boolean free = screen(mc) == null && mc.player != null;
        while (menuKey.consumeClick()) if (screen(mc) == null) open(mc, new HudEditorScreen());
        while (Bonth.chatCopyKey.consumeClick()) if (Module.CHATCOPY.on() && mc.player != null) open(mc, new ChatCopy26());
        while (Bonth.wpMenuKey.consumeClick()) if (free) open(mc, new WaypointScreen(null));
        // Marcar waypoint con 1 o 2 teclas: si la segunda esta asignada, hay que tener las dos pulsadas.
        boolean marked = false;
        while (Bonth.wpAddKey.consumeClick()) if (free && !marked && (unbound(Bonth.wpModKey) || pressed(Bonth.wpModKey))) { Waypoints.addHere(mc); marked = true; }
        while (Bonth.wpModKey.consumeClick()) if (free && !marked && !unbound(Bonth.wpAddKey) && pressed(Bonth.wpAddKey)) { Waypoints.addHere(mc); marked = true; }
        while (Bonth.stopwatchKey.consumeClick()) Stats.stopwatchPress();
        while (Bonth.emoteKey.consumeClick()) if (free) open(mc, new EmoteScreen());
        if (mc.player == null) { bright = false; Stats.joinedAt = 0; Stats.combo = 0; FreeLook.stop(mc); return; }
        if (Stats.joinedAt == 0) Stats.joinedAt = System.currentTimeMillis();
        Stats.speed = Math.hypot(mc.player.getX() - lastX, mc.player.getZ() - lastZ) * 20;
        lastX = mc.player.getX(); lastZ = mc.player.getZ();

        if (Module.FREELOOK.on() && pressed(Bonth.lookKey) && screen(mc) == null) FreeLook.start(mc);
        else if (!Emotes.active()) FreeLook.stop(mc);

        if (Module.SPRINT.on()) { R26.call(R26.field(mc.options, "keySprint"), "setDown", true); sprinting = true; }
        else if (sprinting) { R26.call(R26.field(mc.options, "keySprint"), "setDown", false); sprinting = false; }
        if (Module.SNEAK.on()) { R26.call(R26.field(mc.options, "keyShift"), "setDown", true); sneaking = true; }
        else if (sneaking) { R26.call(R26.field(mc.options, "keyShift"), "setDown", false); sneaking = false; }

        if (Module.FULLBRIGHT.on()) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
                bright = true;
            }
        } else if (bright) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            bright = false;
        }
    }

    // 26.2 movio screen/setScreen/hideGui a Gui y Hud; se resuelve por reflexion para compilar en 26.1 y 26.2+.
    private static Object field(Object o, String n) {
        try { for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) { try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { } } } catch (Throwable t) { }
        return null;
    }
    private static Object call(Object o, String n) {
        try { java.lang.reflect.Method m = o.getClass().getMethod(n); m.setAccessible(true); return m.invoke(o); } catch (Throwable t) { return null; }
    }
    static Object screen(Minecraft mc) {
        Object gui = field(mc, "gui");
        if (gui != null) { Object r = call(gui, "screen"); if (r != null) return r; Object f = field(gui, "screen"); if (f != null) return f; if (hasMethod(gui, "screen")) return null; }
        return field(mc, "screen");
    }
    private static boolean hasMethod(Object o, String n) {
        for (java.lang.reflect.Method m : o.getClass().getMethods()) if (m.getName().equals(n)) return true;
        return false;
    }
    static void open(Minecraft mc, net.minecraft.client.gui.screens.Screen s) {
        try {
            Object gui = field(mc, "gui");
            if (gui != null) for (java.lang.reflect.Method m : gui.getClass().getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(gui, s); return; }
            for (java.lang.reflect.Method m : Minecraft.class.getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(mc, s); return; }
        } catch (Throwable t) { System.err.println("[Bonth] setScreen: " + t); }
    }
}
