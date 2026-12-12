package pl.simplecheat;

import net.minecraft.client.gui.DrawContext;

/** Logo w formie pikselowej tekstury bedrocka (rysowane proceduralnie, bez plikow). */
public final class Logo {

	private Logo() {
	}

	public static void draw(DrawContext ctx, int x, int y, int size, float alpha) {
		int cell = Math.max(1, size / 8);
		for (int cy = 0; cy < 8; cy++) {
			for (int cx = 0; cx < 8; cx++) {
				int n = ((cx * 73856093) ^ (cy * 19349663) ^ (cx * cy * 83492791)) & 7;
				int g = 0x3A + n * 0x0A;
				int color = 0xFF000000 | (g << 16) | (g << 8) | g;
				ctx.fill(x + cx * cell, y + cy * cell, x + (cx + 1) * cell, y + (cy + 1) * cell,
						Anim.withAlpha(color, alpha));
			}
		}
	}
}
