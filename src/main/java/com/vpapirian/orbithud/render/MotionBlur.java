package com.vpapirian.orbithud.render;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import com.vpapirian.orbithud.Features;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Frame-blending motion blur. After the world is drawn, the previous frame is laid over it at
 * {@link Features#motionBlurStrength} opacity, then the result is saved for the next frame.
 * Only the world is blurred; the HUD and menus are drawn afterwards and stay sharp.
 */
public final class MotionBlur {
	private static Framebuffer previous;
	private static boolean hasPrevious;

	private MotionBlur() {}

	public static void afterWorld() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Features.motionBlur) {
			hasPrevious = false;
			return;
		}
		Framebuffer main = mc.getFramebuffer();
		int w = main.textureWidth, h = main.textureHeight;
		if (previous == null || previous.textureWidth != w || previous.textureHeight != h) {
			if (previous != null) previous.delete();
			previous = new SimpleFramebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
			previous.setTexFilter(GlConst.GL_LINEAR);
			hasPrevious = false;
		}

		if (hasPrevious) blendPrevious(main, w, h);

		// Save this (already blended) frame for the next one.
		GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.fbo);
		GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, previous.fbo);
		GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GlConst.GL_COLOR_BUFFER_BIT, GlConst.GL_NEAREST);
		main.beginWrite(true);
		hasPrevious = true;
	}

	private static void blendPrevious(Framebuffer main, int w, int h) {
		main.beginWrite(true);
		Matrix4f oldProjection = RenderSystem.getProjectionMatrix();
		VertexSorter oldSorter = RenderSystem.getVertexSorting();
		RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, w, h, 0, 1000f, 3000f), VertexSorter.BY_Z);
		Matrix4fStack view = RenderSystem.getModelViewStack();
		view.pushMatrix();
		view.identity();
		view.translate(0f, 0f, -2000f);
		RenderSystem.applyModelViewMatrix();

		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionTexProgram);
		RenderSystem.setShaderTexture(0, previous.getColorAttachment());
		RenderSystem.setShaderColor(1f, 1f, 1f, Math.max(0.1f, Math.min(0.9f, Features.motionBlurStrength)));

		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
		// Framebuffer textures are bottom-up, so flip V.
		b.vertex(0, h, 0).texture(0, 0);
		b.vertex(w, h, 0).texture(1, 0);
		b.vertex(w, 0, 0).texture(1, 1);
		b.vertex(0, 0, 0).texture(0, 1);
		BufferRenderer.drawWithGlobalProgram(b.end());

		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		view.popMatrix();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(oldProjection, oldSorter);
	}
}
