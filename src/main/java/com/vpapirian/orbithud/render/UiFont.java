package com.vpapirian.orbithud.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Text drawn with the bundled Inter font (assets/orbithud/font). The menu and editor always use it;
 * HUD modules use it while {@link #hudEnabled} is on and fall back to the Minecraft font otherwise.
 */
public final class UiFont {
	public static final Identifier REGULAR = Identifier.of("orbithud", "ui");
	public static final Identifier BOLD = Identifier.of("orbithud", "ui_bold");

	/** "Smooth font" setting for HUD modules. Saved in config. */
	public static boolean hudEnabled = true;

	private static final Style REGULAR_STYLE = Style.EMPTY.withFont(REGULAR);
	private static final Style BOLD_STYLE = Style.EMPTY.withFont(BOLD);

	private UiFont() {}

	private static TextRenderer tr() {
		return MinecraftClient.getInstance().textRenderer;
	}

	public static MutableText text(String s, boolean bold) {
		return Text.literal(s).setStyle(bold ? BOLD_STYLE : REGULAR_STYLE);
	}

	// ------------------------------------------------------------ menu / editor (always Inter)

	public static int width(String s) {
		return tr().getWidth(text(s, false));
	}

	public static int widthBold(String s) {
		return tr().getWidth(text(s, true));
	}

	public static void draw(DrawContext ctx, String s, int x, int y, int color) {
		ctx.drawText(tr(), text(s, false), x, y, color, false);
	}

	public static void drawBold(DrawContext ctx, String s, int x, int y, int color) {
		ctx.drawText(tr(), text(s, true), x, y, color, false);
	}

	public static void drawCentered(DrawContext ctx, String s, int centerX, int y, int color) {
		draw(ctx, s, centerX - width(s) / 2, y, color);
	}

	/** Width of {@code s} drawn with extra {@code tracking} between letters. */
	public static int widthSpaced(String s, float tracking, boolean bold) {
		float w = 0;
		for (int i = 0; i < s.length(); i++) {
			String ch = String.valueOf(s.charAt(i));
			w += (bold ? widthBold(ch) : width(ch)) + (i < s.length() - 1 ? tracking : 0);
		}
		return Math.round(w);
	}

	/** Letter-spaced text, used for small uppercase labels like "OPTIONS" and "ENABLED". */
	public static void drawSpaced(DrawContext ctx, String s, float x, int y, int color, float tracking, boolean bold) {
		var m = ctx.getMatrices();
		float cx = x;
		for (int i = 0; i < s.length(); i++) {
			String ch = String.valueOf(s.charAt(i));
			m.push();
			m.translate(cx - (int) cx, 0, 0);
			ctx.drawText(tr(), text(ch, bold), (int) cx, y, color, false);
			m.pop();
			cx += (bold ? widthBold(ch) : width(ch)) + tracking;
		}
	}

	public static void drawSpacedCentered(DrawContext ctx, String s, float centerX, int y, int color, float tracking, boolean bold) {
		drawSpaced(ctx, s, centerX - widthSpaced(s, tracking, bold) / 2f, y, color, tracking, bold);
	}

	/** Cuts {@code s} to fit {@code max} pixels, adding an ellipsis when it had to cut. */
	public static String trim(String s, int max) {
		if (width(s) <= max) return s;
		String cut = tr().trimToWidth(text(s, false), Math.max(0, max - width("…"))).getString();
		return cut + "…";
	}

	// ------------------------------------------------------------ HUD (respects the toggle)

	public static int hudWidth(String s) {
		return hudEnabled ? width(s) : tr().getWidth(s);
	}

	public static void hud(DrawContext ctx, String s, int x, int y, int color, boolean shadow) {
		if (hudEnabled) ctx.drawText(tr(), text(s, false), x, y, color, shadow);
		else ctx.drawText(tr(), s, x, y, color, shadow);
	}

	public static String hudTrim(String s, int max) {
		if (!hudEnabled) return tr().trimToWidth(s, max);
		return tr().trimToWidth(text(s, false), Math.max(0, max)).getString();
	}
}
