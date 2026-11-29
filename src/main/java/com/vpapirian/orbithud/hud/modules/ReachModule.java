package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.CombatStats;
import com.vpapirian.orbithud.hud.TextModule;

/** Distance of your last hit, measured to the target's hitbox. */
public class ReachModule extends TextModule {
	public ReachModule() {
		super("reach", "Reach", 10000, 224, false);
	}

	@Override
	protected String text(boolean preview) {
		double r = CombatStats.reach();
		return r < 0 ? "Reach: --" : String.format("Reach: %.2f", r);
	}
}
