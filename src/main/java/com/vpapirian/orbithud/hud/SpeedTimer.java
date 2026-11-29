package com.vpapirian.orbithud.hud;

/**
 * Stopwatch state for the Timer module. Kept outside the module so switching layout profiles
 * (which recreates modules) doesn't reset a run in progress.
 */
public final class SpeedTimer {
	private static long accumulatedNanos;
	private static long startedAt = -1;
	/** Waiting for the player to move before starting ("Auto start on move"). */
	public static boolean armed = false;
	/** A countdown already played its finish sound. */
	public static boolean finishedNotified = false;

	private SpeedTimer() {}

	public static boolean running() {
		return startedAt >= 0;
	}

	public static void start() {
		if (!running()) startedAt = System.nanoTime();
		armed = false;
	}

	public static void pause() {
		if (running()) {
			accumulatedNanos += System.nanoTime() - startedAt;
			startedAt = -1;
		}
	}

	public static void toggle() {
		if (running()) pause();
		else start();
	}

	public static void reset() {
		accumulatedNanos = 0;
		startedAt = -1;
		finishedNotified = false;
	}

	public static long elapsedMillis() {
		long n = accumulatedNanos + (running() ? System.nanoTime() - startedAt : 0);
		return n / 1_000_000L;
	}

	/** h:mm:ss.mmm (hours only when needed). */
	public static String format(long millis, boolean showMillis) {
		long ms = Math.max(0, millis);
		long h = ms / 3_600_000, m = ms / 60_000 % 60, s = ms / 1000 % 60, milli = ms % 1000;
		String base = h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%d:%02d", m, s);
		return showMillis ? base + String.format(".%03d", milli) : base;
	}
}
