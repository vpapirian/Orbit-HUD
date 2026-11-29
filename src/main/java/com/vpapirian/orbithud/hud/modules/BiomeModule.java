package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.TextModule;

/** Name of the biome you're standing in. */
public class BiomeModule extends TextModule {
	public BiomeModule() {
		super("biome", "Biome", 4, 229, false);
	}

	@Override
	protected String text(boolean preview) {
		if (mc.world == null) return "Biome: Plains";
		String path = mc.world.getBiome(mc.player.getBlockPos()).getKey()
				.map(k -> k.getValue().getPath()).orElse("unknown");
		return "Biome: " + titleCase(path);
	}

	private static String titleCase(String id) {
		StringBuilder b = new StringBuilder();
		for (String word : id.split("_")) {
			if (word.isEmpty()) continue;
			if (!b.isEmpty()) b.append(' ');
			b.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return b.toString();
	}
}
