package pl.simplecheat;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Menu Axeor Client (Prawy Shift): boczny pasek z sekcjami FEATURES i OTHER + karty modulow z przelacznikami. */
public class ClickGuiScreen extends Screen {

	private static final int W = 424;
	private static final int H = 252;
	private static final int SIDE = 104;
	private static final int PAD = 14;
	private static final int CARD_H = 32;
	private static final int GAP = 6;
	private static final int TAB_Y = 56;
	private static final int TAB_H = 18;
	private static final int TAB_STEP = 20;
	private static final int CARDS_Y = 46;

	private static int selected = 0;

	private float open = 0f;
	private float tabFade = 1f;
	private boolean closing = false;
	private final float[] tabHover = new float[Feature.Category.values().length];

	public ClickGuiScreen() {
		super(Text.literal("Axeor Client"));
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	private int winX() {
		return (width - W) / 2;
	}

	private int winY() {
		return (height - H) / 2;
	}

	private int mainX() {
		return winX() + SIDE + PAD;
	}

	private int mainW() {
		return W - SIDE - PAD * 2;
	}

	private int colW() {
		return (mainW() - GAP) / 2;
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** Pozycje Y zakladek w pasku bocznym; miedzy sekcjami jest odstep na naglowek. */
	private int[] tabYs(Feature.Category[] cats) {
		int[] ys = new int[cats.length];
		int cy = winY() + TAB_Y;
		String prev = cats[0].section;
		for (int i = 0; i < cats.length; i++) {
			if (!cats[i].section.equals(prev)) {
				cy += 18;
				prev = cats[i].section;
			}
			ys[i] = cy;
			cy += TAB_STEP;
		}
		return ys;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		open = Anim.approach(open, closing ? 0f : 1f, Anim.dt * 5f);
		tabFade = Anim.approach(tabFade, 1f, Anim.dt * 4f);
		if (closing && open <= 0f) {
			client.setScreen(null);
			return;
		}
		float e = Anim.ease(open);
		TextRenderer tr = textRenderer;
		int x = winX();
		int y = winY();

		ctx.fill(0, 0, width, height, Anim.withAlpha(0x99000000, e));

		// okno i pasek boczny
		ctx.fill(x, y, x + W, y + H, Anim.withAlpha(0xF011111A, e));
		ctx.fill(x, y, x + SIDE, y + H, Anim.withAlpha(0xFF0D0D13, e));
		ctx.fill(x, y, x + W, y + 1, Anim.withAlpha(Anim.accent(0f), e));

		Logo.draw(ctx, x + 10, y + 10, 16, e);
		ctx.drawText(tr, "Axeor Client", x + 31, y + 11, Anim.withAlpha(0xFFFFFFFF, e), true);
		ctx.drawText(tr, "Version 1.0", x + 31, y + 21, Anim.withAlpha(0xFF6A6A7A, e), false);

		Feature.Category[] cats = Feature.Category.values();
		int[] ys = tabYs(cats);
		String prevSection = "";
		for (int i = 0; i < cats.length; i++) {
			if (!cats[i].section.equals(prevSection)) {
				prevSection = cats[i].section;
				int ly = i == 0 ? y + 42 : ys[i] - 16;
				ctx.drawText(tr, cats[i].section, x + 10, ly, Anim.withAlpha(0xFF5A5A6A, e), false);
			}

			int ry = ys[i];
			boolean hovered = inside(mouseX, mouseY, x + 6, ry, SIDE - 12, TAB_H);
			tabHover[i] = Anim.approach(tabHover[i], hovered ? 1f : 0f, Anim.dt * 10f);

			int accent = Anim.accent(i * 0.12f);
			if (i == selected) {
				ctx.fill(x + 6, ry, x + SIDE - 6, ry + TAB_H, Anim.withAlpha(accent, 0.28f * e));
				ctx.fill(x + 6, ry, x + 8, ry + TAB_H, Anim.withAlpha(accent, e));
			}
			ctx.fill(x + 6, ry, x + SIDE - 6, ry + TAB_H, Anim.withAlpha(0xFFFFFFFF, 0.06f * tabHover[i] * e));

			int textColor = i == selected
					? 0xFFFFFFFF
					: Anim.lerpColor(0xFF8A8A9A, 0xFFFFFFFF, tabHover[i]);
			ctx.drawText(tr, cats[i].label, x + 16, ry + 5, Anim.withAlpha(textColor, e), true);
		}

		// obszar glowny
		int mx = mainX();
		int mw = mainW();
		Feature.Category cat = cats[selected];
		ctx.drawText(tr, cat.label, mx, y + 14, Anim.withAlpha(0xFFFFFFFF, e), true);
		ctx.drawText(tr, cat.description, mx, y + 26, Anim.withAlpha(0xFF7A7A8C, e), false);
		ctx.fill(mx, y + 38, mx + mw, y + 39, Anim.withAlpha(0xFF23232F, e));

		List<Feature> mods = Modules.byCategory(cat);
		int colW = colW();
		for (int idx = 0; idx < mods.size(); idx++) {
			Feature f = mods.get(idx);
			int col = idx % 2;
			int row = idx / 2;
			int cx = mx + col * (colW + GAP);
			int cy = y + CARDS_Y + row * (CARD_H + GAP);

			float ca = Anim.ease(Anim.clamp(tabFade * 1.6f - idx * 0.15f)) * e;
			boolean hovered = inside(mouseX, mouseY, cx, cy, colW, CARD_H);
			f.hover = Anim.approach(f.hover, hovered ? 1f : 0f, Anim.dt * 10f);
			if (ca < 0.05f) {
				continue;
			}

			int accent = Anim.accent(idx * 0.1f + selected * 0.12f);
			ctx.fill(cx, cy, cx + colW, cy + CARD_H,
					Anim.withAlpha(Anim.lerpColor(0xFF1A1A24, 0xFF232331, f.hover), ca));
			ctx.fill(cx, cy, cx + 2, cy + CARD_H, Anim.withAlpha(accent, f.anim * ca));

			int nameColor = Anim.lerpColor(0xFFC8C8D4, 0xFFFFFFFF, f.anim);
			ctx.drawText(tr, f.name, cx + 8, cy + 6, Anim.withAlpha(nameColor, ca), true);

			MatrixStack m = ctx.getMatrices();
			m.push();
			m.translate(cx + 8f, cy + 18f, 0f);
			m.scale(0.75f, 0.75f, 1f);
			String desc = tr.trimToWidth(f.description, (int) ((colW - 16 - 30) / 0.75f));
			ctx.drawText(tr, desc, 0, 0, Anim.withAlpha(0xFF7A7A8C, ca), false);
			m.pop();

			int tx = cx + colW - 30;
			int ty = cy + (CARD_H - 12) / 2;
			int track = Anim.lerpColor(0xFF33333F, accent, f.anim);
			ctx.fill(tx, ty, tx + 24, ty + 12, Anim.withAlpha(track, ca));
			int knobX = tx + 2 + Math.round(12f * f.anim);
			ctx.fill(knobX, ty + 2, knobX + 8, ty + 10, Anim.withAlpha(0xFFFFFFFF, ca));
		}

		if (e > 0.1f) {
			String hint = "Right Shift - close";
			ctx.drawText(tr, hint, x + W - 10 - tr.getWidth(hint), y + H - 14,
					Anim.withAlpha(0xFF55556A, e), false);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (closing || button != 0) {
			return super.mouseClicked(mouseX, mouseY, button);
		}
		int x = winX();
		int y = winY();

		Feature.Category[] cats = Feature.Category.values();
		int[] ys = tabYs(cats);
		for (int i = 0; i < cats.length; i++) {
			if (inside(mouseX, mouseY, x + 6, ys[i], SIDE - 12, TAB_H)) {
				if (selected != i) {
					selected = i;
					tabFade = 0f;
				}
				return true;
			}
		}

		List<Feature> mods = Modules.byCategory(cats[selected]);
		int colW = colW();
		for (int idx = 0; idx < mods.size(); idx++) {
			int cx = mainX() + (idx % 2) * (colW + GAP);
			int cy = y + CARDS_Y + (idx / 2) * (CARD_H + GAP);
			if (inside(mouseX, mouseY, cx, cy, colW, CARD_H)) {
				mods.get(idx).toggle();
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT || keyCode == GLFW.GLFW_KEY_ESCAPE) {
			closing = true;
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
}
