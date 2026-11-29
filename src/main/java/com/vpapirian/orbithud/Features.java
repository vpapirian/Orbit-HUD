package com.vpapirian.orbithud;

import com.vpapirian.orbithud.hud.SpeedTimer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Quality-of-life features: fullbright, zoom, toggle sprint/sneak, and global HUD options. */
public final class Features {
	// Saved settings
	public static boolean fullbright = false;
	public static boolean hideInF3 = true;
	public static boolean snapToGrid = false;
	public static boolean roundedHud = true;
	public static boolean motionBlur = false;
	public static float motionBlurStrength = 0.5f;

	// Runtime state
	public static boolean sprintToggled = false;
	public static boolean sneakToggled = false;

	private static final double DEFAULT_ZOOM = 4.0;
	private static double zoomTarget = DEFAULT_ZOOM;
	private static double zoomCurrent = 1.0;
	private static long lastFovNanos = System.nanoTime();

	public static KeyBinding zoomKey, fullbrightKey, sprintKey, sneakKey, timerKey, timerResetKey;

	private Features() {}

	public static void register() {
		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.orbithud.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.orbithud"));
		fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.orbithud.fullbright", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.orbithud"));
		sprintKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.orbithud.toggle_sprint", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.orbithud"));
		sneakKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.orbithud.toggle_sneak", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.orbithud"));
		timerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.orbithud.timer", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.orbithud"));
		timerResetKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.orbithud.timer_reset", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.orbithud"));
	}

	public static void tick(MinecraftClient client) {
		while (fullbrightKey.wasPressed()) {
			fullbright = !fullbright;
			notify(client, "Fullbright " + (fullbright ? "on" : "off"));
		}
		while (sprintKey.wasPressed()) {
			sprintToggled = !sprintToggled;
			if (!sprintToggled) release(client, client.options.sprintKey);
			notify(client, "Toggle sprint " + (sprintToggled ? "on" : "off"));
		}
		while (sneakKey.wasPressed()) {
			sneakToggled = !sneakToggled;
			if (!sneakToggled) release(client, client.options.sneakKey);
			notify(client, "Toggle sneak " + (sneakToggled ? "on" : "off"));
		}
		while (timerKey.wasPressed()) {
			SpeedTimer.toggle();
			notify(client, SpeedTimer.running() ? "Timer started" : "Timer paused");
		}
		while (timerResetKey.wasPressed()) {
			SpeedTimer.reset();
			notify(client, "Timer reset");
		}
		if (client.player == null) return;
		if (sprintToggled) client.options.sprintKey.setPressed(true);
		if (sneakToggled) client.options.sneakKey.setPressed(true);
	}

	/** Lets go of a key we were holding down, unless the player is physically holding it. */
	private static void release(MinecraftClient client, KeyBinding binding) {
		InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(binding);
		boolean held = key.getCategory() == InputUtil.Type.KEYSYM && key.getCode() != GLFW.GLFW_KEY_UNKNOWN
				&& InputUtil.isKeyPressed(client.getWindow().getHandle(), key.getCode());
		binding.setPressed(held);
	}

	private static void notify(MinecraftClient client, String message) {
		if (client.player != null) client.player.sendMessage(Text.literal(message), true);
	}

	// ------------------------------------------------------------------ zoom

	public static boolean zooming() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return zoomKey != null && zoomKey.isPressed() && mc.currentScreen == null;
	}

	/** Called from the GameRenderer mixin with vanilla's FOV; returns the zoomed FOV. */
	public static double applyZoom(double fov) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastFovNanos) / 1_000_000_000f);
		lastFovNanos = now;

		boolean on = zooming();
		if (!on) zoomTarget = DEFAULT_ZOOM;
		double target = on ? zoomTarget : 1.0;
		zoomCurrent += (target - zoomCurrent) * (1 - Math.exp(-14 * dt));
		if (Math.abs(zoomCurrent - target) < 0.001) zoomCurrent = target;
		return fov / zoomCurrent;
	}

	/** Scroll while zooming to zoom further in or out. Returns true if the scroll was used. */
	public static boolean onScroll(double vertical) {
		if (!zooming() || vertical == 0) return false;
		zoomTarget = MathHelper.clamp(zoomTarget * (vertical > 0 ? 1.25 : 0.8), 1.5, 50.0);
		return true;
	}
}
