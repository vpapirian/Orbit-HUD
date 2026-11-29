package com.vpapirian.orbithud.hud;

import net.minecraft.util.math.MathHelper;

/** Helpers for ARGB ints. */
public final class ColorUtil {
	private ColorUtil() {}

	/** Rainbow color that cycles over time, keeping the alpha of {@code base}. */
	public static int chroma(int base) {
		float hue = (System.currentTimeMillis() % 3000L) / 3000f;
		int rgb = MathHelper.hsvToRgb(hue, 0.7f, 1f);
		return (base & 0xFF000000) | (rgb & 0x00FFFFFF);
	}

	/** Red (0 hp) to green (full hp). */
	public static int health(float fraction) {
		float f = MathHelper.clamp(fraction, 0f, 1f);
		return 0xFF000000 | (MathHelper.hsvToRgb(f / 3f, 0.85f, 0.95f) & 0x00FFFFFF);
	}

	/** Channel shifts: alpha 24, red 16, green 8, blue 0. */
	public static int channel(int color, int shift) {
		return (color >>> shift) & 0xFF;
	}

	public static int withChannel(int color, int shift, int value) {
		int v = MathHelper.clamp(value, 0, 255);
		return (color & ~(0xFF << shift)) | (v << shift);
	}

	public static int withAlpha(int color, int alpha) {
		return withChannel(color, 24, alpha);
	}

	/** ARGB to {hue, saturation, value}, each 0..1. */
	public static float[] toHsv(int color) {
		float r = channel(color, 16) / 255f, g = channel(color, 8) / 255f, b = channel(color, 0) / 255f;
		float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h = 0;
		if (d > 0) {
			if (max == r) h = ((g - b) / d) % 6f;
			else if (max == g) h = (b - r) / d + 2f;
			else h = (r - g) / d + 4f;
			h /= 6f;
			if (h < 0) h += 1f;
		}
		return new float[] {h, max == 0 ? 0 : d / max, max};
	}

	public static int fromHsv(float h, float s, float v, int alpha) {
		int rgb = MathHelper.hsvToRgb(((h % 1f) + 1f) % 1f, MathHelper.clamp(s, 0f, 1f), MathHelper.clamp(v, 0f, 1f));
		return (MathHelper.clamp(alpha, 0, 255) << 24) | (rgb & 0x00FFFFFF);
	}

	public static String hex(int color) {
		return String.format("#%06X", color & 0xFFFFFF);
	}
}
