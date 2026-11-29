package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.CombatStats;
import com.vpapirian.orbithud.hud.TextModule;

/** Hits landed in a row without getting hit back. */
public class ComboModule extends TextModule {
	public ComboModule() {
		super("combo", "Combo", 10000, 205, false);
		defineFlag("Hide at zero", false);
	}

	@Override
	protected String text(boolean preview) {
		int c = CombatStats.combo();
		if (c == 0 && flag("Hide at zero") && !preview) return null;
		return c == 0 ? "No combo" : c + (c == 1 ? " hit" : " hits");
	}
}
