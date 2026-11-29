package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.SpeedTimer;
import com.vpapirian.orbithud.hud.TextModule;
import net.minecraft.sound.SoundEvents;

/**
 * Stopwatch or countdown for speedruns and challenges. Control it with the Start/Pause and
 * Reset keybinds, or the buttons in the mod menu.
 */
public class TimerModule extends TextModule {
	public TimerModule() {
		super("timer", "Timer", CENTER, 40, false);
		defineFlag("Countdown", false);
		defineFlag("Show milliseconds", true);
		defineFlag("Auto start on move", false);
		defineFlag("Show label", true);
		defineValue("Countdown minutes", 10, 1, 120, 1, "min");
	}

	private long remainingMillis() {
		return Math.round(value("Countdown minutes") * 60_000) - SpeedTimer.elapsedMillis();
	}

	@Override
	public void tick() {
		var p = mc.player;
		if (p == null) return;
		if (flag("Auto start on move") && !SpeedTimer.running() && SpeedTimer.elapsedMillis() == 0) {
			boolean moved = p.getX() != p.prevX || p.getZ() != p.prevZ || p.getY() != p.prevY;
			if (moved) SpeedTimer.start();
		}
		if (flag("Countdown") && SpeedTimer.running() && remainingMillis() <= 0) {
			SpeedTimer.pause();
			if (!SpeedTimer.finishedNotified) {
				SpeedTimer.finishedNotified = true;
				p.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1f, 1.2f);
			}
		}
	}

	@Override
	protected String text(boolean preview) {
		boolean millis = flag("Show milliseconds");
		String time = flag("Countdown")
				? SpeedTimer.format(remainingMillis(), millis)
				: SpeedTimer.format(SpeedTimer.elapsedMillis(), millis);
		return flag("Show label") ? "Timer: " + time : time;
	}

	@Override
	public int color() {
		// Red when a countdown has run out, otherwise dimmed while paused.
		if (flag("Countdown") && remainingMillis() <= 0) return 0xFFFF5555;
		int c = super.color();
		if (!SpeedTimer.running() && SpeedTimer.elapsedMillis() > 0) {
			int a = (c >>> 24) * 7 / 10;
			return (a << 24) | (c & 0xFFFFFF);
		}
		return c;
	}
}
