package bonth.client;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.server.S03PacketTimeUpdate;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import java.lang.reflect.Method;
import java.util.Locale;

/** Mods de PvP para 1.8.9: FOV Changer, particulas, hit sound, Auto GG, TPS, TNT Timer, Block Overlay, Motion Blur y la animacion de 1.7. */
public final class Pvp {
    private Pvp() {}

    // ---------- FOV Changer ----------
    /** Base del FOV: la tuya del juego o la propia del mod. */
    public static float fovBase(float current) { return current; }
    /** FOV exacto que elegiste (volando > Speed > corriendo > normal), como multiplicador del FOV de Minecraft: el juego lo suaviza solo. */
    public static float fovMult(net.minecraft.entity.player.EntityPlayer p) {
        float game = Minecraft.getMinecraft().gameSettings.fovSetting;
        net.minecraft.potion.PotionEffect sp = p.getActivePotionEffect(net.minecraft.potion.Potion.moveSpeed);
        double want;
        if (p.capabilities.isFlying) want = Module.FOVMOD.num("ffly");
        else if (sp != null) want = Module.FOVMOD.num(sp.getAmplifier() >= 1 ? "fspeed2" : "fspeed1");
        else if (p.isSprinting()) want = Module.FOVMOD.num("fsprint");
        else want = Module.FOVMOD.num("fov");
        return game > 1 ? (float) (want / game) : 1f;
    }

    // ---------- Botones de las opciones de los mods ----------
    public static void action(Module m, String key) {
        Minecraft mc = Minecraft.getMinecraft();
        if (m == Module.CHAT && "clear".equals(key) && mc.ingameGUI != null) mc.ingameGUI.getChatGUI().clearChatMessages();
    }

    // ---------- GUI Scale ----------
    public static float hotbarScale() { return Module.GUISCALE.on() ? (float) Module.GUISCALE.num("hotbar") : 1f; }
    private static int savedScale = -1;
    /** Con un inventario abierto se usa otra escala de GUI; al cerrarlo vuelve la tuya. */
    private static void invScale(Minecraft mc) {
        int want = Module.GUISCALE.on() ? (int) Module.GUISCALE.num("inv") : 0;
        boolean inv = mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiContainer;
        if (inv && want > 0 && savedScale < 0) {
            savedScale = mc.gameSettings.guiScale;
            mc.gameSettings.guiScale = want;
            net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
            mc.currentScreen.setWorldAndResolution(mc, sr.getScaledWidth(), sr.getScaledHeight());
        } else if (savedScale >= 0 && (!inv || want <= 0)) {
            mc.gameSettings.guiScale = savedScale;
            savedScale = -1;
            if (mc.currentScreen != null) {
                net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
                mc.currentScreen.setWorldAndResolution(mc, sr.getScaledWidth(), sr.getScaledHeight());
            }
        }
    }

    // ---------- Particulas y Hit Sound ----------
    private static final String[] SOUNDS = {"random.successful_hit", "random.orb", "random.bowhit"};

    // ---------- Hit Sound: con el sonido propio encendido, se callan los golpes de Minecraft ----------
    private static long hitAt;
    private static double hx, hy, hz, mx, my, mz;
    /** true si es el sonido de golpe de Minecraft (ataque, o el quejido del que acabas de golpear) y hay que callarlo. */
    public static boolean muteHit(String id, double x, double y, double z) {
        if (id == null || !Module.HITSOUND.on() || System.currentTimeMillis() - hitAt > 450) return false; // solo justo despues de TU golpe
        // tu golpe suena donde estas tu; el de otro jugador que te pega suena donde esta el (eso si se escucha)
        if (id.contains("player.attack")) { double ax = x - mx, ay = y - my, az = z - mz; return ax * ax + ay * ay + az * az < 1.6 * 1.6; }
        if (!id.contains(".hurt")) return false;
        // el quejido del que golpeaste (pegado a el) si se calla; el tuyo cuando te pegan, no
        double dx = x - hx, dy = y - hy, dz = z - hz, ox = x - mx, oy = y - my, oz = z - mz;
        return dx * dx + dy * dy + dz * dz < 1.6 * 1.6 && ox * ox + oy * oy + oz * oz > 1.0;
    }
    public static void onAttack(Entity target) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !(target instanceof EntityLivingBase)) return;
        mx = mc.thePlayer.posX; my = mc.thePlayer.posY; mz = mc.thePlayer.posZ; hitAt = System.currentTimeMillis(); hx = target.posX; hy = target.posY; hz = target.posZ;
        try {
            if (Module.PARTICLES.on()) {
                int n = (int) Module.PARTICLES.num("mult");
                if (!Module.PARTICLES.flag("tint")) {
                    for (int i = 0; i < n; i++) {
                        if (Module.PARTICLES.flag("sharp")) mc.effectRenderer.emitParticleAtEntity(target, EnumParticleTypes.CRIT_MAGIC);
                        if (Module.PARTICLES.flag("crit")) mc.effectRenderer.emitParticleAtEntity(target, EnumParticleTypes.CRIT);
                    }
                } else {
                    int rgb = Config.pick(Module.PARTICLES.num("color"));
                    AxisAlignedBB bb = target.getEntityBoundingBox();
                    java.util.Random r = new java.util.Random();
                    for (int i = 0; i < n * 12; i++) {
                        double x = bb.minX + r.nextDouble() * (bb.maxX - bb.minX), y = bb.minY + r.nextDouble() * (bb.maxY - bb.minY), z = bb.minZ + r.nextDouble() * (bb.maxZ - bb.minZ);
                        double vx = (r.nextDouble() - 0.5) * 0.8, vy = r.nextDouble() * 0.4, vz = (r.nextDouble() - 0.5) * 0.8;
                        if (Module.PARTICLES.flag("sharp")) color(mc.effectRenderer.spawnEffectParticle(EnumParticleTypes.CRIT_MAGIC.getParticleID(), x, y, z, vx, vy, vz), rgb);
                        if (Module.PARTICLES.flag("crit")) color(mc.effectRenderer.spawnEffectParticle(EnumParticleTypes.CRIT.getParticleID(), x, y, z, vx, vy, vz), rgb);
                    }
                }
            }
        } catch (Throwable t) { }
        try {
            if (Module.HITSOUND.on()) {
                String s = SOUNDS[Math.floorMod((int) Module.HITSOUND.num("sound"), SOUNDS.length)];
                mc.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(s), (float) (Module.HITSOUND.num("vol") / 100.0), 1f,
                    (float) mc.thePlayer.posX, (float) mc.thePlayer.posY, (float) mc.thePlayer.posZ));
            }
        } catch (Throwable t) { }
    }

    // ---------- Auto GG ----------
    private static final String[] END = {"WINNER!", "1st Killer -", "1st Place -", "Winner: ", "Winning Team", "Reward Summary", "Top Survivors", "VICTORY!", "You won", "#1 Victory"};
    private static final String[] GG = {"gg", "GG", "gg wp", "good game"};
    private static long ggAt, lastGg;
    public static void onChat(String msg) {
        if (msg == null || !Module.AUTOGG.on()) return;
        for (String k : END) if (msg.contains(k)) {
            long now = System.currentTimeMillis();
            if (now - lastGg > 15000 && ggAt == 0) ggAt = now + (long) (Module.AUTOGG.num("delay") * 1000);
            return;
        }
    }

    // ---------- TPS: el servidor manda la hora del mundo cada 20 ticks ----------
    private static volatile long lastTimePkt;
    private static volatile double tps = 20;
    static void onTimePacket() {
        long now = System.currentTimeMillis();
        if (lastTimePkt > 0) {
            long dt = now - lastTimePkt;
            if (dt > 100 && dt < 10000) tps = tps * 0.6 + Math.min(20.0, 20000.0 / dt) * 0.4;
        }
        lastTimePkt = now;
    }
    public static String tpsText() { return String.format(Locale.ROOT, "%.1f TPS", tps); }
    /** Escucha los paquetes de hora en la conexion (sin cambiar nada de lo que llega). */
    private static void watchPackets(Minecraft mc) {
        try {
            if (mc.getNetHandler() == null) return;
            Channel ch = mc.getNetHandler().getNetworkManager().channel();
            if (ch == null || ch.pipeline().get("bonth_tps") != null || ch.pipeline().get("packet_handler") == null) return;
            ch.pipeline().addBefore("packet_handler", "bonth_tps", new ChannelInboundHandlerAdapter() {
                @Override public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                    if (msg instanceof S03PacketTimeUpdate) onTimePacket();
                    super.channelRead(ctx, msg);
                }
            });
        } catch (Throwable t) { }
    }

    // ---------- tick ----------
    private static int blurOn = -1;
    /** true si el servidor ya pone un nombre sobre tu cabeza (armor stand con nombre encima de ti): entonces el nuestro no sale. */
    public static boolean serverTag;
    private static int tagTick;
    private static void checkServerTag(Minecraft mc) {
        if (++tagTick % 10 != 0) return;
        boolean found = false;
        if (Module.OWNTAG.on() && mc.theWorld != null) {
            Entity me = mc.thePlayer;
            for (Entity e : mc.theWorld.loadedEntityList) {
                if (e == me || !(e instanceof net.minecraft.entity.item.EntityArmorStand || !(e instanceof EntityLivingBase))) continue;
                if (!e.hasCustomName() || !e.getAlwaysRenderNameTag()) continue;
                double dx = e.posX - me.posX, dz = e.posZ - me.posZ, dy = e.posY - me.posY;
                if (dx * dx + dz * dz < 1.0 && dy > 0.3 && dy < 3.5) { found = true; break; }
            }
        }
        serverTag = found;
    }

    /** Nombre del tab (con tu rango del servidor), o null si el tab no trae uno. */
    public static String ownTagText(Minecraft mc) {
        try {
            if (mc.thePlayer == null || mc.getNetHandler() == null) return null;
            net.minecraft.client.network.NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            return info == null || info.getDisplayName() == null ? null : info.getDisplayName().getFormattedText();
        } catch (Throwable t) { return null; }
    }

    public static void tick(Minecraft mc) {
        try { Media.tick(mc); } catch (Throwable t) { }
        try { Ping.tick(mc); } catch (Throwable t) { }
        try { Servers.status(mc); } catch (Throwable t) { }
        try { invScale(mc); } catch (Throwable t) { }
        if (mc.thePlayer == null) { lastTimePkt = 0; tps = 20; ggAt = 0; }
        else {
            watchPackets(mc);
            checkServerTag(mc);
            if (ggAt > 0 && System.currentTimeMillis() >= ggAt) {
                ggAt = 0; lastGg = System.currentTimeMillis();
                try { mc.thePlayer.sendChatMessage(GG[Math.floorMod((int) Module.AUTOGG.num("msg"), GG.length)]); } catch (Throwable t) { }
            }
            // 1.7: golpear mientras bloqueas mueve la espada (solo se ve en tu pantalla, no se manda nada al servidor)
            if (Module.ANIM17.on() && Module.ANIM17.flag("blockhit") && mc.thePlayer.isUsingItem() && mc.gameSettings.keyBindAttack.isKeyDown()
                && mc.objectMouseOver != null && mc.currentScreen == null) {
                if (!mc.thePlayer.isSwingInProgress || mc.thePlayer.swingProgressInt >= 3 || mc.thePlayer.swingProgressInt < 0) {
                    mc.thePlayer.swingProgressInt = -1;
                    mc.thePlayer.isSwingInProgress = true;
                }
            }
            OldItemRenderer.install(mc);
        }
        motionBlur(mc);
    }

    // ---------- Motion Blur (shader de la propia 1.8.9) ----------
    private static Method loadShader;
    private static void motionBlur(Minecraft mc) {
        int want = Module.MOTIONBLUR.on() && mc.theWorld != null && OpenGlHelper.shadersSupported ? (int) Module.MOTIONBLUR.num("amount") : 0;
        if (want == blurOn) return;
        EntityRenderer er = mc.entityRenderer;
        try {
            if (want <= 0) { if (blurOn > 0 && er.isShaderActive()) er.stopUseShader(); }
            else {
                if (loadShader == null) for (Method m : EntityRenderer.class.getDeclaredMethods())
                    if (m.getParameterTypes().length == 1 && m.getParameterTypes()[0] == ResourceLocation.class && m.getReturnType() == void.class) { m.setAccessible(true); loadShader = m; }
                if (loadShader != null) loadShader.invoke(er, new ResourceLocation("bonthclient", "shaders/post/blur" + Math.max(1, Math.min(9, want)) + ".json"));
            }
        } catch (Throwable t) { System.err.println("[Bonth] motion blur: " + t); }
        blurOn = want;
    }

    // ---------- TNT Timer (en el mundo, como un nombre) ----------
    public static void renderWorld(float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!Module.TNTTIMER.on() || mc.theWorld == null || mc.thePlayer == null) return;
        RenderManager rm = mc.getRenderManager();
        for (Entity e : mc.theWorld.loadedEntityList) {
            if (!(e instanceof EntityTNTPrimed) || e.getDistanceSqToEntity(mc.thePlayer) > 64 * 64) continue;
            // detras de una pared se sigue viendo, pero apagado y solo si esta cerca (que no sea un ESP)
            boolean vis = seen(mc, e, pt);
            if (!vis && e.getDistanceSqToEntity(mc.thePlayer) > 16 * 16) continue;
            int fuse = ((EntityTNTPrimed) e).fuse;
            double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * pt - rm.viewerPosX, y = e.lastTickPosY + (e.posY - e.lastTickPosY) * pt - rm.viewerPosY, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt - rm.viewerPosZ;
            label(mc, rm, String.format(Locale.ROOT, "%.1f", fuse / 20.0), x, y + e.height + 0.5, z, fuse > 40 ? 0x3BE070 : fuse > 20 ? 0xFFD23F : 0xFF3B3B, vis);
        }
    }
    /** La TNT se ve desde los ojos (si hay una pared en medio, su tiempo sale apagado). */
    private static boolean seen(Minecraft mc, Entity e, float pt) {
        try {
            Entity v = mc.getRenderViewEntity() != null ? mc.getRenderViewEntity() : mc.thePlayer;
            net.minecraft.util.Vec3 from = v.getPositionEyes(pt);
            double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * pt, y = e.lastTickPosY + (e.posY - e.lastTickPosY) * pt, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt;
            for (double dy : new double[]{e.height * 0.5, e.height + 0.5, e.height}) {
                MovingObjectPosition r = mc.theWorld.rayTraceBlocks(from, new net.minecraft.util.Vec3(x, y + dy, z), false, true, false);
                if (r == null || r.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return true;
            }
            return false;
        } catch (Throwable t) { return true; }
    }
    private static void label(Minecraft mc, RenderManager rm, String s, double x, double y, double z, int col, boolean vis) {
        FontRenderer fr = mc.fontRendererObj;
        float f = 0.016666668f * 1.6f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GL11.glNormal3f(0f, 1f, 0f);
        GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(rm.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-f, -f, f);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        int w = fr.getStringWidth(s) / 2;
        Tessellator t = Tessellator.getInstance(); WorldRenderer wr = t.getWorldRenderer();
        GlStateManager.disableTexture2D();
        wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
        float ba = vis ? 0.4f : 0.15f;   // detras de una pared: tenue, como los nombres de Minecraft a traves de bloques
        wr.pos(-w - 2, -2, 0).color(0f, 0f, 0f, ba).endVertex();
        wr.pos(-w - 2, 9, 0).color(0f, 0f, 0f, ba).endVertex();
        wr.pos(w + 2, 9, 0).color(0f, 0f, 0f, ba).endVertex();
        wr.pos(w + 2, -2, 0).color(0f, 0f, 0f, ba).endVertex();
        t.draw();
        GlStateManager.enableTexture2D();
        fr.drawString(s, -w, 0, (vis ? 0xFF000000 : 0x48000000) | col);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    // ---------- Block Overlay (cambia el contorno negro del bloque que miras) ----------
    /** Devuelve true si lo dibujo (y entonces el de Minecraft no se dibuja). */
    public static boolean blockOverlay(EntityPlayer p, MovingObjectPosition hit, float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!Module.BLOCKOVERLAY.on() || hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || mc.theWorld == null) return false;
        BlockPos pos = hit.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        if (block.getMaterial() == net.minecraft.block.material.Material.air || !mc.theWorld.getWorldBorder().contains(pos)) return false;
        block.setBlockBoundsBasedOnState(mc.theWorld, pos);
        double dx = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt, dy = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt, dz = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt;
        AxisAlignedBB bb = block.getSelectedBoundingBox(mc.theWorld, pos).expand(0.002, 0.002, 0.002).offset(-dx, -dy, -dz);
        int col = Config.pick(Module.BLOCKOVERLAY.num("color"));
        float r = (col >> 16 & 255) / 255f, g = (col >> 8 & 255) / 255f, b = (col & 255) / 255f;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        if (Module.BLOCKOVERLAY.flag("fill")) {
            GlStateManager.color(r, g, b, (float) (Module.BLOCKOVERLAY.num("alpha") / 100.0));
            GlStateManager.disableCull();
            Tessellator t = Tessellator.getInstance(); WorldRenderer w = t.getWorldRenderer();
            w.begin(7, DefaultVertexFormats.POSITION);
            double x0 = bb.minX, y0 = bb.minY, z0 = bb.minZ, x1 = bb.maxX, y1 = bb.maxY, z1 = bb.maxZ;
            double[][] q = {{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0}, {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}};
            for (double[] f : q) for (int i = 0; i < 12; i += 3) w.pos(f[i], f[i + 1], f[i + 2]).endVertex();
            t.draw();
            GlStateManager.enableCull();
        }
        GlStateManager.color(r, g, b, 1f);
        GL11.glLineWidth((float) Module.BLOCKOVERLAY.num("width") * 1.5f);
        RenderGlobal.drawSelectionBoundingBox(bb);
        GL11.glLineWidth(1f);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        return true;
    }

    private static void color(net.minecraft.client.particle.EntityFX fx, int rgb) {
        if (fx != null) fx.setRBGColorF((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
    }
}
