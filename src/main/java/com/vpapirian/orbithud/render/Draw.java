package com.vpapirian.orbithud.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/**
 * Anti-aliased shapes drawn in real screen pixels instead of GUI pixels, so corners and circles
 * stay smooth at any GUI scale. All coordinates are GUI units (floats are fine).
 */
public final class Draw {
	private Draw() {}

	private static float pixels() {
		return (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
	}

	public static int alpha(int color, float factor) {
		int a = Math.round(((color >>> 24) & 0xFF) * MathHelper.clamp(factor, 0f, 1f));
		return (a << 24) | (color & 0x00FFFFFF);
	}

	public static int lerpColor(int a, int b, float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		int r = 0;
		for (int shift = 0; shift <= 24; shift += 8) {
			int ca = (a >>> shift) & 0xFF, cb = (b >>> shift) & 0xFF;
			r |= Math.round(ca + (cb - ca) * t) << shift;
		}
		return r;
	}

	/** How far the rounded edge is inset at row center {@code yc}, or -1 if the row is outside. */
	private static float inset(float yc, float top, float height, float radius) {
		if (yc < top || yc > top + height) return -1;
		float dy;
		if (yc < top + radius) dy = top + radius - yc;
		else if (yc > top + height - radius) dy = yc - (top + height - radius);
		else return 0;
		return radius - (float) Math.sqrt(Math.max(0, radius * radius - dy * dy));
	}

	/** Fills [l, r) on rows [y0, y1) with soft edge pixels. */
	private static void span(DrawContext ctx, float l, float r, int y0, int y1, int color, float cov) {
		if (r <= l || cov <= 0) return;
		int li = MathHelper.ceil(l);
		int ri = MathHelper.floor(r);
		if (li > ri) {
			int px = MathHelper.floor(l);
			ctx.fill(px, y0, px + 1, y1, alpha(color, cov * (r - l)));
			return;
		}
		if (ri > li) ctx.fill(li, y0, ri, y1, alpha(color, cov));
		float lc = li - l;
		if (lc > 0.01f) ctx.fill(li - 1, y0, li, y1, alpha(color, cov * lc));
		float rc = r - ri;
		if (rc > 0.01f) ctx.fill(ri, y0, ri + 1, y1, alpha(color, cov * rc));
	}

	public static void roundRect(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
		float k = pixels();
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2f));
		float X = x * k, Y = y * k, W = w * k, H = h * k, R = r * k;

		MatrixStack m = ctx.getMatrices();
		m.push();
		m.scale(1f / k, 1f / k, 1f);
		int top = MathHelper.floor(Y);
		int bottom = MathHelper.ceil(Y + H);
		int midStart = MathHelper.ceil(Y + R);
		int midEnd = MathHelper.floor(Y + H - R);
		for (int py = top; py < bottom; py++) {
			if (py >= midStart && py < midEnd) {
				span(ctx, X, X + W, midStart, midEnd, color, 1f);
				py = midEnd - 1;
				continue;
			}
			float cov = Math.min(py + 1, Y + H) - Math.max(py, Y);
			float yc = MathHelper.clamp(py + 0.5f, Y, Y + H);
			float in = inset(yc, Y, H, R);
			if (in < 0) continue;
			span(ctx, X + in, X + W - in, py, py + 1, color, cov);
		}
		m.pop();
	}

	/** Rounded outline of the given thickness, drawn inside the bounds. */
	public static void outline(DrawContext ctx, float x, float y, float w, float h, float r, float t, int color) {
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
		float k = pixels();
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2f));
		float X = x * k, Y = y * k, W = w * k, H = h * k, R = r * k, T = Math.max(1f, t * k);
		float iX = X + T, iY = Y + T, iW = W - 2 * T, iH = H - 2 * T, iR = Math.max(0, R - T);

		MatrixStack m = ctx.getMatrices();
		m.push();
		m.scale(1f / k, 1f / k, 1f);
		int top = MathHelper.floor(Y);
		int bottom = MathHelper.ceil(Y + H);
		for (int py = top; py < bottom; py++) {
			float cov = Math.min(py + 1, Y + H) - Math.max(py, Y);
			float yc = MathHelper.clamp(py + 0.5f, Y, Y + H);
			float out = inset(yc, Y, H, R);
			if (out < 0) continue;
			float inn = iW > 0 && iH > 0 ? inset(py + 0.5f, iY, iH, iR) : -1;
			if (inn < 0) {
				span(ctx, X + out, X + W - out, py, py + 1, color, cov);
			} else {
				span(ctx, X + out, iX + inn, py, py + 1, color, cov);
				span(ctx, iX + iW - inn, X + W - out, py, py + 1, color, cov);
			}
		}
		m.pop();
	}

	public static void circle(DrawContext ctx, float cx, float cy, float radius, int color) {
		roundRect(ctx, cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
	}

	/** Soft shadow around a rounded rect. */
	public static void shadow(DrawContext ctx, float x, float y, float w, float h, float r, float size, int color) {
		int layers = Math.max(1, Math.round(size));
		int layer = alpha(color, 1f / layers);
		for (int i = layers; i >= 1; i--) {
			roundRect(ctx, x - i, y - i + 1, w + 2 * i, h + 2 * i, r + i, layer);
		}
	}

	/** Left-to-right gradient. */
	public static void hGradient(DrawContext ctx, float x, float y, float w, float h, int left, int right) {
		float k = pixels();
		int x0 = Math.round(x * k), x1 = Math.round((x + w) * k);
		int y0 = Math.round(y * k), y1 = Math.round((y + h) * k);
		MatrixStack m = ctx.getMatrices();
		m.push();
		m.scale(1f / k, 1f / k, 1f);
		int n = Math.max(1, x1 - x0);
		for (int i = 0; i < n; i++) {
			ctx.fill(x0 + i, y0, x0 + i + 1, y1, lerpColor(left, right, n == 1 ? 0 : i / (float) (n - 1)));
		}
		m.pop();
	}

	/** Grey checkerboard, used behind colors that have transparency. */
	public static void checker(DrawContext ctx, int x, int y, int w, int h, int cell) {
		for (int cy = 0; cy < h; cy += cell) {
			for (int cx = 0; cx < w; cx += cell) {
				boolean dark = ((cx / cell) + (cy / cell)) % 2 == 0;
				ctx.fill(x + cx, y + cy, x + Math.min(w, cx + cell), y + Math.min(h, cy + cell),
						dark ? 0xFF8A8A8A : 0xFFC8C8C8);
			}
		}
	}
}
