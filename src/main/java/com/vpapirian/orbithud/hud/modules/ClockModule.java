package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.TextModule;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Your computer's local time. */
public class ClockModule extends TextModule {
	private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("h:mm a");
	private static final DateTimeFormatter H12S = DateTimeFormatter.ofPattern("h:mm:ss a");

	public ClockModule() {
		super("clock", "Clock", 10000, 95, false);
		defineFlag("24-hour", false);
		defineFlag("Show seconds", false);
	}

	@Override
	protected String text(boolean preview) {
		boolean secs = flag("Show seconds");
		DateTimeFormatter f = flag("24-hour") ? (secs ? H24S : H24) : (secs ? H12S : H12);
		return LocalTime.now().format(f);
	}
}
