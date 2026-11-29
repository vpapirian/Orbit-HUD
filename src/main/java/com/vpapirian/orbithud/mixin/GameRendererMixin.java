package com.vpapirian.orbithud.mixin;

import com.vpapirian.orbithud.Features;
import com.vpapirian.orbithud.render.MotionBlur;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom (narrows the world FOV, not the hand, while the zoom key is held) and motion blur. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void orbithud$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
		if (changingFov) cir.setReturnValue(Features.applyZoom(cir.getReturnValue()));
	}

	/** Motion blur runs right after the world (and hand) are drawn, before the HUD. */
	@Inject(method = "renderWorld", at = @At("TAIL"))
	private void orbithud$motionBlur(RenderTickCounter tickCounter, CallbackInfo ci) {
		MotionBlur.afterWorld();
	}
}
