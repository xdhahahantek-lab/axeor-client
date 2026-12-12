package pl.simplecheat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * HUD: znak wodny z FPS/koordami oraz animowana lista aktywnych modulow.
 * Rysowany przez NanoVG; gdy ten sie nie uruchomi, uzywany jest zwykly HUD (DrawContext).
 */
public final class Hud {

	private static final int BG = 0xA0101014;

	private Hud() {
	}

	public static void render(DrawContext ctx, RenderTickCounter counter) {
		Anim.tick();
		for (Feature f : Modules.ALL) {
			f.anim = Anim.approach(f.anim, f.isEnabled() ? 1f : 0f, Anim.dt * 6f);
		}

		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.options.hudHidden) {
			return;
		}
		boolean watermark = Modules.WATERMARK.isEnabled();
		boolean list = Modules.MODULE_LIST.isEnabled();
		if (!watermark && !list) {
			return;
		}
		TextRenderer tr = mc.textRenderer;
		List<Feature> active = activeModules(tr);

		if (NanoHud.isAvailable()) {
			String info = mc.getCurrentFps() + " fps  |  "
					+ (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ();

			List<NanoHud.Entry> entries = new ArrayList<>();
			for (int i = 0; i < active.size(); i++) {
				Feature f = active.get(i);
				entries.add(new NanoHud.Entry(f.name, Anim.ease(f.anim), Anim.accent(i * 0.07f)));
			}

			// to, co gra juz narysowala przez DrawContext, musi trafic do bufora przed NanoVG
			ctx.draw();
			boolean ok = NanoHud.render(
					mc.getWindow().getFramebufferWidth(), mc.getWindow().getFramebufferHeight(),
					ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(),
					watermark, "Axeor Client", info, Anim.accent(0f),
					list, entries);
			if (ok) {
				return;
			}
		}

		// zapasowy HUD, gdy NanoVG jest niedostepny
		if (watermark) {
			drawWatermark(ctx, mc, tr);
		}
		if (list) {
			drawArrayList(ctx, tr, active);
		}
	}

	private static List<Feature> activeModules(TextRenderer tr) {
		List<Feature> active = new ArrayList<>();
		for (Feature f : Modules.ALL) {
			if (f.category.listed() && f.anim > 0.01f) {
				active.add(f);
			}
		}
		active.sort(Comparator.comparingInt((Feature f) -> -tr.getWidth(f.name)));
		return active;
	}

	private static void drawWatermark(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
		String name = "Axeor Client";
		String rest = "  |  " + mc.getCurrentFps() + " fps  |  "
				+ (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ();

		int w = tr.getWidth(name) + tr.getWidth(rest) + 22;
		int x = 4;
		int y = 4;
		ctx.fill(x, y, x + w, y + 14, BG);
		ctx.fill(x, y, x + w, y + 1, Anim.accent(0f));
		Logo.draw(ctx, x + 4, y + 3, 8, 1f);
		ctx.drawText(tr, name, x + 16, y + 4, Anim.accent(0f), true);
		ctx.drawText(tr, rest, x + 16 + tr.getWidth(name), y + 4, 0xFFFFFFFF, true);
	}

	private static void drawArrayList(DrawContext ctx, TextRenderer tr, List<Feature> active) {
		int screenW = ctx.getScaledWindowWidth();
		float y = 4f;
		int index = 0;
		for (Feature f : active) {
			float e = Anim.ease(f.anim);
			int w = tr.getWidth(f.name) + 9;
			int x = screenW - 4 - w + Math.round((1f - e) * (w + 8));
			int top = Math.round(y);
			int color = Anim.accent(index * 0.07f);

			ctx.fill(x, top, x + w, top + 12, Anim.withAlpha(BG, e));
			ctx.fill(x + w - 1, top, x + w, top + 12, Anim.withAlpha(color, e));
			if (e > 0.05f) {
				ctx.drawText(tr, f.name, x + 4, top + 2, Anim.withAlpha(color, e), true);
			}

			y += 12f * e;
			index++;
		}
	}
}
