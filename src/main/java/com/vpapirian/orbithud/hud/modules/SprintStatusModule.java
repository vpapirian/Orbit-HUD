package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.Features;
import com.vpapirian.orbithud.hud.TextModule;

/** Shows whether you're sprinting or sneaking, and whether it's toggled. */
public class SprintStatusModule extends TextModule {
	public SprintStatusModule() {
		super("sprint", "Sprint Status", 4, 10000);
		flags.put("Hide background", true);
		defineFlag("Show vanilla sprint", true);
	}

	@Override
	protected String text(boolean preview) {
		var p = mc.player;
		if (Features.sneakToggled) return "[Sneaking (Toggled)]";
		if (p.isSneaking()) return "[Sneaking (Key Held)]";
		if (Features.sprintToggled) return "[Sprinting (Toggled)]";
		if (p.isSprinting() && flag("Show vanilla sprint")) return "[Sprinting (Vanilla)]";
		return preview ? "[Sprinting (Toggled)]" : null;
	}
}
