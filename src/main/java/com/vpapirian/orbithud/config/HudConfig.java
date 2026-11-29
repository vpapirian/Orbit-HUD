package com.vpapirian.orbithud.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.vpapirian.orbithud.Features;
import com.vpapirian.orbithud.OrbitHud;
import com.vpapirian.orbithud.hud.HudModule;
import com.vpapirian.orbithud.hud.ModuleManager;
import com.vpapirian.orbithud.render.UiFont;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Saves everything to config/orbithud.json. Module layouts live in up to {@link #PROFILE_COUNT}
 * profiles; "modules" always holds the active one, so 1.0 configs load unchanged.
 */
public final class HudConfig {
	public static final int PROFILE_COUNT = 3;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Active profile, 1-based. */
	public static int profile = 1;
	private static final Map<String, Map<String, ModuleData>> PROFILES = new LinkedHashMap<>();

	private HudConfig() {}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("orbithud.json");
	}

	static class ModuleData {
		boolean enabled;
		int x, y;
		int textColor, backgroundColor;
		boolean chroma;
		float scale;
		Map<String, Boolean> flags;
		Map<String, Double> values;
	}

	static class Data {
		int accent;
		Boolean fullbright, hideInF3, snapToGrid, roundedHud, smoothFont, motionBlur;
		Float motionBlurStrength;
		int profile = 1;
		Map<String, ModuleData> modules = new LinkedHashMap<>();
		Map<String, Map<String, ModuleData>> profiles;
	}

	public static void load() {
		Path p = path();
		if (!Files.exists(p)) return;
		try (Reader reader = Files.newBufferedReader(p)) {
			Data data = GSON.fromJson(reader, Data.class);
			if (data == null) return;
			if (data.accent != 0) OrbitHud.accent = data.accent;
			if (data.fullbright != null) Features.fullbright = data.fullbright;
			if (data.hideInF3 != null) Features.hideInF3 = data.hideInF3;
			if (data.snapToGrid != null) Features.snapToGrid = data.snapToGrid;
			if (data.roundedHud != null) Features.roundedHud = data.roundedHud;
			if (data.smoothFont != null) UiFont.hudEnabled = data.smoothFont;
			if (data.motionBlur != null) Features.motionBlur = data.motionBlur;
			if (data.motionBlurStrength != null) Features.motionBlurStrength = Math.max(0.1f, Math.min(0.9f, data.motionBlurStrength));
			if (data.profile >= 1 && data.profile <= PROFILE_COUNT) profile = data.profile;
			PROFILES.clear();
			if (data.profiles != null) PROFILES.putAll(data.profiles);
			if (data.modules != null) apply(data.modules);
		} catch (Exception e) {
			OrbitHud.LOGGER.warn("Could not read orbithud.json, using defaults", e);
		}
	}

	private static void apply(Map<String, ModuleData> modules) {
		for (HudModule m : ModuleManager.MODULES) {
			ModuleData md = modules.get(m.id);
			if (md == null) continue;
			m.enabled = md.enabled;
			m.x = md.x;
			m.y = md.y;
			m.textColor = md.textColor;
			m.backgroundColor = md.backgroundColor;
			m.chroma = md.chroma;
			if (md.scale > 0) m.scale = md.scale;
			if (md.flags != null) {
				md.flags.forEach((k, v) -> {
					if (m.flags.containsKey(k) && v != null) m.flags.put(k, v);
				});
			}
			if (md.values != null) {
				md.values.forEach((k, v) -> {
					HudModule.ValueRange r = m.valueRanges.get(k);
					if (r != null && v != null) m.values.put(k, Math.max(r.min(), Math.min(r.max(), v)));
				});
			}
		}
	}

	private static Map<String, ModuleData> snapshot() {
		Map<String, ModuleData> out = new LinkedHashMap<>();
		for (HudModule m : ModuleManager.MODULES) {
			ModuleData md = new ModuleData();
			md.enabled = m.enabled;
			md.x = m.x;
			md.y = m.y;
			md.textColor = m.textColor;
			md.backgroundColor = m.backgroundColor;
			md.chroma = m.chroma;
			md.scale = m.scale;
			md.flags = new LinkedHashMap<>(m.flags);
			md.values = new LinkedHashMap<>(m.values);
			out.put(m.id, md);
		}
		return out;
	}

	/**
	 * Saves the current layout into the active profile and loads profile {@code n}.
	 * A profile that was never used starts as a copy of the current layout.
	 * Module instances are recreated, so callers must drop references to old ones.
	 */
	public static void switchProfile(int n) {
		if (n == profile || n < 1 || n > PROFILE_COUNT) return;
		PROFILES.put(String.valueOf(profile), snapshot());
		Map<String, ModuleData> target = PROFILES.get(String.valueOf(n));
		profile = n;
		if (target != null) {
			ModuleManager.init();
			apply(target);
		}
		save();
	}

	public static void save() {
		Data data = new Data();
		data.accent = OrbitHud.accent;
		data.fullbright = Features.fullbright;
		data.hideInF3 = Features.hideInF3;
		data.snapToGrid = Features.snapToGrid;
		data.roundedHud = Features.roundedHud;
		data.smoothFont = UiFont.hudEnabled;
		data.motionBlur = Features.motionBlur;
		data.motionBlurStrength = Features.motionBlurStrength;
		data.profile = profile;
		data.modules = snapshot();
		PROFILES.put(String.valueOf(profile), data.modules);
		data.profiles = new LinkedHashMap<>(PROFILES);
		try {
			Files.createDirectories(path().getParent());
			try (Writer writer = Files.newBufferedWriter(path())) {
				GSON.toJson(data, writer);
			}
		} catch (Exception e) {
			OrbitHud.LOGGER.warn("Could not save orbithud.json", e);
		}
	}
}
