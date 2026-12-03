package com.teslamaps.features;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.registry.FeatureRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

// Ported from eclaw-addons' StreamOverlay/OverlayLayer: a capture-excluded window over the game
// (WDA_EXCLUDEFROMCAPTURE) shows ESP + the full map; OBS/Discord only see the game window below.
public final class StreamProof {

    private interface User32 extends Library {
        boolean SetWindowDisplayAffinity(Pointer hwnd, int affinity);
        long GetWindowLongPtrW(Pointer hwnd, int index);
        long SetWindowLongPtrW(Pointer hwnd, int index, long value);
        boolean SetLayeredWindowAttributes(Pointer hwnd, int key, byte alpha, int flags);
        boolean ShowWindow(Pointer hwnd, int cmd);
    }

    private static final int WDA_EXCLUDEFROMCAPTURE = 0x11;
    private static final int GWL_EXSTYLE = -20, GWLP_HWNDPARENT = -8;
    private static final long WS_EX_LAYERED = 0x80000, WS_EX_TRANSPARENT = 0x20, WS_EX_TOOLWINDOW = 0x80,
            WS_EX_NOACTIVATE = 0x08000000L;
    private static final int SW_SHOWNOACTIVATE = 4;

    private static final String VS = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;
    private static final String FS = """
            #version 330 core
            uniform sampler2D tex;
            uniform vec2 scale;
            out vec4 color;
            void main() {
                color = texelFetch(tex, ivec2(gl_FragCoord.xy * scale), 0);
            }
            """;

    private static User32 user32;
    private static long win, ctx;
    private static GLCapabilities caps;
    private static boolean failed, warnedExclusive;
    private static int lastX, lastY, lastW, lastH;
    private static int program, vao, uScale;
    private static final TextureTarget[] targets = new TextureTarget[2];
    private static int cur;
    private static boolean dirty, shownDirty;
    private static boolean redirecting, overlayPass;
    private static GuiRenderState guiState;
    private static GuiRenderer guiRenderer;
    private static Presenter presenter;
    private static final Vector4f CLEAR = new Vector4f(0, 0, 0, 0);

    private StreamProof() {}

    public static boolean enabled() {
        return TeslaMapsConfig.get().streamProof;
    }

    /** Overlay window exists: ESP and the full map go to the hidden layer. */
    public static boolean live() {
        return win != 0 && enabled();
    }

    /** The stream sees the legit map (everything outside the overlay pass). */
    public static boolean legitForStream() {
        return win != 0 && !overlayPass && enabled();
    }

    /** Read by the GameRenderer.mainRenderTarget redirect. */
    public static RenderTarget redirect() {
        return redirecting ? targets[cur] : null;
    }

    public static boolean ownsEvent(SDL_Event e) {
        return win != 0 && SDLEvents.SDL_GetWindowFromEvent(e) == win;
    }

    /** Layer the game draws into this frame, sized like the main target. */
    public static RenderTarget target() {
        dirty = true;
        return ensure(cur);
    }

    private static TextureTarget ensure(int i) {
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        TextureTarget t = targets[i];
        if (t == null) {
            GpuTexture depth = main.getDepthTexture();
            t = targets[i] = new TextureTarget("teslamaps streamproof " + i, main.width, main.height,
                    main.getColorTexture().getFormat(), depth != null ? depth.getFormat() : null);
            clear(t);
        } else if (t.width != main.width || t.height != main.height) {
            t.resize(main.width, main.height);
            clear(t);
        }
        return t;
    }

    private static void clear(TextureTarget t) {
        if (t == null || t.getColorTexture() == null) return;
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(t.getColorTexture(), CLEAR);
    }

    /** Second GUI pass after the vanilla one: the full map, drawn into the layer. */
    public static void guiPass(FeatureRenderDispatcher dispatcher) {
        if (!live()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden() || HudForeground.active()) return;
        overlayPass = true;
        try {
            if (LegitMode.isFiltering()) return;
            if (guiRenderer == null) {
                guiState = new GuiRenderState();
                guiRenderer = new GuiRenderer(guiState, dispatcher, List.of());
            }
            guiState.reset();
            GuiGraphicsExtractor g = new GuiGraphicsExtractor(mc, guiState, -1, -1);
            if (!FeatureRegistry.drawHud("map", g, mc.getDeltaTracker())) return;
            target();
            redirecting = true;
            try {
                guiRenderer.render();
            } finally {
                redirecting = false;
            }
            guiRenderer.endFrame();
        } catch (Throwable t) {
            TeslaMaps.LOGGER.error("[StreamProof] overlay GUI pass failed", t);
        } finally {
            overlayPass = false;
        }
    }

    // debug: /tmap debug streamproof
    public static volatile boolean dbgNoSwap, dbgNoWait, dbgFake;
    public static volatile int dbgRate;
    private static long presentStart, lastSubmit, statStart = System.nanoTime();
    private static long stFrames, stFrameNs, stGameSwapNs, stHandoffs, stDrops;
    private static volatile long stPresents, stOverlaySwapNs;

    public static String stats() {
        long now = System.nanoTime();
        double sec = Math.max(1e-3, (now - statStart) / 1e9);
        long f = Math.max(1, stFrames), pr = Math.max(1, stPresents);
        String r = String.format("live=%s fps=%.0f ours=%.2fms gameSwap=%.2fms handoffs/s=%.0f drops/s=%.0f overlayPresents/s=%.0f overlaySwap=%.2fms | noswap=%s nowait=%s rate=%d",
                live(), stFrames / sec, stFrameNs / 1e6 / f, stGameSwapNs / 1e6 / f, stHandoffs / sec, stDrops / sec,
                stPresents / sec, stOverlaySwapNs / 1e6 / pr, dbgNoSwap, dbgNoWait, dbgRate);
        statStart = now;
        stFrames = stFrameNs = stGameSwapNs = stHandoffs = stDrops = 0;
        stPresents = stOverlaySwapNs = 0;
        return r;
    }

    /** GlSurface.present HEAD. */
    public static void frame() {
        presentStart = System.nanoTime();
        try {
            frame0();
        } finally {
            long t = System.nanoTime();
            stFrameNs += t - presentStart;
            stFrames++;
            presentStart = t;
        }
    }

    /** GlSurface.present RETURN: whatever is left is the game's own swap. */
    public static void afterPresent() {
        stGameSwapNs += System.nanoTime() - presentStart;
    }

    /** Game context current. Never waits for the overlay. */
    private static void frame0() {
        if (!enabled()) {
            failed = false;
            warnedExclusive = false;
            if (win != 0) destroy();
            return;
        }
        if (failed) return;
        if (win == 0 && !create()) {
            failed = true;
            destroy();
            return;
        }
        sync();
        warnExclusive();
        if (dbgFake) target();

        boolean capped = dbgRate > 0 && System.nanoTime() - lastSubmit < 1_000_000_000L / dbgRate;
        if (presenter.busy || capped) {
            // overlay still presenting the last frame: drop this one
            if (dirty) stDrops++;
            if (dirty) clear(targets[cur]);
            dirty = false;
            return;
        }
        if (!dirty && !shownDirty) return;

        TextureTarget shown = dirty ? targets[cur] : null;
        int tex = shown != null && shown.getColorTexture() instanceof GlTexture t ? t.glId() : 0;
        long fence = GL33C.glFenceSync(GL33C.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        GL33C.glFlush();
        int pw, ph;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer fw = stack.mallocInt(1), fh = stack.mallocInt(1);
            SDLVideo.SDL_GetWindowSizeInPixels(win, fw, fh);
            pw = fw.get(0);
            ph = fh.get(0);
        }
        presenter.submit(tex, tex != 0 ? shown.width : 1, tex != 0 ? shown.height : 1, fence, pw, ph);
        lastSubmit = System.nanoTime();
        stHandoffs++;
        shownDirty = dirty;
        if (dirty) {
            cur ^= 1;
            long done = presenter.done.getAndSet(0);
            if (done != 0) {
                if (!dbgNoWait) GL33C.glWaitSync(done, 0, GL33C.GL_TIMEOUT_IGNORED);
                GL33C.glDeleteSync(done);
            }
            clear(targets[cur]);
        }
        dirty = false;
    }

    private static void warnExclusive() {
        if (warnedExclusive) return;
        long game = Minecraft.getInstance().getWindow().handle();
        if ((SDLVideo.SDL_GetWindowFlags(game) & SDLVideo.SDL_WINDOW_FULLSCREEN) == 0
                || SDLVideo.SDL_GetWindowFullscreenMode(game) == null) return;
        warnedExclusive = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal(
                "§e[TeslaMaps] Stream Proof: exclusive fullscreen hides the overlay, turn off Video Settings > Exclusive Fullscreen"));
    }

    /** Owns the overlay context; its swap may wait for the compositor without stalling the game. */
    private static final class Presenter extends Thread {
        private final Object lock = new Object();
        private volatile boolean running = true;
        volatile boolean busy;
        final AtomicLong done = new AtomicLong();
        private boolean hasJob;
        private int tex, texW, texH, w, h;
        private long fence;

        Presenter() {
            super("teslamaps streamproof");
            setDaemon(true);
        }

        void submit(int tex, int texW, int texH, long fence, int w, int h) {
            synchronized (lock) {
                this.tex = tex;
                this.texW = texW;
                this.texH = texH;
                this.fence = fence;
                this.w = Math.max(1, w);
                this.h = Math.max(1, h);
                busy = true;
                hasJob = true;
                lock.notify();
            }
        }

        void shutdown() {
            running = false;
            synchronized (lock) {
                lock.notify();
            }
            try {
                join(1000);
            } catch (InterruptedException ignored) {
            }
        }

        @Override
        public void run() {
            SDLVideo.SDL_GL_MakeCurrent(win, ctx);
            GL.setCapabilities(caps);
            try {
                while (running) {
                    int tex, texW, texH, w, h;
                    long fence;
                    synchronized (lock) {
                        while (!hasJob && running) lock.wait();
                        if (!running) break;
                        hasJob = false;
                        tex = this.tex;
                        texW = this.texW;
                        texH = this.texH;
                        w = this.w;
                        h = this.h;
                        fence = this.fence;
                    }
                    GL33C.glViewport(0, 0, w, h);
                    GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
                    GL33C.glDisable(GL33C.GL_BLEND);
                    GL33C.glClearColor(0, 0, 0, 0);
                    GL33C.glClear(GL33C.GL_COLOR_BUFFER_BIT);
                    GL33C.glWaitSync(fence, 0, GL33C.GL_TIMEOUT_IGNORED);
                    GL33C.glDeleteSync(fence);
                    if (tex != 0) {
                        GL33C.glUseProgram(program);
                        GL33C.glUniform2f(uScale, texW / (float) w, texH / (float) h);
                        GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
                        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, tex);
                        GL33C.glBindVertexArray(vao);
                        GL33C.glDrawArrays(GL33C.GL_TRIANGLES, 0, 3);
                        GL33C.glBindVertexArray(0);
                        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, 0);
                        GL33C.glUseProgram(0);
                    }
                    long read = GL33C.glFenceSync(GL33C.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
                    GL33C.glFlush();
                    long sw = System.nanoTime();
                    if (!dbgNoSwap) SDLVideo.SDL_GL_SwapWindow(win);
                    stOverlaySwapNs += System.nanoTime() - sw;
                    stPresents++;
                    long old = done.getAndSet(read);
                    if (old != 0) GL33C.glDeleteSync(old);
                    busy = false;
                }
            } catch (Throwable t) {
                TeslaMaps.LOGGER.error("[StreamProof] presenter died", t);
            } finally {
                SDLVideo.SDL_GL_MakeCurrent(win, 0);
                GL.setCapabilities(null);
            }
        }
    }

    private static boolean create() {
        if (!System.getProperty("os.name", "").toLowerCase().startsWith("windows")) return fail("Windows only");
        if (!(RenderSystem.getDevice().getDeviceInfo().backendName().toLowerCase().contains("opengl")))
            return fail("needs the OpenGL graphics backend");
        Minecraft mc = Minecraft.getInstance();
        long game = mc.getWindow().handle();
        long prevWin = SDLVideo.SDL_GL_GetCurrentWindow(), prevCtx = SDLVideo.SDL_GL_GetCurrentContext();
        GLCapabilities prevCaps = GL.getCapabilities();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1);
            SDLVideo.SDL_GetWindowSize(game, w, h);
            SDLVideo.SDL_GL_SetAttribute(SDLVideo.SDL_GL_SHARE_WITH_CURRENT_CONTEXT, 1);
            SDLVideo.SDL_GL_SetAttribute(SDLVideo.SDL_GL_ALPHA_SIZE, 8);
            SDLVideo.SDL_GL_SetAttribute(SDLVideo.SDL_GL_CONTEXT_MAJOR_VERSION, 3);
            SDLVideo.SDL_GL_SetAttribute(SDLVideo.SDL_GL_CONTEXT_MINOR_VERSION, 3);
            SDLVideo.SDL_GL_SetAttribute(SDLVideo.SDL_GL_CONTEXT_PROFILE_MASK, SDLVideo.SDL_GL_CONTEXT_PROFILE_CORE);
            win = SDLVideo.SDL_CreateWindow("teslamaps overlay", Math.max(1, w.get(0)), Math.max(1, h.get(0)),
                    SDLVideo.SDL_WINDOW_OPENGL | SDLVideo.SDL_WINDOW_BORDERLESS | SDLVideo.SDL_WINDOW_TRANSPARENT
                            | SDLVideo.SDL_WINDOW_HIDDEN | SDLVideo.SDL_WINDOW_NOT_FOCUSABLE | SDLVideo.SDL_WINDOW_UTILITY);
            if (win == 0) return fail("could not create the overlay window");
            ctx = SDLVideo.SDL_GL_CreateContext(win);
            if (ctx == 0) return fail("could not create a shared GL context");
            SDLVideo.SDL_GL_MakeCurrent(win, ctx);
            caps = GL.createCapabilities();
            SDLVideo.SDL_GL_SetSwapInterval(0);
            if (!buildProgram()) return fail("overlay shader failed");
        } finally {
            SDLVideo.SDL_GL_SetAttribute(SDLVideo.SDL_GL_SHARE_WITH_CURRENT_CONTEXT, 0);
            SDLVideo.SDL_GL_MakeCurrent(prevWin, prevCtx);
            GL.setCapabilities(prevCaps);
        }

        if (user32 == null) user32 = Native.load("user32", User32.class);
        Pointer hwnd = hwnd(win), owner = hwnd(game);
        if (hwnd == null || owner == null) return fail("no window handle");
        // owned by the game window: stays above it, minimizes with it
        user32.SetWindowLongPtrW(hwnd, GWLP_HWNDPARENT, Pointer.nativeValue(owner));
        long ex = user32.GetWindowLongPtrW(hwnd, GWL_EXSTYLE);
        user32.SetWindowLongPtrW(hwnd, GWL_EXSTYLE, ex | WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE | WS_EX_LAYERED | WS_EX_TRANSPARENT);
        user32.SetLayeredWindowAttributes(hwnd, 0, (byte) 0, 0);
        if (!user32.SetWindowDisplayAffinity(hwnd, WDA_EXCLUDEFROMCAPTURE))
            return fail("capture exclusion not supported (needs Windows 10 2004+)");
        lastX = lastY = lastW = lastH = Integer.MIN_VALUE;
        sync();
        user32.ShowWindow(hwnd, SW_SHOWNOACTIVATE);
        cur = 0;
        dirty = shownDirty = false;
        presenter = new Presenter();
        presenter.start();
        TeslaMaps.LOGGER.info("[StreamProof] overlay window created");
        return true;
    }

    private static Pointer hwnd(long sdlWindow) {
        long p = SDLProperties.SDL_GetPointerProperty(SDLVideo.SDL_GetWindowProperties(sdlWindow),
                SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER, 0L);
        return p == 0 ? null : new Pointer(p);
    }

    private static boolean fail(String why) {
        TeslaMaps.LOGGER.error("[StreamProof] {}", why);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[TeslaMaps] Stream Proof: " + why));
        return false;
    }

    private static boolean buildProgram() {
        int vs = compile(GL33C.GL_VERTEX_SHADER, VS), fs = compile(GL33C.GL_FRAGMENT_SHADER, FS);
        if (vs == 0 || fs == 0) return false;
        program = GL33C.glCreateProgram();
        GL33C.glAttachShader(program, vs);
        GL33C.glAttachShader(program, fs);
        GL33C.glLinkProgram(program);
        GL33C.glDeleteShader(vs);
        GL33C.glDeleteShader(fs);
        if (GL33C.glGetProgrami(program, GL33C.GL_LINK_STATUS) == 0) {
            TeslaMaps.LOGGER.error("[StreamProof] link failed: {}", GL33C.glGetProgramInfoLog(program));
            return false;
        }
        GL33C.glUseProgram(program);
        GL33C.glUniform1i(GL33C.glGetUniformLocation(program, "tex"), 0);
        uScale = GL33C.glGetUniformLocation(program, "scale");
        GL33C.glUseProgram(0);
        vao = GL33C.glGenVertexArrays();
        return true;
    }

    private static int compile(int type, String src) {
        int s = GL33C.glCreateShader(type);
        GL33C.glShaderSource(s, src);
        GL33C.glCompileShader(s);
        if (GL33C.glGetShaderi(s, GL33C.GL_COMPILE_STATUS) == 0) {
            TeslaMaps.LOGGER.error("[StreamProof] shader failed: {}", GL33C.glGetShaderInfoLog(s));
            return 0;
        }
        return s;
    }

    /** Keeps the overlay exactly over the game's client area. */
    private static void sync() {
        long game = Minecraft.getInstance().getWindow().handle();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer x = stack.mallocInt(1), y = stack.mallocInt(1), w = stack.mallocInt(1), h = stack.mallocInt(1);
            SDLVideo.SDL_GetWindowPosition(game, x, y);
            SDLVideo.SDL_GetWindowSize(game, w, h);
            if (x.get(0) != lastX || y.get(0) != lastY) SDLVideo.SDL_SetWindowPosition(win, x.get(0), y.get(0));
            if (w.get(0) != lastW || h.get(0) != lastH) SDLVideo.SDL_SetWindowSize(win, Math.max(1, w.get(0)), Math.max(1, h.get(0)));
            lastX = x.get(0);
            lastY = y.get(0);
            lastW = w.get(0);
            lastH = h.get(0);
        }
    }

    /** Destroying the context frees its program/VAO. Game context stays current. */
    private static void destroy() {
        if (presenter != null) {
            presenter.shutdown();
            long done = presenter.done.getAndSet(0);
            if (done != 0) GL33C.glDeleteSync(done);
            presenter = null;
        }
        long prevWin = SDLVideo.SDL_GL_GetCurrentWindow(), prevCtx = SDLVideo.SDL_GL_GetCurrentContext();
        if (ctx != 0) SDLVideo.SDL_GL_DestroyContext(ctx);
        if (win != 0) SDLVideo.SDL_DestroyWindow(win);
        if (prevCtx != 0 && prevCtx != ctx) SDLVideo.SDL_GL_MakeCurrent(prevWin, prevCtx);
        win = ctx = 0;
        caps = null;
        program = vao = 0;
        for (int i = 0; i < targets.length; i++) {
            if (targets[i] != null) {
                targets[i].destroyBuffers();
                targets[i] = null;
            }
        }
        if (guiRenderer != null) {
            guiRenderer.close();
            guiRenderer = null;
            guiState = null;
        }
    }
}
