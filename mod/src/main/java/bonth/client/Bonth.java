package bonth.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class Bonth implements ClientModInitializer {
    public static final String NAME = "Bonth Client";
    /** Si el menu de Bonth falla al dibujarse, se vuelve al menu de Minecraft en vez de dejar la pantalla en negro. */
    public static volatile boolean titleFailed, splashFailed;
    public static KeyBinding timeUpKey, timeDownKey, mediaPlayKey, mediaNextKey, mediaPrevKey, shotOpenKey, shotCopyKey, shotDelKey, chatCopyKey, menuKey, zoomKey, lookKey, stopwatchKey, emoteKey, wpMenuKey, wpAddKey, wpModKey;
    private boolean sprinting, sneaking, bright, boxes, shiftDown;
    private int lastHurt;
    private float lastHp;
    private double lastX, lastZ;

    private static Boolean packOn;

    @Override
    public void onInitializeClient() {
        Config.load();
        Compat.registerFullbrightPack();
        menuKey = KeyBindingHelper.registerKeyBinding(Compat.key("Abrir menu", GLFW.GLFW_KEY_RIGHT_SHIFT));
        zoomKey = KeyBindingHelper.registerKeyBinding(Compat.key("Zoom", GLFW.GLFW_KEY_C));
        lookKey = KeyBindingHelper.registerKeyBinding(Compat.key("Free look", GLFW.GLFW_KEY_V));
        stopwatchKey = KeyBindingHelper.registerKeyBinding(Compat.key("Cronometro", GLFW.GLFW_KEY_UNKNOWN));
        emoteKey = KeyBindingHelper.registerKeyBinding(Compat.key("Emotes", GLFW.GLFW_KEY_B));
        wpMenuKey = KeyBindingHelper.registerKeyBinding(Compat.key("Waypoints (menu)", GLFW.GLFW_KEY_M));
        wpAddKey = KeyBindingHelper.registerKeyBinding(Compat.key("Marcar waypoint (tecla 1)", GLFW.GLFW_KEY_UNKNOWN));
        wpModKey = KeyBindingHelper.registerKeyBinding(Compat.key("Marcar waypoint (tecla 2)", GLFW.GLFW_KEY_UNKNOWN));
        shotOpenKey = KeyBindingHelper.registerKeyBinding(Compat.key("Captura: abrir", GLFW.GLFW_KEY_F6));
        shotCopyKey = KeyBindingHelper.registerKeyBinding(Compat.key("Captura: copiar", GLFW.GLFW_KEY_F7));
        shotDelKey = KeyBindingHelper.registerKeyBinding(Compat.key("Captura: borrar", GLFW.GLFW_KEY_F8));
        chatCopyKey = KeyBindingHelper.registerKeyBinding(Compat.key("Copiar chat", GLFW.GLFW_KEY_END));
        mediaPlayKey = KeyBindingHelper.registerKeyBinding(Compat.key("Musica: pausar / seguir", GLFW.GLFW_KEY_UNKNOWN));
        mediaNextKey = KeyBindingHelper.registerKeyBinding(Compat.key("Musica: siguiente", GLFW.GLFW_KEY_UNKNOWN));
        mediaPrevKey = KeyBindingHelper.registerKeyBinding(Compat.key("Musica: anterior", GLFW.GLFW_KEY_UNKNOWN));
        timeUpKey = KeyBindingHelper.registerKeyBinding(Compat.key("Time Changer: subir la hora", GLFW.GLFW_KEY_RIGHT));
        timeDownKey = KeyBindingHelper.registerKeyBinding(Compat.key("Time Changer: bajar la hora", GLFW.GLFW_KEY_LEFT));
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) { Capturas.addChat(message.getString()); Pvp.onChat(message.getString()); } });
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, ts) -> { Capturas.addChat(message.getString()); Pvp.onChat(message.getString()); });
        Looks.loadMine();
        Compat.registerCosmetics();
        Badge.load();
        Accounts.load();

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player) { Stats.combo++; Stats.reach = player.distanceTo(entity); Pvp.onAttack(entity); }
            return ActionResult.PASS;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { Config.save(); MenuMusic.stop(); });
        Compat.registerHud();
        // Segundo camino por si el gancho de MinecraftClient no aplica en alguna version: al abrir el menu de Minecraft se cambia por el de Bonth.
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screen.TitleScreen && !titleFailed) client.execute(() -> { if (client.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen) client.setScreen(new BonthTitleScreen()); });
        });
        ClientTickEvents.START_CLIENT_TICK.register(FreeLook::beforeTick);
        ClientTickEvents.START_CLIENT_TICK.register(BoatEmote::preTick); // emote del bote: W/S lo conducen, A/D/espacio lo cancelan
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientTickEvents.END_CLIENT_TICK.register(FreeLook::afterTick);
        ClientTickEvents.END_CLIENT_TICK.register(BoatEmote::postTick);
    }

    /** La tecla de cada opcion de tipo tecla de los mods (ver Module.Opt.key). */
    public static KeyBinding binding(String id) {
        return switch (id) {
            case "zoom" -> zoomKey;
            case "look" -> lookKey;
            case "stopwatch" -> stopwatchKey;
            case "wpmenu" -> wpMenuKey;
            case "wpadd" -> wpAddKey;
            case "wpmod" -> wpModKey;
            case "shotopen" -> shotOpenKey;
            case "shotcopy" -> shotCopyKey;
            case "shotdel" -> shotDelKey;
            case "chatcopy" -> chatCopyKey;
            case "mplay" -> mediaPlayKey;
            case "mnext" -> mediaNextKey;
            case "mprev" -> mediaPrevKey;
            case "tinc" -> timeUpKey;
            case "tdec" -> timeDownKey;
            default -> null;
        };
    }

    /** El titulo de la ventana del juego dice Bonth Client. */
    public static String windowTitle(String original) {
        if (original == null) return NAME;
        return original.contains(NAME) ? original : original.replaceFirst("^Minecraft\\*?", "Minecraft") + " - " + NAME;
    }

    private static int diagTick, flTick, fileTick;

    private static boolean maximized;

    private void tick(MinecraftClient mc) {
        if (!maximized && mc.getWindow() != null) { // al abrir el juego la ventana se maximiza (con su barra de arriba, no pantalla completa)
            maximized = true;
            try {
                long w = GLFW.glfwGetCurrentContext();
                if (w != 0L && GLFW.glfwGetWindowAttrib(w, GLFW.GLFW_MAXIMIZED) == 0 && GLFW.glfwGetWindowMonitor(w) == 0L) GLFW.glfwMaximizeWindow(w);
            } catch (Throwable ignored) {}
        }
        Config.syncLauncher();
        MenuMusic.tick(mc);
        Fx.tick(mc); // ya llama a Emotes.tick (antes se llamaba dos veces por tick)
        boolean files = (++fileTick & 31) == 0; // los archivos del launcher se miran cada ~1.6 s, no en cada tick
        if (files) Looks.reloadIfChanged();
        if (mc.player != null && ++diagTick % 600 == 1) System.out.println("[Bonth] diag: look cubos=" + Looks.mine.cubeCount + " emotes=" + Looks.mine.emotes.size() + " dibujados=" + CosmeticsRender.drawn + " emotesAplicados=" + Emotes.applied + " freelook=" + FreeLook.swaps + " prevOk=" + FreeLook.prevOk + " nombre=" + Looks.myName);
        if (files) Closet.reloadIfChanged();
        while (emoteKey.wasPressed()) if (mc.currentScreen == null && mc.player != null) mc.setScreen(new EmoteScreen());
        while (menuKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new HudEditorScreen());
        boolean wp = mc.currentScreen == null && mc.player != null;
        while (wpMenuKey.wasPressed()) if (wp) mc.setScreen(new WaypointScreen(null));
        // Marcar waypoint con 1 o 2 teclas: si la segunda esta asignada, hay que tener las dos pulsadas.
        boolean marked = false;
        while (wpAddKey.wasPressed()) if (wp && !marked && (wpModKey.isUnbound() || wpModKey.isPressed())) { Waypoints.addHere(mc); marked = true; }
        while (wpModKey.wasPressed()) if (wp && !marked && !wpAddKey.isUnbound() && wpAddKey.isPressed()) { Waypoints.addHere(mc); marked = true; }
        // Shift derecho tambien se lee directo del teclado (GLFW): funciona aunque otro mod o el control de teclas lo tape, y en el menu principal.
        boolean shift = org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (shift && !shiftDown) {
            if (mc.currentScreen == null) mc.setScreen(new HudEditorScreen());
            else if (mc.currentScreen instanceof BonthTitleScreen) mc.setScreen(new ModMenuScreen(mc.currentScreen));
        }
        shiftDown = shift;
        while (stopwatchKey.wasPressed()) Stats.stopwatchPress();
        Capturas.tick(mc);
        Notify.tick(mc);
        Pvp.tick(mc);
        TimeChanger.tick(mc);
        if (mc.player == null) { bright = false; Stats.joinedAt = 0; Stats.combo = 0; FreeLook.stop(mc); return; }
        if (Stats.joinedAt == 0) Stats.joinedAt = System.currentTimeMillis();
        Stats.speed = Math.hypot(mc.player.getX() - lastX, mc.player.getZ() - lastZ) * 20;
        lastX = mc.player.getX(); lastZ = mc.player.getZ();
        // Recibir un golpe corta el combo: sube hurtTime (aunque no haya llegado a 0) o baja la vida.
        float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        if (mc.player.hurtTime > lastHurt || (lastHp > 0 && hp < lastHp - 0.01f)) Stats.combo = 0;
        lastHurt = mc.player.hurtTime; lastHp = hp;
        if (boxes) { Compat.hitboxes(mc, false); boxes = false; }
        if (Module.FREELOOK.on() && !Servers.hypixel(mc) && lookKey.isPressed() && mc.currentScreen == null) FreeLook.start(mc);
        else if (!Emotes.active()) FreeLook.stop(mc);

        if (Module.SPRINT.on() && !Emotes.boatLocal()) { mc.options.sprintKey.setPressed(true); sprinting = true; } // en el bote no se corre
        else if (sprinting) { mc.options.sprintKey.setPressed(false); sprinting = false; }

        if (Module.SNEAK.on()) { mc.options.sneakKey.setPressed(true); sneaking = true; }
        else if (sneaking) { mc.options.sneakKey.setPressed(false); sneaking = false; }

        boolean brightWas = Bright.on;
        Bright.on = Module.FULLBRIGHT.on();
        // al prender / apagar el fullbright se reconstruyen los chunks (sombras de las caras y de las esquinas)
        if (brightWas != Bright.on && mc.worldRenderer != null) try { mc.worldRenderer.reload(); } catch (Throwable ignored) { }
        // 1.21.2+: el paquete de luz blanca va con el modulo (se revisa con el juego ya cargado)
        if ((packOn == null || packOn != Bright.on) && mc.getOverlay() == null) { packOn = Bright.on; Compat.fullbrightPack(mc, Bright.on); }
        if (Module.FULLBRIGHT.on()) {
            if (!mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
                bright = true;
            }
        } else if (bright) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            bright = false;
        }

        if (mc.world != null) {
            if (Module.WEATHER.on()) {
                int type = (int) Module.WEATHER.num("type");
                mc.world.setRainGradient(type >= 1 ? 1f : 0f);
                mc.world.setThunderGradient(type >= 2 ? 1f : 0f);
            }
        }
    }
}
