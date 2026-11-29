package com.vpapirian.orbithud.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** A hue/saturation disc, generated once into a texture and drawn with a brightness tint. */
public final class ColorWheel {
	private static final int SIZE = 256;
	private static Identifier texture;

	private ColorWheel() {}

	private static Identifier texture() {
		if (texture != null) return texture;
		NativeImage img = new NativeImage(SIZE, SIZE, true);
		float c = (SIZE - 1) / 2f;
		float radius = SIZE / 2f - 1f;
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				float dx = x - c, dy = y - c;
				float dist = (float) Math.sqrt(dx * dx + dy * dy);
				float a = MathHelper.clamp(radius - dist + 0.5f, 0f, 1f);
				if (a <= 0f) {
					img.setColor(x, y, 0);
					continue;
				}
				float hue = hueAt(dx, dy);
				float sat = Math.min(1f, dist / radius);
				int rgb = MathHelper.hsvToRgb(hue, sat, 1f);
				int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
				int alpha = Math.round(a * 255);
				// NativeImage in 1.21.1 stores ABGR.
				img.setColor(x, y, (alpha << 24) | (b << 16) | (g << 8) | r);
			}
		}
		NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
		tex.setFilter(true, false);
		texture = MinecraftClient.getInstance().getTextureManager().registerDynamicTexture("orbithud_color_wheel", tex);
		return texture;
	}

	/** Hue (0..1) for an offset from the wheel center; red points right, going counter-clockwise. */
	public static float hueAt(float dx, float dy) {
		float angle = (float) Math.atan2(-dy, dx);
		float hue = angle / (float) (Math.PI * 2);
		return hue < 0 ? hue + 1 : hue;
	}

	/** Draws the disc at (x, y) with the given diameter, darkened to {@code value}. */
	public static void draw(DrawContext ctx, int x, int y, int size, float value) {
		Identifier id = texture();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		float v = 0.08f + 0.92f * value;
		ctx.setShaderColor(v, v, v, 1f);
		ctx.drawTexture(id, x, y, size, size, 0, 0, SIZE, SIZE, SIZE, SIZE);
		ctx.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
}
