package com.vpapirian.orbithud.hud;

import com.vpapirian.orbithud.render.UiFont;
import net.minecraft.client.gui.DrawContext;

/** A module that shows one line of text in a box (FPS, CPS, ping, coords...). */
public abstract class TextModule extends HudModule {

	protected TextModule(String id, String name, int x, int y) {
		this(id, name, x, y, true);
	}

	protected TextModule(String id, String name, int x, int y, boolean enabled) {
		super(id, name, x, y, enabled);
		defineFlag("Text shadow", true);
		defineFlag("Hide background", false);
	}

	/** The line to show, or null/empty to draw nothing this frame. */
	protected abstract String text(boolean preview);

	@Override
	protected void render(DrawContext ctx, boolean preview) {
		if (mc.player == null) return;
		String t = text(preview);
		if (t == null || t.isEmpty()) {
			width = 40;
			height = 17;
			return;
		}
		width = UiFont.hudWidth(t) + 10;
		height = 17;
		drawBackground(ctx);
		UiFont.hud(ctx, t, 5, 5, color(), flag("Text shadow"));
	}
}
