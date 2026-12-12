package pl.simplecheat;

import net.minecraft.util.math.MathHelper;

/** Male narzedzia do animacji i kolorow. */
public final class Anim {

	/** Czas klatki w sekundach (aktualizowany raz na klatke przez Hud). */
	public static float dt = 0.016f;
	private static long last = System.nanoTime();

	private Anim() {
	}

	public static void tick() {
		long now = System.nanoTime();
		dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
		last = now;
	}

	public static float clamp(float v) {
		return v < 0f ? 0f : Math.min(v, 1f);
	}

	public static float approach(float cur, float target, float step) {
		if (cur < target) {
			return Math.min(target, cur + step);
		}
		return Math.max(target, cur - step);
	}

	/** Ease-out cubic. */
	public static float ease(float t) {
		t = clamp(t);
		float i = 1f - t;
		return 1f - i * i * i;
	}

	/** Mnozy kanal alfa koloru ARGB przez a (0..1). */
	public static int withAlpha(int argb, float a) {
		int al = (int) ((argb >>> 24) * clamp(a));
		return (al << 24) | (argb & 0xFFFFFF);
	}

	public static int lerpColor(int c1, int c2, float t) {
		t = clamp(t);
		int a = (int) (((c1 >>> 24) & 255) + (((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t);
		int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
		int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
		int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/** Plynnie przesuwajacy sie kolor akcentu (tecza w pastelowych odcieniach). */
	public static int accent(float offset) {
		float hue = (((System.currentTimeMillis() % 6000L) / 6000f) + offset) % 1f;
		if (hue < 0f) {
			hue += 1f;
		}
		return 0xFF000000 | MathHelper.hsvToRgb(hue, 0.55f, 1f);
	}
}
