package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.TextModule;

/** Movement speed in blocks per second, averaged over the last half second. */
public class SpeedModule extends TextModule {
	private final double[] samples = new double[10];
	private int index;

	public SpeedModule() {
		super("speed", "Speed", 4, 191, false);
		defineFlag("Include vertical", false);
	}

	@Override
	public void tick() {
		var p = mc.player;
		if (p == null) return;
		double dx = p.getX() - p.prevX, dz = p.getZ() - p.prevZ;
		double dy = flag("Include vertical") ? p.getY() - p.prevY : 0;
		samples[index] = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
		index = (index + 1) % samples.length;
	}

	@Override
	protected String text(boolean preview) {
		double sum = 0;
		for (double s : samples) sum += s;
		return String.format("Speed: %.2f m/s", sum / samples.length);
	}
}
