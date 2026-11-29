package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.TextModule;

/** In-game day number and time of day. */
public class DayCounterModule extends TextModule {
	public DayCounterModule() {
		super("day", "Day Counter", 4, 210, false);
		defineFlag("Show game time", true);
	}

	@Override
	protected String text(boolean preview) {
		if (mc.world == null) return "Day 1";
		long t = mc.world.getTimeOfDay();
		String s = "Day " + (t / 24000L + 1);
		if (flag("Show game time")) {
			// Tick 0 is 6:00 in the morning.
			long ticks = (t + 6000L) % 24000L;
			s += String.format("  %02d:%02d", ticks / 1000, ticks % 1000 * 60 / 1000);
		}
		return s;
	}
}
