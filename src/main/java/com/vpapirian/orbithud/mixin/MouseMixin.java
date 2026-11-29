package com.vpapirian.orbithud.mixin;

import com.vpapirian.orbithud.Features;
import com.vpapirian.orbithud.hud.CpsTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
	/** Records every mouse press while in-game so CPS is exact (not tick-limited). */
	@Inject(method = "onMouseButton", at = @At("HEAD"))
	private void orbithud$onMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (action == GLFW.GLFW_PRESS && mc.currentScreen == null && window == mc.getWindow().getHandle()) {
			CpsTracker.click(button);
		}
	}

	/** Scrolling while zoomed changes the zoom level instead of the hotbar slot. */
	@Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
	private void orbithud$onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (window == mc.getWindow().getHandle() && Features.onScroll(vertical)) ci.cancel();
	}
}
