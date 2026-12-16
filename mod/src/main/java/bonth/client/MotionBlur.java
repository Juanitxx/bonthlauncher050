package bonth.client;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** Motion Blur para todas las versiones: justo despues de dibujar el mundo (antes del HUD) mezcla el cuadro con el anterior
 *  usando OpenGL directo (un shader minimo y una textura propia). No depende de los efectos de Minecraft, que cambian en cada
 *  version. Guarda y devuelve todo el estado de OpenGL que toca, asi Minecraft no nota nada. */
public final class MotionBlur {
    private MotionBlur() {}
    private static boolean broken, ready, has;
    private static int prog, vao, fbo, prevFbo, tex, w, h, uA, uTex;
    private static Field idField;
    private static Class<?> idOwner;

    /** Antes cargaba un efecto de Minecraft cada tick; ya no hace falta. */
    public static void tick(MinecraftClient mc) { }

    public static void frame(MinecraftClient mc) {
        if (broken) return;
        if (!Module.MOTIONBLUR.on() || mc.world == null) { has = false; return; }
        int W = mc.getWindow().getFramebufferWidth(), H = mc.getWindow().getFramebufferHeight();
        if (W <= 0 || H <= 0) return;
        float a = (float) Math.min(0.9, Math.max(1, Math.min(9, Module.MOTIONBLUR.num("amount"))) * 0.1);
        int[] st = save();
        try {
            int src = mainTexture(mc.getFramebuffer().getColorAttachment(), W, H);
            if (src <= 0) return;
            if (!ready) init();
            if (W != w || H != h) { alloc(W, H); has = false; }
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, src, 0);
            if (has) {
                GL11.glViewport(0, 0, W, H);
                GL11.glDisable(GL11.GL_DEPTH_TEST); GL11.glDisable(GL11.GL_SCISSOR_TEST); GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glEnable(GL11.GL_BLEND);
                GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
                GL14.glBlendEquation(GL14.GL_FUNC_ADD);
                GL11.glColorMask(true, true, true, false); GL11.glDepthMask(false);
                GL20.glUseProgram(prog);
                GL20.glUniform1f(uA, a); GL20.glUniform1i(uTex, 0);
                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
                GL33.glBindSampler(0, 0);
                GL30.glBindVertexArray(vao);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            }
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevFbo);
            GL30.glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            has = true;
        } catch (Throwable t) {
            broken = true;
            System.err.println("[Bonth] motion blur desactivado: " + t);
        } finally {
            restore(st);
        }
    }

    /** Id de OpenGL de la textura de color del mundo. Hasta 1.21.4 es un int; despues es un objeto con el id en un campo int
     *  (se busca el que sea una textura del tamano de la ventana). */
    private static int mainTexture(Object o, int W, int H) throws Exception {
        if (o instanceof Integer i) return i;
        if (o == null) return -1;
        if (idField != null && idOwner == o.getClass()) return idField.getInt(o);
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass())
            for (Field f : k.getDeclaredFields()) {
                if (f.getType() != int.class || Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                int v = f.getInt(o);
                if (v <= 0 || !GL11.glIsTexture(v)) continue;
                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, v);
                if (GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH) == W && GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT) == H) {
                    idField = f; idOwner = o.getClass();
                    return v;
                }
            }
        broken = true;
        System.err.println("[Bonth] motion blur: no se encontro la textura del mundo en " + o.getClass().getName());
        return -1;
    }

    private static void init() {
        String vs = "#version 150\nout vec2 uv;\nvoid main() { vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2)); uv = p; gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); }\n";
        String fs = "#version 150\nin vec2 uv;\nuniform sampler2D tex;\nuniform float a;\nout vec4 col;\nvoid main() { col = vec4(texture(tex, uv).rgb, a); }\n";
        int v = shader(GL20.GL_VERTEX_SHADER, vs), f = shader(GL20.GL_FRAGMENT_SHADER, fs);
        prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, v); GL20.glAttachShader(prog, f);
        GL30.glBindFragDataLocation(prog, 0, "col");
        GL20.glLinkProgram(prog);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == 0) throw new IllegalStateException("link: " + GL20.glGetProgramInfoLog(prog));
        GL20.glDeleteShader(v); GL20.glDeleteShader(f);
        uA = GL20.glGetUniformLocation(prog, "a"); uTex = GL20.glGetUniformLocation(prog, "tex");
        vao = GL30.glGenVertexArrays();
        fbo = GL30.glGenFramebuffers(); prevFbo = GL30.glGenFramebuffers();
        tex = GL11.glGenTextures();
        ready = true;
    }

    private static int shader(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) throw new IllegalStateException("shader: " + GL20.glGetShaderInfoLog(s));
        return s;
    }

    private static void alloc(int W, int H) {
        w = W; h = H;
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL13.GL_TEXTURE_MAX_LEVEL, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, prevFbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
    }

    // ---------- estado de OpenGL que se toca (se deja todo como estaba) ----------
    private static final int[] Q = {GL20.GL_CURRENT_PROGRAM, GL30.GL_VERTEX_ARRAY_BINDING, GL13.GL_ACTIVE_TEXTURE, GL30.GL_DRAW_FRAMEBUFFER_BINDING,
        GL30.GL_READ_FRAMEBUFFER_BINDING, GL14.GL_BLEND_SRC_RGB, GL14.GL_BLEND_DST_RGB, GL14.GL_BLEND_SRC_ALPHA, GL14.GL_BLEND_DST_ALPHA,
        GL20.GL_BLEND_EQUATION_RGB, GL20.GL_BLEND_EQUATION_ALPHA, GL11.GL_DEPTH_WRITEMASK, GL21.GL_PIXEL_UNPACK_BUFFER_BINDING};

    private static int[] save() {
        int[] s = new int[Q.length + 4 + 4 + 6];
        for (int i = 0; i < Q.length; i++) s[i] = GL11.glGetInteger(Q[i]);
        int[] vp = new int[4]; GL11.glGetIntegerv(GL11.GL_VIEWPORT, vp); System.arraycopy(vp, 0, s, Q.length, 4);
        int[] cm = new int[4]; GL11.glGetIntegerv(GL11.GL_COLOR_WRITEMASK, cm); System.arraycopy(cm, 0, s, Q.length + 4, 4);
        int b = Q.length + 8;
        s[b] = GL11.glIsEnabled(GL11.GL_BLEND) ? 1 : 0;
        s[b + 1] = GL11.glIsEnabled(GL11.GL_DEPTH_TEST) ? 1 : 0;
        s[b + 2] = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST) ? 1 : 0;
        s[b + 3] = GL11.glIsEnabled(GL11.GL_CULL_FACE) ? 1 : 0;
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        s[b + 4] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        s[b + 5] = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        return s;
    }

    private static void set(int cap, boolean on) { if (on) GL11.glEnable(cap); else GL11.glDisable(cap); }

    private static void restore(int[] s) {
        try {
            int b = Q.length + 8;
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, s[b + 4]);
            GL33.glBindSampler(0, s[b + 5]);
            GL13.glActiveTexture(s[2]);
            GL20.glUseProgram(s[0]);
            GL30.glBindVertexArray(s[1]);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, s[3]);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, s[4]);
            GL14.glBlendFuncSeparate(s[5], s[6], s[7], s[8]);
            GL20.glBlendEquationSeparate(s[9], s[10]);
            GL11.glDepthMask(s[11] != 0);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, s[12]);
            GL11.glViewport(s[Q.length], s[Q.length + 1], s[Q.length + 2], s[Q.length + 3]);
            GL11.glColorMask(s[Q.length + 4] != 0, s[Q.length + 5] != 0, s[Q.length + 6] != 0, s[Q.length + 7] != 0);
            set(GL11.GL_BLEND, s[b] != 0); set(GL11.GL_DEPTH_TEST, s[b + 1] != 0); set(GL11.GL_SCISSOR_TEST, s[b + 2] != 0); set(GL11.GL_CULL_FACE, s[b + 3] != 0);
        } catch (Throwable t) { broken = true; }
    }
}
