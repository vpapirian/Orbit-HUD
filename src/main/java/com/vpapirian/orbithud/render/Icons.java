package com.vpapirian.orbithud.render;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Simple anti-aliased vector icons for the mod menu cards, drawn centered on (cx, cy), about 22 units tall. */
public final class Icons {
	private Icons() {}

	public static void draw(DrawContext ctx, String id, float cx, float cy, int c) {
		switch (id) {
			case "keystrokes" -> {
				key(ctx, cx - 3, cy - 9, c);
				key(ctx, cx - 11, cy - 1, c);
				key(ctx, cx - 3, cy - 1, c);
				key(ctx, cx + 5, cy - 1, c);
				Draw.roundRect(ctx, cx - 11, cy + 7, 22, 3, 1.5f, c);
			}
			case "cps" -> {
				Draw.outline(ctx, cx - 6, cy - 10, 12, 20, 6, 1.6f, c);
				Draw.roundRect(ctx, cx - 0.8f, cy - 10, 1.6f, 7, 0.8f, c);
				Draw.roundRect(ctx, cx - 6, cy - 3.8f, 12, 1.6f, 0.8f, c);
			}
			case "fps" -> {
				Draw.outline(ctx, cx - 11, cy - 9, 22, 15, 2, 1.6f, c);
				Draw.roundRect(ctx, cx - 1, cy + 6, 2, 3, 0, c);
				Draw.roundRect(ctx, cx - 6, cy + 9, 12, 1.8f, 0.9f, c);
				Draw.roundRect(ctx, cx - 7, cy - 1, 3, 4, 0.5f, c);
				Draw.roundRect(ctx, cx - 2, cy - 4, 3, 7, 0.5f, c);
				Draw.roundRect(ctx, cx + 3, cy - 6, 3, 9, 0.5f, c);
			}
			case "ping" -> {
				for (int i = 0; i < 4; i++) {
					float h = 6 + i * 4;
					Draw.roundRect(ctx, cx - 11 + i * 6, cy + 9 - h, 4.5f, h, 1, c);
				}
			}
			case "coords" -> {
				Draw.outline(ctx, cx - 8, cy - 8, 16, 16, 8, 1.6f, c);
				Draw.roundRect(ctx, cx - 0.8f, cy - 11, 1.6f, 22, 0.8f, c);
				Draw.roundRect(ctx, cx - 11, cy - 0.8f, 22, 1.6f, 0.8f, c);
				Draw.circle(ctx, cx, cy, 2.2f, c);
			}
			case "minimap" -> {
				Draw.outline(ctx, cx - 10, cy - 10, 20, 20, 3, 1.6f, c);
				rot(ctx, cx, cy - 1, 45, () -> Draw.roundRect(ctx, -3, -3, 6, 6, 0.8f, c));
				Draw.roundRect(ctx, cx - 1, cy + 1, 2, 5, 1, c);
			}
			case "armor" -> {
				Draw.roundRect(ctx, cx - 8, cy - 10, 16, 12, 2, c);
				rot(ctx, cx, cy + 2, 45, () -> Draw.roundRect(ctx, -5.6f, -5.6f, 11.2f, 11.2f, 1.5f, c));
			}
			case "potions" -> {
				Draw.circle(ctx, cx, cy + 3, 7.5f, c);
				Draw.roundRect(ctx, cx - 2.5f, cy - 10, 5, 8, 1, c);
				Draw.roundRect(ctx, cx - 4, cy - 11, 8, 2.5f, 1.2f, c);
			}
			case "target" -> heart(ctx, cx, cy, c);
			case "bossbar" -> {
				Draw.circle(ctx, cx, cy - 5, 4, c);
				Draw.outline(ctx, cx - 12, cy + 2, 24, 7, 3.5f, 1.4f, c);
				Draw.roundRect(ctx, cx - 10.5f, cy + 3.5f, 13, 4, 2, c);
			}
			case "sprint" -> {
				chevron(ctx, cx - 5, cy, c);
				chevron(ctx, cx + 4, cy, c);
			}
			case "speed" -> {
				Draw.outline(ctx, cx - 10, cy - 10, 20, 20, 10, 1.6f, c);
				rot(ctx, cx, cy, -40, () -> Draw.roundRect(ctx, -1, -8, 2, 9, 1, c));
				Draw.circle(ctx, cx, cy, 2, c);
			}
			case "compass" -> {
				Draw.outline(ctx, cx - 10, cy - 10, 20, 20, 10, 1.6f, c);
				rot(ctx, cx, cy, 45, () -> {
					Draw.roundRect(ctx, -2.2f, -2.2f, 4.4f, 4.4f, 0.5f, c);
					Draw.roundRect(ctx, -6, -6, 5, 5, 1, c);
				});
			}
			case "clock" -> {
				Draw.outline(ctx, cx - 10, cy - 10, 20, 20, 10, 1.6f, c);
				Draw.roundRect(ctx, cx - 0.8f, cy - 7, 1.6f, 7.8f, 0.8f, c);
				Draw.roundRect(ctx, cx - 0.8f, cy - 0.8f, 6, 1.6f, 0.8f, c);
			}
			case "day" -> {
				Draw.circle(ctx, cx, cy, 5, c);
				for (int i = 0; i < 8; i++) {
					int a = i * 45;
					rot(ctx, cx, cy, a, () -> Draw.roundRect(ctx, -0.9f, -11, 1.8f, 3.5f, 0.9f, c));
				}
			}
			case "biome" -> {
				Draw.circle(ctx, cx, cy - 4, 7, c);
				Draw.circle(ctx, cx - 5, cy, 4.5f, c);
				Draw.circle(ctx, cx + 5, cy, 4.5f, c);
				Draw.roundRect(ctx, cx - 1.5f, cy + 2, 3, 9, 1, c);
			}
			case "combo" -> {
				rot(ctx, cx, cy, 20, () -> {
					Draw.roundRect(ctx, -1.5f, -11, 3, 12, 1, c);
					Draw.roundRect(ctx, -1.5f, 2, 3, 9, 1, c);
				});
				rot(ctx, cx, cy, -70, () -> Draw.roundRect(ctx, -1.5f, -6, 3, 12, 1, c));
			}
			case "reach" -> {
				Draw.circle(ctx, cx - 9, cy, 3, c);
				for (int i = 0; i < 3; i++) Draw.roundRect(ctx, cx - 4 + i * 4, cy - 0.8f, 2.5f, 1.6f, 0.8f, c);
				Draw.outline(ctx, cx + 6, cy - 4, 8, 8, 4, 1.6f, c);
			}
			case "items" -> {
				Draw.outline(ctx, cx - 10, cy - 8, 20, 17, 2, 1.6f, c);
				Draw.roundRect(ctx, cx - 10, cy - 2, 20, 1.6f, 0, c);
				Draw.roundRect(ctx, cx - 2, cy - 4, 4, 5, 1, c);
			}
			case "general" -> gear(ctx, cx, cy, 1.6f, c);
			default -> Draw.outline(ctx, cx - 9, cy - 9, 18, 18, 4, 1.6f, c);
		}
	}

	/** Settings gear; {@code s} scales it (1 = about 12 units wide). */
	public static void gear(DrawContext ctx, float cx, float cy, float s, int c) {
		for (int i = 0; i < 8; i++) {
			rot(ctx, cx, cy, i * 45, () -> Draw.roundRect(ctx, -1.3f * s, -6 * s, 2.6f * s, 3 * s, 0.6f * s, c));
		}
		Draw.outline(ctx, cx - 4.4f * s, cy - 4.4f * s, 8.8f * s, 8.8f * s, 4.4f * s, 1.7f * s, c);
	}

	/**
	 * The Orbit logo: a tilted white "O", a purple orbit ring sweeping across it, and a
	 * four-point sparkle at the top right. About 26 x 20 units, centered on (cx, cy).
	 */
	public static void logo(DrawContext ctx, float cx, float cy, int ring, int orbit) {
		MatrixStack m = ctx.getMatrices();

		// Soft glow behind the mark.
		Draw.circle(ctx, cx, cy, 11, Draw.alpha(orbit, 0.12f));

		// The "O": a slightly tall ellipse leaning right.
		m.push();
		m.translate(cx, cy, 0);
		m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-22));
		m.scale(1f, 1.12f, 1f);
		Draw.outline(ctx, -7.5f, -7.5f, 15, 15, 7.5f, 2.6f, ring);
		m.pop();

		// The orbit: a flat ellipse, thick at the front and tapering at the ends.
		m.push();
		m.translate(cx, cy + 0.5f, 0);
		m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-17));
		m.scale(1f, 0.24f, 1f);
		Draw.outline(ctx, -13, -13, 26, 26, 13, 2.2f, orbit);
		m.pop();
		// Bright highlight where the orbit passes in front of the O.
		rot(ctx, cx + 3.5f, cy + 0.6f, -17, () -> Draw.roundRect(ctx, -3, -0.7f, 6, 1.4f, 0.7f, Draw.alpha(ring, 0.85f)));

		sparkle(ctx, cx + 10.5f, cy - 8.5f, 3.4f, ring);
	}

	/** Four-point star with radius {@code r}. */
	public static void sparkle(DrawContext ctx, float cx, float cy, float r, int c) {
		Draw.roundRect(ctx, cx - 0.55f, cy - r, 1.1f, r * 2, 0.55f, c);
		Draw.roundRect(ctx, cx - r * 0.75f, cy - 0.55f, r * 1.5f, 1.1f, 0.55f, c);
		rot(ctx, cx, cy, 45, () -> Draw.roundRect(ctx, -r * 0.28f, -r * 0.28f, r * 0.56f, r * 0.56f, 0.3f, c));
	}

	private static void key(DrawContext ctx, float x, float y, int c) {
		Draw.outline(ctx, x, y, 6.5f, 6.5f, 1.5f, 1.4f, c);
	}

	private static void heart(DrawContext ctx, float cx, float cy, int c) {
		Draw.circle(ctx, cx - 4.6f, cy - 3.5f, 5.4f, c);
		Draw.circle(ctx, cx + 4.6f, cy - 3.5f, 5.4f, c);
		rot(ctx, cx, cy + 1.2f, 45, () -> Draw.roundRect(ctx, -6.4f, -6.4f, 12.8f, 12.8f, 1.5f, c));
	}

	private static void chevron(DrawContext ctx, float cx, float cy, int c) {
		rot(ctx, cx, cy - 4, 45, () -> Draw.roundRect(ctx, -1.5f, -5.5f, 3, 11, 1.5f, c));
		rot(ctx, cx, cy + 4, -45, () -> Draw.roundRect(ctx, -1.5f, -5.5f, 3, 11, 1.5f, c));
	}

	private static void rot(DrawContext ctx, float cx, float cy, float deg, Runnable draw) {
		MatrixStack m = ctx.getMatrices();
		m.push();
		m.translate(cx, cy, 0);
		m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(deg));
		draw.run();
		m.pop();
	}
}
