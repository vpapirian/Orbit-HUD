package com.vpapirian.orbithud.render;

import java.util.HashMap;
import java.util.Map;

/**
 * Frame-rate independent easing for UI state (hover glow, toggle knobs, key presses).
 * Each key remembers when it was last updated, so callers never need a per-frame hook.
 */
public final class Anim {
	private static final class State {
		float value;
		long nanos;
	}

	private static final Map<String, State> VALUES = new HashMap<>();

	private Anim() {}

	/** Moves the value stored under {@code key} toward {@code target}; higher speed is snappier. */
	public static float to(String key, float target, float speed) {
		long now = System.nanoTime();
		State s = VALUES.get(key);
		if (s == null) {
			s = new State();
			s.value = target;
			s.nanos = now;
			VALUES.put(key, s);
			return target;
		}
		float dt = Math.min(0.1f, (now - s.nanos) / 1_000_000_000f);
		s.nanos = now;
		s.value += (target - s.value) * (1f - (float) Math.exp(-speed * dt));
		if (Math.abs(s.value - target) < 0.001f) s.value = target;
		return s.value;
	}

	public static void set(String key, float value) {
		State s = VALUES.computeIfAbsent(key, k -> new State());
		s.value = value;
		s.nanos = System.nanoTime();
	}

	public static float easeOutCubic(float t) {
		float f = 1f - Math.max(0f, Math.min(1f, t));
		return 1f - f * f * f;
	}
}
