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
        FullbrightPack.register();
        Bonth.menuKey = menuKey = reg("Abrir menu", InputConstants.KEY_RSHIFT);
        Bonth.zoomKey = reg("Zoom", InputConstants.KEY_C);
        Bonth.lookKey = reg("Free look", InputConstants.KEY_V);
        Bonth.stopwatchKey = reg("Cronometro", InputConstants.UNKNOWN.getValue());
        Bonth.emoteKey = reg("Emotes", InputConstants.KEY_B);
        Bonth.wpMenuKey = reg("Waypoints (menu)", InputConstants.KEY_M);
        Bonth.wpAddKey = reg("Marcar waypoint (tecla 1)", InputConstants.UNKNOWN.getValue());
        Bonth.wpModKey = reg("Marcar waypoint (tecla 2)", InputConstants.UNKNOWN.getValue());
        Bonth.shotOpenKey = Capturas26.kOpen = reg("Captura: abrir", InputConstants.KEY_F6);
        Bonth.shotCopyKey = Capturas26.kCopy = reg("Captura: copiar", InputConstants.KEY_F7);
        Bonth.shotDelKey = Capturas26.kDel = reg("Captura: borrar", InputConstants.KEY_F8);
        Bonth.chatCopyKey = reg("Copiar chat", InputConstants.KEY_END);
        Bonth.mediaPlayKey = reg("Musica: pausar / seguir", InputConstants.UNKNOWN.getValue());
        Bonth.mediaNextKey = reg("Musica: siguiente", InputConstants.UNKNOWN.getValue());
        Bonth.mediaPrevKey = reg("Musica: anterior", InputConstants.UNKNOWN.getValue());
        Bonth.timeUpKey = reg("Time Changer: subir la hora", 262); // flecha derecha
        Bonth.timeDownKey = reg("Time Changer: bajar la hora", 263); // flecha izquierda
        System.err.println("[Bonth] Mod 26.x started");

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide() && player == Minecraft.getInstance().player) { Stats.combo++; Stats.reach = player.distanceTo(entity); Pvp.onAttack(entity); }
            return InteractionResult.PASS;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { Extras26.fovRestore(mc); Config.save(); MenuMusic.stop(); });
        Extras26.register();
        ClientTickEvents.START_CLIENT_TICK.register(FreeLook::beforeTick);
        ClientTickEvents.START_CLIENT_TICK.register(BoatEmote::preTick); // emote del bote: W/S lo conducen, A/D/espacio lo cancelan
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientTickEvents.END_CLIENT_TICK.register(FreeLook::afterTick);
        ClientTickEvents.END_CLIENT_TICK.register(BoatEmote::postTick);


        // Boton "Bonth Client" en el menu principal (arriba a la izquierda): abre el menu de mods.
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof net.minecraft.client.gui.screens.TitleScreen)) return;
            try {
                net.minecraft.client.gui.components.Button b = net.minecraft.client.gui.components.Button.builder(
                    net.minecraft.network.chat.Component.literal("Bonth Client"), btn -> open(client, new ModMenuScreen(screen))).bounds(6, 6, 110, 20).build();
                addWidget(screen, b);
            } catch (Throwable t) { System.err.println("[Bonth] main menu button: " + t); }
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("bonthclient", "hud"),
            V264.hud((g, delta) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) return;
                if (!logged) { logged = true; System.err.println("[Bonth] HUD 26.x active"); }
                try { Hud.render(g); } catch (Throwable t) { if (!failed) { failed = true; System.err.println("[Bonth] HUD: " + t); t.printStackTrace(); } }
            }));
    }
    private static boolean logged, failed;
    private static int layerTick, fileTick;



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
        try { Notify.tick(mc); } catch (Throwable t) { }
        try { Pvp.tick(mc); } catch (Throwable t) { }
        try { TimeChanger.tick(mc); } catch (Throwable t) { }
        if (mc.level != null && ++layerTick % 100 == 1) CosmeticsLayer.attach(mc);
        Fx.tick(mc); // ya llama a Emotes.tick
        Extras26.tick(mc);
        if ((++fileTick & 31) == 0) { Looks.reloadIfChanged(); Closet.reloadIfChanged(); } // archivos del launcher: cada ~1.6 s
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

        if (Module.FREELOOK.on() && !Servers.hypixel(mc) && pressed(Bonth.lookKey) && screen(mc) == null) FreeLook.start(mc);
        else if (!Emotes.active()) FreeLook.stop(mc);

        if (Module.SPRINT.on() && !Emotes.boatLocal()) { R26.call(R26.field(mc.options, "keySprint"), "setDown", true); sprinting = true; } // en el bote no se corre
        else if (sprinting) { R26.call(R26.field(mc.options, "keySprint"), "setDown", false); sprinting = false; }
        if (Module.SNEAK.on()) { R26.call(R26.field(mc.options, "keyShift"), "setDown", true); sneaking = true; }
        else if (sneaking) { R26.call(R26.field(mc.options, "keyShift"), "setDown", false); sneaking = false; }

        boolean brightWas = Bright.on;
        Bright.on = Module.FULLBRIGHT.on();
        // al prender / apagar el fullbright se reconstruyen los chunks (sombras de las caras y de las esquinas)
        if (brightWas != Bright.on && mc.levelRenderer != null) try { if (R26.call(mc.levelRenderer, "allChanged") == null) R26.call(mc.levelRenderer, "invalidateAll"); } catch (Throwable ignored) { } // el nombre cambia entre versiones 26.x
        FullbrightPack.tick(mc);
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
    // 26.2 movio screen/setScreen/hideGui a Gui y Hud; se resuelve por reflexion (con cache en R26) para compilar en 26.1 y 26.2+.
    private static Boolean guiHasScreen;
    static Object screen(Minecraft mc) {
        Object gui = R26.field(mc, "gui");
        if (gui != null) {
            Object r = R26.call(gui, "screen"); if (r != null) return r;
            Object f = R26.field(gui, "screen"); if (f != null) return f;
            if (guiHasScreen == null) guiHasScreen = hasMethod(gui, "screen");
            if (guiHasScreen) return null;
        }
        return R26.field(mc, "screen");
    }
    private static boolean hasMethod(Object o, String n) {
        for (java.lang.reflect.Method m : o.getClass().getMethods()) if (m.getName().equals(n)) return true;
        return false;
    }
    static void open(Minecraft mc, net.minecraft.client.gui.screens.Screen s) {
        try {
            Object gui = R26.field(mc, "gui");
            if (gui != null) for (java.lang.reflect.Method m : gui.getClass().getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(gui, s); return; }
            for (java.lang.reflect.Method m : Minecraft.class.getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(mc, s); return; }
        } catch (Throwable t) { System.err.println("[Bonth] setScreen: " + t); }
    }
}
