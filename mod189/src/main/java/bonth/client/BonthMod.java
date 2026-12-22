package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Bonth Client para Minecraft 1.8.9 (Forge). */
@Mod(modid = "bonthclient", name = "Bonth Client", version = "0.2.0", clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class BonthMod {
    public static KeyBinding timeUpKey, timeDownKey, mediaPlayKey, mediaNextKey, mediaPrevKey, menuKey, zoomKey, emoteKey, stopwatchKey, lookKey, wpMenuKey, wpAddKey, wpModKey, shotOpenKey, shotCopyKey, shotDelKey, chatCopyKey;

    private static boolean readySaid;
    private boolean shiftDown, sprinting, sneaking, boxes, bright, zooming;
    private float savedGamma = -1;
    private int savedAo = -1;
    private double lastX, lastZ;
    private int lastHurt; private float lastHp;

    /** Teclas que aparecen como opcion dentro de un mod. */
    public static KeyBinding binding(String id) {
        if ("zoom".equals(id)) return zoomKey;
        if ("stopwatch".equals(id)) return stopwatchKey;
        if ("look".equals(id)) return lookKey;
        if ("wpmenu".equals(id)) return wpMenuKey;
        if ("wpadd".equals(id)) return wpAddKey;
        if ("wpmod".equals(id)) return wpModKey;
        if ("shotopen".equals(id)) return shotOpenKey;
        if ("shotcopy".equals(id)) return shotCopyKey;
        if ("shotdel".equals(id)) return shotDelKey;
        if ("chatcopy".equals(id)) return chatCopyKey;
        if ("mplay".equals(id)) return mediaPlayKey;
        if ("mnext".equals(id)) return mediaNextKey;
        if ("mprev".equals(id)) return mediaPrevKey;
        if ("tinc".equals(id)) return timeUpKey;
        if ("tdec".equals(id)) return timeDownKey;
        return null;
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Config.load();
        MenuMusic.start(); // suena ya en la pantalla de carga
        Looks.loadMine();
        menuKey = new KeyBinding("Bonth: menu / editar HUD", Keyboard.KEY_RSHIFT, "Bonth Client");
        zoomKey = new KeyBinding("Bonth: zoom", Keyboard.KEY_C, "Bonth Client");
        emoteKey = new KeyBinding("Bonth: emotes", Keyboard.KEY_B, "Bonth Client");
        stopwatchKey = new KeyBinding("Bonth: cronometro", Keyboard.KEY_NONE, "Bonth Client");
        ClientRegistry.registerKeyBinding(menuKey);
        ClientRegistry.registerKeyBinding(zoomKey);
        ClientRegistry.registerKeyBinding(emoteKey);
        ClientRegistry.registerKeyBinding(stopwatchKey);
        lookKey = new KeyBinding("Bonth: free look", Keyboard.KEY_V, "Bonth Client");
        wpMenuKey = new KeyBinding("Bonth: waypoints (menu)", Keyboard.KEY_M, "Bonth Client");
        wpAddKey = new KeyBinding("Bonth: marcar waypoint (tecla 1)", Keyboard.KEY_NONE, "Bonth Client");
        wpModKey = new KeyBinding("Bonth: marcar waypoint (tecla 2)", Keyboard.KEY_NONE, "Bonth Client");
        shotOpenKey = new KeyBinding("Bonth: captura abrir", Keyboard.KEY_F6, "Bonth Client");
        shotCopyKey = new KeyBinding("Bonth: captura copiar", Keyboard.KEY_F7, "Bonth Client");
        shotDelKey = new KeyBinding("Bonth: captura borrar", Keyboard.KEY_F8, "Bonth Client");
        chatCopyKey = new KeyBinding("Bonth: copiar chat", Keyboard.KEY_END, "Bonth Client");
        mediaPlayKey = new KeyBinding("Bonth: musica pausar / seguir", Keyboard.KEY_NONE, "Bonth Client");
        mediaNextKey = new KeyBinding("Bonth: musica siguiente", Keyboard.KEY_NONE, "Bonth Client");
        mediaPrevKey = new KeyBinding("Bonth: musica anterior", Keyboard.KEY_NONE, "Bonth Client");
        timeUpKey = new KeyBinding("Bonth: Time Changer subir la hora", Keyboard.KEY_RIGHT, "Bonth Client");
        timeDownKey = new KeyBinding("Bonth: Time Changer bajar la hora", Keyboard.KEY_LEFT, "Bonth Client");
        for (KeyBinding k : new KeyBinding[]{lookKey, wpMenuKey, wpAddKey, wpModKey, shotOpenKey, shotCopyKey, shotDelKey, chatCopyKey, mediaPlayKey, mediaNextKey, mediaPrevKey, timeUpKey, timeDownKey}) ClientRegistry.registerKeyBinding(k);
        RenderingRegistry.registerEntityRenderingHandler(EntityItem.class, new IRenderFactory<EntityItem>() {
            @Override public Render<? super EntityItem> createRenderFor(RenderManager rm) { return new ItemPhysics(rm); }
        });
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        MinecraftForge.EVENT_BUS.register(this);
        System.out.println("[Bonth] Bonth Client 1.8.9 cargado");
    }

    /** Avisos de mensajes tambien en los menus (sin mundo). */
    @SubscribeEvent
    public void onScreenDrawn(GuiScreenEvent.DrawScreenEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) Notify.render(new ScaledResolution(mc));
    }

    /** Hit Sound: con el sonido propio encendido, no suenan los golpes de Minecraft (el quejido del que golpeaste). */
    @SubscribeEvent
    public void onSound(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
        try { if (e.sound != null && Pvp.muteHit(e.name, e.sound.getXPosF(), e.sound.getYPosF(), e.sound.getZPosF())) e.result = null; } catch (Throwable ignored) { }
    }

    /** Si algo (OptiFine, otro mod) dibuja a un jugador con el render de Minecraft, se dibuja con el de Bonth:
     *  sin esto no se ven los emotes (ni el bote) ni los cosmeticos en la 1.8.9. */
    private static boolean redirecting;
    @SubscribeEvent
    public void onRenderPlayer(net.minecraftforge.client.event.RenderPlayerEvent.Pre e) {
        if (redirecting || e.renderer instanceof BonthPlayerRenderer || !(e.entityPlayer instanceof net.minecraft.client.entity.AbstractClientPlayer)) return;
        BonthPlayerRenderer r = BonthPlayerRenderer.forPlayer((net.minecraft.client.entity.AbstractClientPlayer) e.entityPlayer);
        if (r == null) return;
        e.setCanceled(true);
        redirecting = true;
        try {
            net.minecraft.entity.player.EntityPlayer p = e.entityPlayer;
            float pt = e.partialRenderTick, yaw = p.prevRotationYaw + (p.rotationYaw - p.prevRotationYaw) * pt;
            r.doRender((net.minecraft.client.entity.AbstractClientPlayer) p, e.x, e.y, e.z, yaw, pt);
        } catch (Throwable t) { BonthPlayerRenderer.fail(t); }
        finally { redirecting = false; }
    }

    /** El menu principal de Minecraft/Forge se cambia por el de Bonth. */
    @SubscribeEvent
    public void onGui(GuiOpenEvent e) {
        if (e.gui instanceof GuiMainMenu && !BonthTitleScreen.failed) e.gui = new BonthTitleScreen();
        // resource packs como en Lunar (sin la tierra de fondo)
        if (e.gui instanceof net.minecraft.client.gui.GuiScreenResourcePacks && !(e.gui instanceof PacksScreen)) e.gui = PacksScreen.wrap((net.minecraft.client.gui.GuiScreenResourcePacks) e.gui);
        if (!readySaid && (e.gui instanceof BonthTitleScreen || e.gui instanceof GuiMainMenu)) { readySaid = true; System.out.println("[Bonth] ready"); BonthPlayerRenderer.ensure(Minecraft.getMinecraft().getRenderManager()); }
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        BonthPlayerRenderer.install(mc.getRenderManager());
        // El zoom de OptiFine usa la misma tecla: se le quita para que no se sumen los dos.
        boolean changed = false;
        for (KeyBinding k : mc.gameSettings.keyBindings) {
            if (k != zoomKey && "of.key.zoom".equals(k.getKeyDescription()) && k.getKeyCode() == zoomKey.getKeyCode()) { k.setKeyCode(Keyboard.KEY_NONE); changed = true; }
        }
        if (changed) { KeyBinding.resetKeyBindingArrayAndHash(); mc.gameSettings.saveOptions(); }
        if (!Module.FULLBRIGHT.on() && mc.gameSettings.gammaSetting > 1.5f) mc.gameSettings.gammaSetting = 1.0f;
        title();
    }

    /** La ventana del juego dice Bonth Client (como en las otras versiones). */
    private static void title() {
        try { if (!org.lwjgl.opengl.Display.getTitle().contains("Bonth")) org.lwjgl.opengl.Display.setTitle("Bonth Client - Minecraft 1.8.9"); } catch (Throwable ignored) { }
    }

    /** "Abrir carpeta de resource packs": en Windows Minecraft 1.8.9 arma mal la ruta ("\C:\...") y Windows dice que no existe.
     *  Se abre la carpeta directamente con el explorador. */
    @SubscribeEvent
    public void onGuiAction(net.minecraftforge.client.event.GuiScreenEvent.ActionPerformedEvent.Pre e) {
        if (!(e.gui instanceof net.minecraft.client.gui.GuiScreenResourcePacks) || e.button == null || e.button.id != 2) return;
        try {
            java.io.File dir = Minecraft.getMinecraft().getResourcePackRepository().getDirResourcepacks();
            if (!dir.exists()) dir.mkdirs();
            if (System.getProperty("os.name", "").toLowerCase().contains("win")) new ProcessBuilder("explorer.exe", dir.getAbsolutePath()).start();
            else java.awt.Desktop.getDesktop().open(dir);
            e.setCanceled(true);
        } catch (Throwable t) { System.err.println("[Bonth] open packs folder: " + t); }
    }

    private static int titleTick;
    // ---------------- Ticks ----------------
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase == TickEvent.Phase.START) { FreeLook.beforeTick(mc); BoatEmote.preTick(mc); return; } // emote del bote: W/S lo conducen, A/D/espacio lo cancelan
        FreeLook.afterTick(mc);
        BoatEmote.postTick(mc);
        BonthTab.install(mc);
        BonthChat.install(mc);
        if ((++titleTick & 127) == 0) title();
        if (mc.theWorld != null && mc.theWorld.getTotalWorldTime() % 20 == 0) BonthPlayerRenderer.ensure(mc.getRenderManager());
        Notify.tick(mc);
        try { Pvp.tick(mc); } catch (Throwable t) { }
        try { TimeChanger.tick(mc); } catch (Throwable t) { }
        MenuMusic.tick(mc);
        try { Cloud.tick(mc); } catch (Throwable t) { }
        Fx.tick(mc);
        Emotes.tick(mc);

        // Shift derecho: editor de HUD en el juego y menu de mods en el menu principal
        int code = menuKey.getKeyCode();
        boolean shift = code > 0 && Keyboard.isKeyDown(code);
        if (shift && !shiftDown) {
            if (mc.currentScreen == null && mc.thePlayer != null) mc.displayGuiScreen(new HudEditorScreen());
            else if (mc.currentScreen instanceof GuiMainMenu || mc.currentScreen instanceof BonthTitleScreen) mc.displayGuiScreen(new ModMenuScreen(mc.currentScreen));
        }
        shiftDown = shift;
        while (menuKey.isPressed()) { }
        while (emoteKey.isPressed()) if (mc.currentScreen == null && mc.thePlayer != null) mc.displayGuiScreen(new EmoteScreen());
        while (stopwatchKey.isPressed()) Stats.stopwatchPress();
        Capturas.tick(mc);
        boolean wp = mc.currentScreen == null && mc.thePlayer != null, marked = false;
        while (wpMenuKey.isPressed()) if (wp) mc.displayGuiScreen(new WaypointScreen(null));
        while (wpAddKey.isPressed()) if (wp && !marked && (wpModKey.getKeyCode() == 0 || wpModKey.isKeyDown())) { Waypoints.addHere(mc); marked = true; }
        while (wpModKey.isPressed()) if (wp && !marked && wpAddKey.getKeyCode() != 0 && wpAddKey.isKeyDown()) { Waypoints.addHere(mc); marked = true; }
        if (Module.FREELOOK.on() && !Servers.hypixel(mc) && lookKey.getKeyCode() != 0 && lookKey.isKeyDown() && mc.currentScreen == null && mc.thePlayer != null) FreeLook.start(mc);
        else if (FreeLook.active) FreeLook.stop(mc);

        if (mc.thePlayer == null) {
            bright = false; Stats.joinedAt = 0; Stats.combo = 0;
            if (savedGamma >= 0) { mc.gameSettings.gammaSetting = savedGamma; savedGamma = -1; }
            return;
        }
        if (Stats.joinedAt == 0) Stats.joinedAt = System.currentTimeMillis();
        Stats.speed = Math.hypot(mc.thePlayer.posX - lastX, mc.thePlayer.posZ - lastZ) * 20;
        lastX = mc.thePlayer.posX; lastZ = mc.thePlayer.posZ;
        float hp = mc.thePlayer.getHealth() + mc.thePlayer.getAbsorptionAmount();
        if (mc.thePlayer.hurtTime > lastHurt || (lastHp > 0 && hp < lastHp - 0.01f)) Stats.combo = 0;
        lastHurt = mc.thePlayer.hurtTime; lastHp = hp;

        if (Module.SPRINT.on() && !Emotes.boatLocal()) { KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true); sprinting = true; } // en el bote no se corre
        else if (sprinting) { KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false); sprinting = false; }
        if (Module.SNEAK.on()) { KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true); sneaking = true; }
        else if (sneaking) { KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false); sneaking = false; }

        // Fullbright con el brillo (gamma), y se devuelve el tuyo al apagarlo
        if (Module.FULLBRIGHT.on()) {
            if (savedGamma < 0) savedGamma = Math.min(1f, mc.gameSettings.gammaSetting);
            mc.gameSettings.gammaSetting = 100000f; // al maximo: hasta lo mas oscuro queda iluminado
            // sin sombras en las esquinas (iluminacion suave): todo parejo; se reconstruyen los chunks una vez
            if (savedAo < 0) { savedAo = mc.gameSettings.ambientOcclusion; if (savedAo != 0) { mc.gameSettings.ambientOcclusion = 0; if (mc.renderGlobal != null) mc.renderGlobal.loadRenderers(); } }
        } else if (savedGamma >= 0) {
            mc.gameSettings.gammaSetting = savedGamma; savedGamma = -1;
            if (savedAo > 0) { mc.gameSettings.ambientOcclusion = savedAo; if (mc.renderGlobal != null) mc.renderGlobal.loadRenderers(); }
            savedAo = -1;
        }

        // la hitbox ahora la dibuja Hitboxes (con color); si la oficial quedo prendida por la version anterior, se apaga una vez
        if (boxes) { boxes = false; mc.getRenderManager().setDebugBoundingBox(false); }

        if (mc.theWorld != null && Module.WEATHER.on()) {
            int type = (int) Module.WEATHER.num("type");
            mc.theWorld.setRainStrength(type >= 1 ? 1f : 0f);
            mc.theWorld.setThunderStrength(type >= 2 ? 1f : 0f);
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        CosmeticsRender.frame++;
        Minecraft mc = Minecraft.getMinecraft();
        if (Module.HURTCAM.on() && mc.thePlayer != null) mc.thePlayer.hurtTime = 0;
        try { TimeChanger.apply(mc); } catch (Throwable t) { }
        if (mc.theWorld != null) FrameLimit.frame();
    }

    // ---------------- HUD ----------------
    /** GUI Scale: la barra de items mas grande o chica, crece desde el centro de abajo de la pantalla. */
    private boolean hotbarPushed;
    @SubscribeEvent
    public void onHotbarPre(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.HOTBAR) return;
        float s = Pvp.hotbarScale();
        if (Math.abs(s - 1f) < 0.01f) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(e.resolution.getScaledWidth() / 2f * (1 - s), e.resolution.getScaledHeight() * (1 - s), 0f);
        GlStateManager.scale(s, s, 1f);
        hotbarPushed = true;
    }
    @SubscribeEvent
    public void onHotbarPost(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.HOTBAR || !hotbarPushed) return;
        GlStateManager.popMatrix();
        hotbarPushed = false;
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS || !Module.CROSSHAIR.on()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.thirdPersonView != 0) return;
        e.setCanceled(true);
        ScaledResolution sr = e.resolution;
        Crosshair.draw(sr.getScaledWidth() / 2, sr.getScaledHeight() / 2, Crosshair.current(true));
        GlStateManager.color(1f, 1f, 1f, 1f);
        mc.getTextureManager().bindTexture(net.minecraft.client.gui.Gui.icons);
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Hud.render(e.resolution);
        Capturas.render(e.resolution);
        Notify.render(e.resolution);
    }

    @SubscribeEvent
    public void onWorldLast(RenderWorldLastEvent e) { Pvp.renderWorld(e.partialTicks); Hitboxes.render(e.partialTicks); HitRange.render(e.partialTicks); Waypoints.render(e.partialTicks); try { BoatEmote.renderFirstPerson(e.partialTicks); } catch (Throwable ignored) { } }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean pressed = Module.ZOOM.on() && mc.currentScreen == null && zoomKey.getKeyCode() != 0 && zoomKey.isKeyDown();
        e.setFOV(Pvp.fovBase(e.getFOV()));
        double f = Zoom.factor(pressed);
        if (f > 1.0001) e.setFOV((float) (e.getFOV() / f));
        // al hacer zoom la camara se mueve mas suave, como en Lunar
        if (pressed != zooming) { zooming = pressed; mc.gameSettings.smoothCamera = pressed; }
    }

    /** FOV Changer: el FOV solo cambia lo que elegiste al correr, volar o con Speed. */
    @SubscribeEvent
    public void onFovUpdate(net.minecraftforge.client.event.FOVUpdateEvent e) { if (Module.FOVMOD.on()) e.newfov = Pvp.fovMult(e.entity); }

    /** Block Overlay: el contorno del bloque que miras, del color que elijas y con o sin relleno. */
    @SubscribeEvent
    public void onBlockHighlight(net.minecraftforge.client.event.DrawBlockHighlightEvent e) {
        try { if (Pvp.blockOverlay(e.player, e.target, e.partialTicks)) e.setCanceled(true); } catch (Throwable t) { }
    }

    /** Fog Changer: quita o baja la niebla. */
    @SubscribeEvent
    public void onFog(EntityViewRenderEvent.FogDensity e) {
        if (!Module.FOG.on()) return;
        e.density = (float) (Module.FOG.num("amount") / 100.0 * 0.04);
        e.setCanceled(true);
    }

    // ---------------- Entrada / combate / chat ----------------
    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (e.buttonstate && (e.button == 0 || e.button == 1)) Hud.click(e.button);
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.entityPlayer != mc.thePlayer || e.target == null) return;
        Stats.combo++;
        Pvp.onAttack(e.target);
        Stats.reach = mc.objectMouseOver != null && mc.objectMouseOver.hitVec != null
            ? mc.thePlayer.getPositionEyes(1f).distanceTo(mc.objectMouseOver.hitVec)
            : mc.thePlayer.getDistanceToEntity(e.target);
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent e) {
        if (e.message != null && e.type != 2) { Capturas.addChat(e.message.getUnformattedText()); Pvp.onChat(e.message.getUnformattedText()); }
        if (!Module.NICKHIDER.on() || e.message == null) return;
        String me = Badge.self();
        if (me.isEmpty()) return;
        String raw = e.message.getFormattedText();
        if (raw.contains(me)) e.message = new ChatComponentText(Badge.hide(raw));
    }
}
