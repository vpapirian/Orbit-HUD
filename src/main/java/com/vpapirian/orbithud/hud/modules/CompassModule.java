package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.HudModule;
import com.vpapirian.orbithud.render.UiFont;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** A horizontal compass strip that scrolls as you turn. */
public class CompassModule extends HudModule {
	private static final int W = 150;
	private static final float VIEW = 90f; // degrees visible across the strip
	private static final String[] LABELS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	public CompassModule() {
		super("compass", "Compass", CENTER, 22, false);
		width = W;
		height = 20;
		defineFlag("Show degrees", true);
		defineFlag("Hide background", false);
	}

	@Override
	protected void render(DrawContext ctx, boolean preview) {
		if (mc.player == null) return;
		boolean degrees = flag("Show degrees");
		width = W;
		height = degrees ? 28 : 20;
		drawBackground(ctx);

		// Minecraft yaw 0 faces south; turn it into a compass heading where north is 0.
		float heading = MathHelper.wrapDegrees(mc.player.getYaw() + 180f);
		if (heading < 0) heading += 360f;
		float pxPerDeg = W / VIEW;
		int center = W / 2;
		int col = color();

		int first = (int) Math.floor((heading - VIEW / 2) / 15f) * 15;
		for (int d = first; d <= heading + VIEW / 2; d += 15) {
			float x = center + (d - heading) * pxPerDeg;
			if (x < 3 || x > W - 3) continue;
			int norm = Math.floorMod(d, 360);
			// Fade marks toward the edges.
			float edge = 1f - Math.abs(x - center) / (W / 2f);
			int c = (Math.round(255 * MathHelper.clamp(edge * 1.6f, 0f, 1f)) << 24) | (col & 0xFFFFFF);
			if (norm % 45 == 0) {
				String label = LABELS[norm / 45];
				UiFont.hud(ctx, label, Math.round(x) - UiFont.hudWidth(label) / 2, 6, c, true);
			} else {
				ctx.fill(Math.round(x), 8, Math.round(x) + 1, 12, c);
			}
		}
		ctx.fill(center, 1, center + 1, 4, col);
		if (degrees) {
			String deg = Math.round(heading) % 360 + "°";
			UiFont.hud(ctx, deg, center - UiFont.hudWidth(deg) / 2, 17, 0xFFAAAAAA, true);
		}
	}
}
