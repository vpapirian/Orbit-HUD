package com.vpapirian.orbithud.hud;

import com.vpapirian.orbithud.Features;
import com.vpapirian.orbithud.render.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base class for every HUD element. Subclasses draw at (0, 0) in {@link #render}
 * and set {@link #width}/{@link #height}; position and scale are applied here.
 */
public abstract class HudModule {
	protected static final MinecraftClient mc = MinecraftClient.getInstance();

	/** Sentinel: center on this axis until the player moves it. */
	public static final int CENTER = -1;

	public final String id;
	public final String name;

	public boolean enabled = true;
	public int x, y;
	public int textColor = 0xFFFFFFFF;
	public int backgroundColor = 0x70000000;
	public boolean chroma = false;
	public float scale = 1.0f;

	/** Per-module on/off options, shown as toggles in the mod menu and saved to config. */
	public final Map<String, Boolean> flags = new LinkedHashMap<>();

	/** Range and step for a numeric option, shown as a slider in the mod menu. */
	public record ValueRange(double min, double max, double step, String unit) {}

	/** Per-module numeric options (see {@link #defineValue}). */
	public final Map<String, Double> values = new LinkedHashMap<>();
	public final Map<String, ValueRange> valueRanges = new LinkedHashMap<>();

	protected int width = 40;
	protected int height = 16;

	/** Where the module was actually drawn last frame (after centering/clamping). */
	public int renderX, renderY;

	protected HudModule(String id, String name, int x, int y) {
		this(id, name, x, y, true);
	}

	protected HudModule(String id, String name, int x, int y, boolean enabled) {
		this.id = id;
		this.name = name;
		this.x = x;
		this.y = y;
		this.enabled = enabled;
	}

	/** Called every client tick while enabled. */
	public void tick() {}

	/**
	 * Draw the module at (0, 0). When {@code preview} is true (mod menu / layout editor),
	 * draw placeholder data if there is nothing real to show.
	 */
	protected abstract void render(DrawContext ctx, boolean preview);

	public final void draw(DrawContext ctx, boolean preview, int atX, int atY) {
		renderX = atX;
		renderY = atY;
		MatrixStack m = ctx.getMatrices();
		m.push();
		m.translate(atX, atY, 0);
		m.scale(scale, scale, 1f);
		render(ctx, preview);
		m.pop();
	}

	/** Copies every user-editable setting from another module of the same kind. */
	public void copyFrom(HudModule other) {
		enabled = other.enabled;
		x = other.x;
		y = other.y;
		textColor = other.textColor;
		backgroundColor = other.backgroundColor;
		chroma = other.chroma;
		scale = other.scale;
		flags.clear();
		flags.putAll(other.flags);
		values.clear();
		values.putAll(other.values);
	}

	/** A fresh instance with default settings (modules have no-arg constructors). */
	public HudModule createDefault() {
		try {
			return getClass().getDeclaredConstructor().newInstance();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Module " + id + " needs a no-arg constructor", e);
		}
	}

	/** Text color, with chroma applied. */
	public int color() {
		return chroma ? ColorUtil.chroma(textColor) : textColor;
	}

	public int getScaledWidth() {
		return Math.max(1, Math.round(width * scale));
	}

	public int getScaledHeight() {
		return Math.max(1, Math.round(height * scale));
	}

	public boolean flag(String key) {
		return flags.getOrDefault(key, false);
	}

	protected void defineFlag(String key, boolean defaultValue) {
		flags.putIfAbsent(key, defaultValue);
	}

	public double value(String key) {
		return values.getOrDefault(key, 0.0);
	}

	protected void defineValue(String key, double defaultValue, double min, double max, double step, String unit) {
		values.putIfAbsent(key, defaultValue);
		valueRanges.put(key, new ValueRange(min, max, step, unit));
	}

	protected void drawBackground(DrawContext ctx) {
		if (!flag("Hide background")) box(ctx, 0, 0, width, height, backgroundColor);
	}

	/** A filled box, with smooth rounded corners when the global "Rounded HUD" option is on. */
	protected static void box(DrawContext ctx, int x, int y, int w, int h, int color) {
		if (Features.roundedHud) Draw.roundRect(ctx, x, y, w, h, Math.min(4f, Math.min(w, h) / 3f), color);
		else ctx.fill(x, y, x + w, y + h, color);
	}
}
