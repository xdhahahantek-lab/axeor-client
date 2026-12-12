package pl.simplecheat;

import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.List;

import static org.lwjgl.nanovg.NanoVG.*;
import static org.lwjgl.nanovg.NanoVGGL3.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.GL_ACTIVE_TEXTURE;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL14.glBlendFuncSeparate;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER_BINDING;
import static org.lwjgl.opengl.GL15.glBindBuffer;
import static org.lwjgl.opengl.GL20.GL_CURRENT_PROGRAM;
import static org.lwjgl.opengl.GL20.glUseProgram;
import static org.lwjgl.opengl.GL30.GL_VERTEX_ARRAY_BINDING;
import static org.lwjgl.opengl.GL30.glBindVertexArray;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL31.GL_UNIFORM_BUFFER;
import static org.lwjgl.opengl.GL31.GL_UNIFORM_BUFFER_BINDING;

/**
 * HUD rysowany przez NanoVG (wektorowo, z antyaliasingiem). Klasa nie zalezy od klas Minecrafta,
 * tylko od LWJGL. Gdy inicjalizacja sie nie uda (brak natywnej biblioteki), render() zwraca false
 * i wywolujacy rysuje zwykly HUD.
 */
public final class NanoHud {

	/** Jedna pozycja na liscie aktywnych modulow. */
	public static final class Entry {
		public final String name;
		/** 0..1 po wygladzeniu animacji wjazdu. */
		public final float progress;
		public final int color;

		public Entry(String name, float progress, int color) {
			this.name = name;
			this.progress = progress;
			this.color = color;
		}
	}

	private static long ctx = 0L;
	private static int font = -1;
	private static boolean failed = false;
	/** Bufor z czcionka musi zyc tak dlugo, jak kontekst NanoVG. */
	private static ByteBuffer fontData;

	private static NVGColor colA;
	private static NVGColor colB;
	private static NVGPaint paint;

	private static final float FONT_SIZE = 9f;
	private static final float PILL_H = 16f;
	private static final float ROW_H = 14f;
	private static final float ROW_GAP = 2f;
	private static final float MARGIN = 6f;

	private NanoHud() {
	}

	public static boolean isAvailable() {
		return !failed;
	}

	private static boolean init() {
		if (failed) {
			return false;
		}
		if (ctx != 0L) {
			return true;
		}
		try {
			long c = nvgCreate(NVG_ANTIALIAS);
			if (c == 0L) {
				failed = true;
				return false;
			}
			ByteBuffer data = loadFont();
			int f = nvgCreateFontMem(c, "sans", data, false);
			if (f < 0) {
				nvgDelete(c);
				MemoryUtil.memFree(data);
				failed = true;
				return false;
			}
			fontData = data;
			font = f;
			ctx = c;
			colA = NVGColor.calloc();
			colB = NVGColor.calloc();
			paint = NVGPaint.calloc();
			return true;
		} catch (Throwable t) {
			failed = true;
			return false;
		}
	}

	private static ByteBuffer loadFont() throws Exception {
		try (InputStream in = NanoHud.class.getResourceAsStream("/assets/simplecheat/font.ttf")) {
			if (in == null) {
				throw new IllegalStateException("font.ttf not found");
			}
			byte[] bytes = in.readAllBytes();
			ByteBuffer buf = MemoryUtil.memAlloc(bytes.length);
			buf.put(bytes).flip();
			return buf;
		}
	}

	// ------------------------------------------------------------------ kolory

	private static NVGColor rgba(NVGColor target, int argb, float alphaMul) {
		int a = Math.round(((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, alphaMul)));
		return nvgRGBA((byte) ((argb >> 16) & 255), (byte) ((argb >> 8) & 255), (byte) (argb & 255), (byte) a, target);
	}

	// ------------------------------------------------------------ stan OpenGL

	/** Zapisuje stan OpenGL, ktory NanoVG zmienia, zeby po rysowaniu gra dostala go z powrotem bez zmian. */
	private static final class GlState {
		int program;
		int vao;
		int arrayBuffer;
		int uniformBuffer;
		int activeTexture;
		int texture0;
		boolean cull;
		int cullMode;
		int frontFace;
		boolean blend;
		int srcRgb;
		int dstRgb;
		int srcAlpha;
		int dstAlpha;
		boolean depthTest;
		boolean scissor;
		boolean stencil;
		int stencilMask;
		int stencilFunc;
		int stencilRef;
		int stencilValueMask;
		int stencilFail;
		int stencilDepthFail;
		int stencilPass;
		boolean depthMask;
		int unpackAlignment;
		final int[] viewport = new int[4];
		final boolean[] colorMask = new boolean[4];

		void save() {
			program = glGetInteger(GL_CURRENT_PROGRAM);
			vao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
			arrayBuffer = glGetInteger(GL_ARRAY_BUFFER_BINDING);
			uniformBuffer = glGetInteger(GL_UNIFORM_BUFFER_BINDING);

			activeTexture = glGetInteger(GL_ACTIVE_TEXTURE);
			glActiveTexture(GL_TEXTURE0);
			texture0 = glGetInteger(GL_TEXTURE_BINDING_2D);
			glActiveTexture(activeTexture);

			cull = glIsEnabled(GL_CULL_FACE);
			cullMode = glGetInteger(GL_CULL_FACE_MODE);
			frontFace = glGetInteger(GL_FRONT_FACE);
			blend = glIsEnabled(GL_BLEND);
			srcRgb = glGetInteger(0x80C9); // GL_BLEND_SRC_RGB
			dstRgb = glGetInteger(0x80C8); // GL_BLEND_DST_RGB
			srcAlpha = glGetInteger(0x80CB); // GL_BLEND_SRC_ALPHA
			dstAlpha = glGetInteger(0x80CA); // GL_BLEND_DST_ALPHA
			depthTest = glIsEnabled(GL_DEPTH_TEST);
			depthMask = glGetBoolean(GL_DEPTH_WRITEMASK);
			scissor = glIsEnabled(GL_SCISSOR_TEST);
			stencil = glIsEnabled(GL_STENCIL_TEST);
			stencilMask = glGetInteger(GL_STENCIL_WRITEMASK);
			stencilFunc = glGetInteger(GL_STENCIL_FUNC);
			stencilRef = glGetInteger(GL_STENCIL_REF);
			stencilValueMask = glGetInteger(GL_STENCIL_VALUE_MASK);
			stencilFail = glGetInteger(GL_STENCIL_FAIL);
			stencilDepthFail = glGetInteger(GL_STENCIL_PASS_DEPTH_FAIL);
			stencilPass = glGetInteger(GL_STENCIL_PASS_DEPTH_PASS);
			unpackAlignment = glGetInteger(GL_UNPACK_ALIGNMENT);

			try (MemoryStack stack = MemoryStack.stackPush()) {
				IntBuffer vp = stack.mallocInt(4);
				glGetIntegerv(GL_VIEWPORT, vp);
				for (int i = 0; i < 4; i++) {
					viewport[i] = vp.get(i);
				}
				java.nio.ByteBuffer cm = stack.malloc(4);
				glGetBooleanv(GL_COLOR_WRITEMASK, cm);
				for (int i = 0; i < 4; i++) {
					colorMask[i] = cm.get(i) != 0;
				}
			}
		}

		void restore() {
			glUseProgram(program);
			glBindVertexArray(vao);
			glBindBuffer(GL_ARRAY_BUFFER, arrayBuffer);
			glBindBuffer(GL_UNIFORM_BUFFER, uniformBuffer);

			glActiveTexture(GL_TEXTURE0);
			glBindTexture(GL_TEXTURE_2D, texture0);
			glActiveTexture(activeTexture);

			setEnabled(GL_CULL_FACE, cull);
			glCullFace(cullMode);
			glFrontFace(frontFace);
			setEnabled(GL_BLEND, blend);
			glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
			setEnabled(GL_DEPTH_TEST, depthTest);
			glDepthMask(depthMask);
			setEnabled(GL_SCISSOR_TEST, scissor);
			setEnabled(GL_STENCIL_TEST, stencil);
			glStencilMask(stencilMask);
			glStencilFunc(stencilFunc, stencilRef, stencilValueMask);
			glStencilOp(stencilFail, stencilDepthFail, stencilPass);
			glColorMask(colorMask[0], colorMask[1], colorMask[2], colorMask[3]);
			glPixelStorei(GL_UNPACK_ALIGNMENT, unpackAlignment);
			glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
		}

		private static void setEnabled(int cap, boolean on) {
			if (on) {
				glEnable(cap);
			} else {
				glDisable(cap);
			}
		}
	}

	private static final GlState STATE = new GlState();

	// ----------------------------------------------------------------- render

	/**
	 * Rysuje caly HUD jedna klatka NanoVG.
	 *
	 * @param fbW, fbH rozmiar bufora ramki w pikselach
	 * @param guiW, guiH rozmiar okna w jednostkach skali GUI Minecrafta
	 * @return false, gdy NanoVG jest niedostepny (wtedy trzeba narysowac HUD inaczej)
	 */
	public static boolean render(int fbW, int fbH, float guiW, float guiH,
								 boolean showWatermark, String title, String info, int titleColor,
								 boolean showList, List<Entry> entries) {
		if (!init()) {
			return false;
		}

		STATE.save();
		try {
			glViewport(0, 0, fbW, fbH);
			nvgBeginFrame(ctx, guiW, guiH, fbW / guiW);
			nvgFontFaceId(ctx, font);
			nvgFontSize(ctx, FONT_SIZE);
			nvgTextAlign(ctx, NVG_ALIGN_LEFT | NVG_ALIGN_MIDDLE);

			if (showWatermark) {
				drawWatermark(title, info, titleColor);
			}
			if (showList) {
				drawList(guiW, entries);
			}

			nvgEndFrame(ctx);
		} catch (Throwable t) {
			failed = true;
			try {
				nvgCancelFrame(ctx);
			} catch (Throwable ignored) {
			}
			return false;
		} finally {
			STATE.restore();
		}
		return true;
	}

	private static float textWidth(String text) {
		float[] bounds = new float[4];
		nvgTextBounds(ctx, 0f, 0f, text, bounds);
		return bounds[2] - bounds[0];
	}

	/** Miekki cien pod prostokatem (gradient pudelkowy, bez dziur i bez bufora szablonu). */
	private static void shadow(float x, float y, float w, float h, float r, float alpha) {
		nvgBeginPath(ctx);
		nvgRect(ctx, x - 8f, y - 6f, w + 16f, h + 16f);
		nvgFillPaint(ctx, nvgBoxGradient(ctx, x, y + 2f, w, h, r + 1f, 8f,
				rgba(colA, 0xFF000000, alpha), rgba(colB, 0x00000000, 0f), paint));
		nvgFill(ctx);
	}

	private static void roundedFill(float x, float y, float w, float h, float r, int argb, float alpha) {
		nvgBeginPath(ctx);
		nvgRoundedRect(ctx, x, y, w, h, r);
		nvgFillColor(ctx, rgba(colA, argb, alpha));
		nvgFill(ctx);
	}

	private static void drawWatermark(String title, String info, int accent) {
		float x = MARGIN;
		float y = MARGIN;
		float logo = 10f;
		float titleW = textWidth(title);
		float infoW = textWidth(info);
		float w = 8f + logo + 5f + titleW + 8f + infoW + 8f;

		shadow(x, y, w, PILL_H, 4f, 0.55f);
		roundedFill(x, y, w, PILL_H, 4f, 0xE6101014, 1f);

		// akcent na dolnej krawedzi: gradient w poziomie
		nvgBeginPath(ctx);
		nvgRoundedRect(ctx, x + 3f, y + PILL_H - 1.5f, w - 6f, 1.5f, 0.75f);
		nvgFillPaint(ctx, nvgLinearGradient(ctx, x, 0f, x + w, 0f,
				rgba(colA, accent, 1f), rgba(colB, accent, 0.05f), paint));
		nvgFill(ctx);

		drawLogo(x + 8f, y + (PILL_H - logo) / 2f - 0.5f, logo);

		float textY = y + PILL_H / 2f - 0.5f;
		nvgFillColor(ctx, rgba(colA, accent, 1f));
		nvgText(ctx, x + 8f + logo + 5f, textY, title);

		// separator + info
		float sepX = x + 8f + logo + 5f + titleW + 4f;
		roundedFill(sepX, y + 4f, 1f, PILL_H - 8f, 0.5f, 0xFF3A3A48, 1f);
		nvgFillColor(ctx, rgba(colA, 0xFFD8D8E4, 1f));
		nvgText(ctx, sepX + 5f, textY, info);
	}

	/** Pikselowa tekstura bedrocka 8x8 (te same wartosci co Logo.java). */
	private static void drawLogo(float x, float y, float size) {
		float cell = size / 8f;
		for (int cy = 0; cy < 8; cy++) {
			for (int cx = 0; cx < 8; cx++) {
				int n = ((cx * 73856093) ^ (cy * 19349663) ^ (cx * cy * 83492791)) & 7;
				int g = 0x3A + n * 0x0A;
				nvgBeginPath(ctx);
				nvgRect(ctx, x + cx * cell, y + cy * cell, cell + 0.2f, cell + 0.2f);
				nvgFillColor(ctx, rgba(colA, 0xFF000000 | (g << 16) | (g << 8) | g, 1f));
				nvgFill(ctx);
			}
		}
	}

	private static void drawList(float guiW, List<Entry> entries) {
		float y = MARGIN;
		for (Entry e : entries) {
			float p = e.progress;
			if (p <= 0.01f) {
				continue;
			}
			float w = textWidth(e.name) + 14f;
			float x = guiW - MARGIN - w + (1f - p) * (w + MARGIN + 4f);

			shadow(x, y, w, ROW_H, 3f, 0.45f * p);
			roundedFill(x, y, w, ROW_H, 3f, 0xDC101014, p);
			roundedFill(x + w - 2f, y + 2f, 1.5f, ROW_H - 4f, 0.75f, e.color, p);

			nvgFillColor(ctx, rgba(colA, e.color, p));
			nvgText(ctx, x + 6f, y + ROW_H / 2f - 0.5f, e.name);

			y += (ROW_H + ROW_GAP) * p;
		}
	}
}
