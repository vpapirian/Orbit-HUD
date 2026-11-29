package com.vpapirian.orbithud.gui;

import com.vpapirian.orbithud.Features;
import com.vpapirian.orbithud.OrbitHud;
import com.vpapirian.orbithud.config.HudConfig;
import com.vpapirian.orbithud.hud.ColorUtil;
import com.vpapirian.orbithud.hud.HudModule;
import com.vpapirian.orbithud.hud.ModuleManager;
import com.vpapirian.orbithud.hud.SpeedTimer;
import com.vpapirian.orbithud.hud.modules.TimerModule;
import com.vpapirian.orbithud.render.Anim;
import com.vpapirian.orbithud.render.ColorWheel;
import com.vpapirian.orbithud.render.Draw;
import com.vpapirian.orbithud.render.Icons;
import com.vpapirian.orbithud.render.UiFont;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.KeybindsScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * The Right Shift menu. Mods tab: profile sidebar, category chips, search, and a grid of module
 * cards (icon, name, Options bar, Enabled strip). Clicking Options opens that module's settings
 * in place. Settings tab: accent color and global features.
 */
public class ModMenuScreen extends Screen {
	private enum View { MODS, OPTIONS, SETTINGS }

	// Palette
	private static final int PANEL = 0xF2202024;
	private static final int SIDEBAR = 0xFF19191D;
	private static final int CARD = 0xFF2A2A2F;
	private static final int CARD_HI = 0xFF313137;
	private static final int BAR = 0xFF37373D;
	private static final int BAR_HI = 0xFF44444B;
	private static final int TRACK = 0xFF3A3A42;
	private static final int TEXT = 0xFFF2F2F5;
	private static final int SUBTLE = 0xFFC2C2CA;
	private static final int MUTED = 0xFF85858F;
	private static final int GREEN = 0xFF2DB25B;
	private static final int RED = 0xFFD2463F;

	private static final String[] CHIPS = {"ALL", "NEW", "INFO", "COMBAT", "WORLD"};
	private static final int[] CHIP_COLORS = {0xFF3D8BFD, 0xFF2DB25B, 0xFF5865F2, 0xFFE5534B, 0xFFD39B2E};
	private static final Set<String> NEW = Set.of("sprint", "speed", "compass", "clock", "day", "biome", "combo", "reach", "items", "timer");
	private static final Set<String> INFO = Set.of("fps", "ping", "cps", "clock", "day", "speed", "timer", "biome", "coords");
	private static final Set<String> COMBAT = Set.of("keystrokes", "cps", "target", "combo", "reach", "armor", "potions", "items", "sprint");
	private static final Set<String> WORLD = Set.of("coords", "minimap", "compass", "biome", "day", "clock", "speed", "timer", "bossbar");

	private static final int[] PRESETS = {
			0xFFFFFFFF, 0xFFFF5C5C, 0xFFFFA94D, 0xFFFFE066, 0xFF69DB7C,
			0xFF4DD4FF, 0xFF5C7CFF, 0xFFB197FC, 0xFFF783AC};

	private static final int HEADER = 30;
	private static final int SIDEBAR_W = 100;
	private static final int CARD_H = 96;
	private static final int CARD_MIN_W = 112;
	private static final int GAP = 6;
	private static final long OPEN_MS = 200;

	private int px, py, pw, ph;
	private int sbX, sbY, sbBottom;
	private int cX, cY, cW, cBottom, gridTop;

	private View view = View.MODS;
	private HudModule optionsModule;
	private int chip;
	private String query = "";

	private float scroll, scrollTarget;
	private float contentScroll, contentScrollTarget;
	private int contentH;

	private int colorTab; // 0 = text, 1 = background
	private final List<Control> controls = new ArrayList<>();
	private Control dragging;
	private final long openedAt = System.currentTimeMillis();
	private long viewChangedAt = 0;

	public ModMenuScreen() {
		super(Text.literal("Orbit HUD"));
	}

	@Override
	protected void init() {
		pw = Math.min(520, width - 16);
		ph = Math.min(320, height - 16);
		px = (width - pw) / 2;
		py = (height - ph) / 2;

		sbX = px + 8;
		sbY = py + HEADER + 8;
		sbBottom = py + ph - 8;

		cX = sbX + SIDEBAR_W + 8;
		cY = sbY;
		cW = px + pw - 8 - cX;
		cBottom = py + ph - 8;
		gridTop = cY + 20;
		rebuild();
	}

	private void setView(View v, HudModule module) {
		view = v;
		optionsModule = module;
		colorTab = 0;
		contentScrollTarget = 0;
		Anim.set("menu:cscroll", 0);
		viewChangedAt = System.currentTimeMillis();
		rebuild();
	}

	// ---------------------------------------------------------------- module grid

	private List<HudModule> entries() {
		List<HudModule> list = new ArrayList<>();
		String q = query.toLowerCase(Locale.ROOT).trim();
		for (HudModule m : ModuleManager.MODULES) {
			boolean inChip = switch (chip) {
				case 1 -> NEW.contains(m.id);
				case 2 -> INFO.contains(m.id);
				case 3 -> COMBAT.contains(m.id);
				case 4 -> WORLD.contains(m.id);
				default -> true;
			};
			if (inChip && (q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q))) list.add(m);
		}
		return list;
	}

	private int columns() {
		return Math.max(1, (cW + GAP) / (CARD_MIN_W + GAP));
	}

	private int cardWidth() {
		int cols = columns();
		return (cW - 6 - (cols - 1) * GAP) / cols;
	}

	private int gridHeight() {
		int rows = (entries().size() + columns() - 1) / columns();
		return Math.max(0, rows * (CARD_H + GAP) - GAP);
	}

	private int maxScroll() {
		return Math.max(0, gridHeight() - (cBottom - gridTop));
	}

	// ---------------------------------------------------------------- controls

	private void rebuild() {
		controls.clear();

		// Sidebar buttons (fixed)
		int bx = sbX + 4, bw = SIDEBAR_W - 8;
		controls.add(new Button(bx, sbBottom - 4 - 16, bw, 16, "EDIT HUD LAYOUT", () -> true,
				() -> client.setScreen(new HudEditorScreen(this))).caps().fixed());
		controls.add(new Button(bx, sbBottom - 4 - 16 - 4 - 14, bw, 14, "RESET ALL", () -> false, () -> {
			ModuleManager.init();
			if (view == View.OPTIONS) setView(View.MODS, null);
		}).caps().fixed());

		int colW = (cW - 14) / 2;
		int left = cX + 2, right = cX + 2 + colW + 10;

		if (view == View.OPTIONS && optionsModule != null) {
			HudModule m = optionsModule;
			controls.add(new Button(cX, cY, 50, 14, "‹  BACK", () -> false, () -> setView(View.MODS, null)).caps().fixed());
			controls.add(new Button(cX + cW - 50, cY, 50, 14, "RESET", () -> false, () -> {
				ModuleManager.reset(m);
				rebuild();
			}).caps().fixed());

			int y = gridTop + 4;
			controls.add(new Toggle(left, y, colW, "Enabled", "en:" + m.id, () -> m.enabled, () -> m.enabled = !m.enabled));
			y += 18;
			int half = (colW - 4) / 2;
			controls.add(new Button(left, y, half, 14, "Text", () -> colorTab == 0, () -> { colorTab = 0; rebuild(); }));
			controls.add(new Button(left + half + 4, y, colW - half - 4, 14, "Background", () -> colorTab == 1, () -> { colorTab = 1; rebuild(); }));
			y += 20;
			IntSupplier get = colorTab == 0 ? () -> m.textColor : () -> m.backgroundColor;
			IntConsumer set = colorTab == 0 ? c -> m.textColor = c : c -> m.backgroundColor = c;
			ColorPicker picker = new ColorPicker(left, y, colW, get, set, true);
			controls.add(picker);
			y += picker.h + 6;
			if (colorTab == 0) {
				controls.add(new Toggle(left, y, colW, "Chroma", "chroma:" + m.id, () -> m.chroma, () -> m.chroma = !m.chroma));
				y += 17;
			}
			controls.add(new Slider(left, y, colW, "Scale", 0.5, 2.0, () -> m.scale,
					v -> m.scale = Math.round(v * 20) / 20f, v -> String.format("%.2fx", v)));
			y += 24;
			int leftEnd = y;

			y = gridTop + 4;
			if (m instanceof TimerModule) {
				controls.add(new Label(right, y, "TIMER"));
				y += 13;
				int third = (colW - 8) / 3;
				controls.add(new Button(right, y, third * 2 + 4, 14, "Start / Pause", SpeedTimer::running, SpeedTimer::toggle));
				controls.add(new Button(right + third * 2 + 8, y, colW - third * 2 - 8, 14, "Reset", () -> false, SpeedTimer::reset));
				y += 22;
			}
			if (!m.flags.isEmpty()) {
				controls.add(new Label(right, y, "OPTIONS"));
				y += 13;
				for (String key : m.flags.keySet()) {
					controls.add(new Toggle(right, y, colW, key, "flag:" + m.id + ":" + key,
							() -> m.flag(key), () -> m.flags.put(key, !m.flag(key))));
					y += 17;
				}
			}
			for (var e : m.valueRanges.entrySet()) {
				String key = e.getKey();
				HudModule.ValueRange r = e.getValue();
				y += 3;
				controls.add(new Slider(right, y, colW, key, r.min(), r.max(), () -> m.value(key),
						v -> m.values.put(key, Math.round(v / r.step()) * r.step()),
						v -> Math.round(v / r.step()) * r.step() % 1 == 0
								? (long) (Math.round(v / r.step()) * r.step()) + " " + r.unit()
								: String.format("%.1f %s", v, r.unit())));
				y += 24;
			}
			contentH = Math.max(leftEnd, y) - gridTop;
		} else if (view == View.SETTINGS) {
			int y = gridTop + 4;
			controls.add(new Label(left, y, "ACCENT COLOR"));
			y += 13;
			ColorPicker picker = new ColorPicker(left, y, colW, () -> OrbitHud.accent,
					c -> OrbitHud.accent = ColorUtil.withAlpha(c, 0xFF), false);
			controls.add(picker);
			y += picker.h + 6;
			controls.add(new Button(left, y, colW, 14, "Use accent for all text", () -> false, () -> {
				for (HudModule mod : ModuleManager.MODULES) mod.textColor = OrbitHud.accent;
			}));
			y += 18;
			int half = (colW - 4) / 2;
			controls.add(new Button(left, y, half, 14, "Chroma all", () -> false, () -> {
				for (HudModule mod : ModuleManager.MODULES) mod.chroma = true;
			}));
			controls.add(new Button(left + half + 4, y, colW - half - 4, 14, "Chroma off", () -> false, () -> {
				for (HudModule mod : ModuleManager.MODULES) mod.chroma = false;
			}));
			y += 20;
			int leftEnd = y;

			y = gridTop + 4;
			controls.add(new Label(right, y, "VISUALS"));
			y += 13;
			controls.add(new Toggle(right, y, colW, "Motion blur", "g:blur", () -> Features.motionBlur, () -> Features.motionBlur = !Features.motionBlur));
			y += 17;
			controls.add(new Slider(right, y, colW, "Blur strength", 0.1, 0.9, () -> Features.motionBlurStrength,
					v -> Features.motionBlurStrength = Math.round(v * 20) / 20f, v -> Math.round(v * 100) + "%"));
			y += 24;
			controls.add(new Toggle(right, y, colW, "Fullbright", "g:fb", () -> Features.fullbright, () -> Features.fullbright = !Features.fullbright));
			y += 17;
			controls.add(new Toggle(right, y, colW, "Smooth font on HUD", "g:font", () -> UiFont.hudEnabled, () -> UiFont.hudEnabled = !UiFont.hudEnabled));
			y += 17;
			controls.add(new Toggle(right, y, colW, "Rounded HUD corners", "g:round", () -> Features.roundedHud, () -> Features.roundedHud = !Features.roundedHud));
			y += 21;
			controls.add(new Label(right, y, "HUD"));
			y += 13;
			controls.add(new Toggle(right, y, colW, "Hide HUD in F3", "g:f3", () -> Features.hideInF3, () -> Features.hideInF3 = !Features.hideInF3));
			y += 17;
			controls.add(new Toggle(right, y, colW, "Snap to grid in editor", "g:grid", () -> Features.snapToGrid, () -> Features.snapToGrid = !Features.snapToGrid));
			y += 21;
			controls.add(new Label(right, y, "KEYBINDS"));
			y += 13;
			controls.add(new Button(right, y, colW, 14, "Zoom, timer, sprint, fullbright...", () -> false,
					() -> client.setScreen(new KeybindsScreen(this, client.options))));
			y += 18;
			contentH = Math.max(leftEnd, y) - gridTop;
		} else {
			contentH = 0;
		}
		contentScrollTarget = MathHelper.clamp(contentScrollTarget, 0, maxContentScroll());
	}

	private int maxContentScroll() {
		return Math.max(0, contentH - (cBottom - gridTop));
	}

	// ---------------------------------------------------------------- rendering

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		// No blur: keep the HUD visible behind the menu so color changes show live.
		ctx.fill(0, 0, width, height, Draw.alpha(0x8C000000, openProgress()));
	}

	private float openProgress() {
		return Anim.easeOutCubic((System.currentTimeMillis() - openedAt) / (float) OPEN_MS);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		scroll = Anim.to("menu:scroll", scrollTarget, 18f);
		contentScroll = Anim.to("menu:cscroll", contentScrollTarget, 18f);
		int accent = OrbitHud.accent;

		float t = openProgress();
		MatrixStack m = ctx.getMatrices();
		m.push();
		float s = 0.95f + 0.05f * t;
		m.translate(width / 2f, height / 2f + (1 - t) * 6, 0);
		m.scale(s, s, 1);
		m.translate(-width / 2f, -height / 2f, 0);

		Draw.shadow(ctx, px, py, pw, ph, 6, 10, 0x90000000);
		Draw.roundRect(ctx, px, py, pw, ph, 6, PANEL);
		Draw.outline(ctx, px, py, pw, ph, 6, 1, 0x1AFFFFFF);

		renderHeader(ctx, mouseX, mouseY, accent);
		renderSidebar(ctx, mouseX, mouseY, accent);

		// Content slides in slightly when the view changes.
		float vt = Anim.easeOutCubic((System.currentTimeMillis() - viewChangedAt) / 180f);
		m.push();
		m.translate((1 - vt) * 10, 0, 0);
		if (view == View.MODS) {
			renderChips(ctx, mouseX, mouseY);
			renderGrid(ctx, mouseX, mouseY, accent);
		} else {
			String title = view == View.SETTINGS ? "SETTINGS" : optionsModule.name.toUpperCase(Locale.ROOT);
			if (view == View.SETTINGS) UiFont.drawSpaced(ctx, title, cX + 2, cY + 3, TEXT, 1.2f, true);
			else UiFont.drawSpacedCentered(ctx, title, cX + cW / 2f, cY + 3, TEXT, 1.2f, true);
			ctx.fill(cX, cY + 17, cX + cW, cY + 18, 0x14FFFFFF);
			ctx.enableScissor(cX, gridTop - 2, cX + cW, cBottom);
			for (Control c : controls) if (!c.fixed) c.render(ctx, mouseX, mouseY);
			ctx.disableScissor();
			scrollbar(ctx, cX + cW - 3, gridTop, cBottom - gridTop, contentH, contentScroll);
		}
		m.pop();

		for (Control c : controls) if (c.fixed) c.render(ctx, mouseX, mouseY);
		m.pop();
	}

	private void renderHeader(DrawContext ctx, int mouseX, int mouseY, int accent) {
		Icons.logo(ctx, px + 22, py + 16, TEXT, accent);
		int tx = px + 40;
		UiFont.drawSpaced(ctx, "ORBIT", tx, py + 11, TEXT, 3.2f, false);
		UiFont.drawSpaced(ctx, "HUD", tx + UiFont.widthSpaced("ORBIT", 3.2f, false) + 6, py + 11, accent, 1.6f, true);

		// Tabs
		String[] tabs = {"MODS", "SETTINGS"};
		int tabW = 72, tabGap = 6;
		int startX = px + pw / 2 - (tabs.length * tabW + (tabs.length - 1) * tabGap) / 2;
		for (int i = 0; i < tabs.length; i++) {
			int x = startX + i * (tabW + tabGap), y = py + 7;
			boolean active = i == 0 ? view != View.SETTINGS : view == View.SETTINGS;
			boolean hov = mouseX >= x && mouseX < x + tabW && mouseY >= y && mouseY < y + 16;
			float h = Anim.to("tab:" + i, hov || active ? 1 : 0, 16f);
			Draw.roundRect(ctx, x, y, tabW, 16, 3, Draw.lerpColor(0xFF2A2A2F, 0xFF3C3C43, h));
			if (active) Draw.roundRect(ctx, x + 10, y + 14, tabW - 20, 1.5f, 0.75f, accent);
			UiFont.drawSpacedCentered(ctx, tabs[i], x + tabW / 2f, y + 4, active ? TEXT : SUBTLE, 2f, true);
		}

		// Close
		int x = px + pw - 8 - 16, y = py + 7;
		boolean hov = mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
		float h = Anim.to("close", hov ? 1 : 0, 16f);
		Draw.roundRect(ctx, x, y, 16, 16, 3, Draw.lerpColor(0xFF2A2A2F, RED, h));
		drawX(ctx, x + 8, y + 8, 0xFFFFFFFF);

		ctx.fill(px + 1, py + HEADER, px + pw - 1, py + HEADER + 1, 0x18FFFFFF);
	}

	private void drawX(DrawContext ctx, float cx, float cy, int color) {
		MatrixStack m = ctx.getMatrices();
		for (int a : new int[] {45, -45}) {
			m.push();
			m.translate(cx, cy, 0);
			m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(a));
			Draw.roundRect(ctx, -5, -0.8f, 10, 1.6f, 0.8f, color);
			m.pop();
		}
	}

	private void renderSidebar(DrawContext ctx, int mouseX, int mouseY, int accent) {
		Draw.roundRect(ctx, sbX, sbY, SIDEBAR_W, sbBottom - sbY, 4, SIDEBAR);
		UiFont.drawSpaced(ctx, "PROFILES", sbX + 8, sbY + 6, MUTED, 1.2f, true);
		for (int i = 1; i <= HudConfig.PROFILE_COUNT; i++) {
			int x = sbX + 4, y = profileRowY(i), w = SIDEBAR_W - 8;
			boolean active = HudConfig.profile == i;
			boolean hov = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 15;
			float h = Anim.to("profile:" + i, active ? 1 : hov ? 0.5f : 0, 16f);
			Draw.roundRect(ctx, x, y, w, 15, 3, Draw.alpha(0xFF3A3A41, h));
			if (active) Draw.roundRect(ctx, x, y + 3, 2, 9, 1, accent);
			UiFont.drawSpaced(ctx, "Profile " + i, x + 8, y + 4, active ? TEXT : SUBTLE, 0.8f, true);
		}
	}

	private int profileRowY(int i) {
		return sbY + 18 + (i - 1) * 18;
	}

	private int chipX(int i) {
		int x = cX;
		for (int j = 0; j < i; j++) x += chipW(j) + 4;
		return x;
	}

	private int chipW(int i) {
		return UiFont.widthSpaced(CHIPS[i], 1.6f, true) + 14;
	}

	private int searchX() {
		return Math.max(chipX(CHIPS.length) + 4, cX + cW - 130);
	}

	private void renderChips(DrawContext ctx, int mouseX, int mouseY) {
		for (int i = 0; i < CHIPS.length; i++) {
			int x = chipX(i), w = chipW(i);
			boolean hov = mouseX >= x && mouseX < x + w && mouseY >= cY && mouseY < cY + 14;
			float a = Anim.to("chip:" + i, chip == i ? 1 : hov ? 0.7f : 0.45f, 16f);
			Draw.roundRect(ctx, x, cY, w, 14, 3, Draw.lerpColor(0xFF2A2A2F, CHIP_COLORS[i], a));
			UiFont.drawSpacedCentered(ctx, CHIPS[i], x + w / 2f, cY + 3, chip == i ? TEXT : Draw.lerpColor(SUBTLE, TEXT, a), 1.6f, true);
		}

		int x = searchX(), w = cX + cW - x, h = 14;
		Draw.roundRect(ctx, x, cY, w, h, 3, SIDEBAR);
		Draw.outline(ctx, x, cY, w, h, 3, 1, query.isEmpty() ? 0xFF34343B : Draw.alpha(OrbitHud.accent, 0.8f));
		Draw.outline(ctx, x + 6, cY + 3.5f, 6, 6, 3, 1.2f, MUTED);
		Draw.roundRect(ctx, x + 11, cY + 8.6f, 2.6f, 1.3f, 0.6f, MUTED);
		if (query.isEmpty()) {
			UiFont.draw(ctx, "Search", x + 18, cY + 3, MUTED);
		} else {
			String shown = query;
			while (UiFont.width(shown) > w - 26 && shown.length() > 1) shown = shown.substring(1);
			UiFont.draw(ctx, shown, x + 18, cY + 3, TEXT);
			if ((System.currentTimeMillis() / 500) % 2 == 0) {
				int cx = x + 19 + UiFont.width(shown);
				ctx.fill(cx, cY + 3, cx + 1, cY + 11, TEXT);
			}
		}
	}

	private void renderGrid(DrawContext ctx, int mouseX, int mouseY, int accent) {
		ctx.enableScissor(cX, gridTop, cX + cW, cBottom);
		List<HudModule> list = entries();
		int cols = columns(), cw = cardWidth();
		for (int i = 0; i < list.size(); i++) {
			HudModule mod = list.get(i);
			int x = cX + (i % cols) * (cw + GAP);
			int y = Math.round(gridTop + (i / cols) * (CARD_H + GAP) - scroll);
			if (y + CARD_H < gridTop || y > cBottom) continue;
			renderCard(ctx, mod, x, y, cw, mouseX, mouseY);
		}
		if (list.isEmpty()) {
			UiFont.drawCentered(ctx, query.isEmpty() ? "Nothing in this category" : "No mods match \"" + query + "\"",
					cX + cW / 2, gridTop + 30, MUTED);
		}
		ctx.disableScissor();
		scrollbar(ctx, cX + cW - 3, gridTop, cBottom - gridTop, gridHeight(), scroll);
	}

	private void renderCard(DrawContext ctx, HudModule mod, int x, int y, int w, int mouseX, int mouseY) {
		boolean inGrid = mouseY >= gridTop && mouseY < cBottom;
		boolean hovCard = inGrid && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + CARD_H;
		int barY = y + CARD_H - 34, stripY = y + CARD_H - 17;
		boolean hovBar = hovCard && mouseY >= barY && mouseY < barY + 16;
		boolean hovGear = hovBar && mouseX >= x + w - 17;
		boolean hovStrip = hovCard && mouseY >= stripY;

		float h = Anim.to("card:" + mod.id, hovCard ? 1 : 0, 16f);
		float on = Anim.to("cardon:" + mod.id, mod.enabled ? 1 : 0, 14f);
		Draw.roundRect(ctx, x, y, w, CARD_H, 4, Draw.lerpColor(CARD, CARD_HI, h));

		int iconColor = Draw.lerpColor(0xFF6E6E78, 0xFFEDEDF2, on);
		Icons.draw(ctx, mod.id, x + w / 2f, y + 23 - h * 1.5f, iconColor);
		UiFont.drawCentered(ctx, UiFont.trim(mod.name, w - 10), x + w / 2, y + 44, Draw.lerpColor(MUTED, SUBTLE, on));

		// Options bar
		float hb = Anim.to("cardbar:" + mod.id, hovBar && !hovGear ? 1 : 0, 16f);
		float hg = Anim.to("cardgear:" + mod.id, hovGear ? 1 : 0, 16f);
		ctx.fill(x, barY, x + w - 17, barY + 16, Draw.lerpColor(BAR, BAR_HI, hb));
		ctx.fill(x + w - 17, barY, x + w, barY + 16, Draw.lerpColor(BAR, BAR_HI, hg));
		ctx.fill(x + w - 18, barY, x + w - 17, barY + 16, 0xFF26262B);
		UiFont.drawSpacedCentered(ctx, "OPTIONS", x + (w - 17) / 2f, barY + 4, TEXT, 2f, true);
		Icons.gear(ctx, x + w - 8.5f, barY + 8, 0.75f, TEXT);

		// Enabled strip
		float hs = Anim.to("cardstrip:" + mod.id, hovStrip ? 1 : 0, 16f);
		int strip = Draw.lerpColor(Draw.lerpColor(RED, GREEN, on), 0xFFFFFFFF, hs * 0.12f);
		Draw.roundRect(ctx, x, stripY, w, 17, 4, strip);
		ctx.fill(x, stripY, x + w, stripY + 4, strip);
		UiFont.drawSpacedCentered(ctx, mod.enabled ? "ENABLED" : "DISABLED", x + w / 2f, stripY + 5, TEXT, 2f, true);
	}

	private void scrollbar(DrawContext ctx, int x, int y, int area, int content, float offset) {
		if (content <= area) return;
		int barH = Math.max(14, area * area / content);
		float barY = y + (area - barH) * (offset / (content - area));
		Draw.roundRect(ctx, x, barY, 2.5f, barH, 1.25f, 0x50FFFFFF);
	}

	/** Small iOS-style switch, 22x12, with an animated knob. */
	private void drawSwitch(DrawContext ctx, float x, float y, boolean on, String key) {
		float t = Anim.to(key, on ? 1 : 0, 18f);
		Draw.roundRect(ctx, x, y, 22, 12, 6, Draw.lerpColor(TRACK, GREEN, t));
		Draw.circle(ctx, x + 6 + 10 * t, y + 6, 4.3f, 0xFFFFFFFF);
	}

	private boolean inContent(double mx, double my) {
		return mx >= cX && mx < cX + cW && my >= gridTop - 2 && my < cBottom;
	}

	// ---------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		for (Control c : controls) {
			if (!c.fixed && (view == View.MODS || !inContent(mx, my))) continue;
			if (c.hover(mx, my) && c.click(mx, my)) {
				if (c.draggable()) dragging = c;
				return true;
			}
		}
		if (button != 0) return super.mouseClicked(mx, my, button);

		// Tabs
		int tabW = 72, tabGap = 6;
		int startX = px + pw / 2 - (2 * tabW + tabGap) / 2;
		if (my >= py + 7 && my < py + 23) {
			if (mx >= startX && mx < startX + tabW) {
				if (view != View.MODS) setView(View.MODS, null);
				return true;
			}
			if (mx >= startX + tabW + tabGap && mx < startX + 2 * tabW + tabGap) {
				if (view != View.SETTINGS) setView(View.SETTINGS, null);
				return true;
			}
			int x = px + pw - 8 - 16;
			if (mx >= x && mx < x + 16) {
				close();
				return true;
			}
		}

		// Profiles
		for (int i = 1; i <= HudConfig.PROFILE_COUNT; i++) {
			int y = profileRowY(i);
			if (mx >= sbX + 4 && mx < sbX + SIDEBAR_W - 4 && my >= y && my < y + 15) {
				HudConfig.switchProfile(i);
				// Modules were recreated, so leave any open module page.
				if (view == View.OPTIONS) setView(View.MODS, null);
				else rebuild();
				return true;
			}
		}

		if (view == View.MODS) {
			for (int i = 0; i < CHIPS.length; i++) {
				int x = chipX(i);
				if (mx >= x && mx < x + chipW(i) && my >= cY && my < cY + 14) {
					chip = i;
					scrollTarget = 0;
					return true;
				}
			}
			if (my >= gridTop && my < cBottom && mx >= cX && mx < cX + cW) {
				List<HudModule> list = entries();
				int cols = columns(), cw = cardWidth();
				for (int i = 0; i < list.size(); i++) {
					int x = cX + (i % cols) * (cw + GAP);
					int y = Math.round(gridTop + (i / cols) * (CARD_H + GAP) - scroll);
					if (mx < x || mx >= x + cw || my < y || my >= y + CARD_H) continue;
					HudModule mod = list.get(i);
					if (my >= y + CARD_H - 17) mod.enabled = !mod.enabled;
					else setView(View.OPTIONS, mod);
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragging != null) {
			dragging.drag(mx, my);
			return true;
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		if (dragging != null) dragging.release();
		dragging = null;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		if (mx >= cX && mx < cX + cW && my >= gridTop && my < cBottom) {
			if (view == View.MODS) {
				scrollTarget = MathHelper.clamp(scrollTarget - (float) vertical * 28, 0, maxScroll());
			} else {
				contentScrollTarget = MathHelper.clamp(contentScrollTarget - (float) vertical * 28, 0, maxContentScroll());
			}
			return true;
		}
		return super.mouseScrolled(mx, my, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (OrbitHud.menuKey.matchesKey(keyCode, scanCode) && query.isEmpty()) {
			close();
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE && view == View.OPTIONS) {
			setView(View.MODS, null);
			return true;
		}
		if (view == View.MODS) {
			if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
				query = hasControlDown() ? "" : query.substring(0, query.length() - 1);
				scrollTarget = 0;
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_ESCAPE && !query.isEmpty()) {
				query = "";
				scrollTarget = 0;
				return true;
			}
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		if (view == View.MODS && chr >= 32 && chr != 127 && query.length() < 24) {
			query += chr;
			scrollTarget = 0;
			return true;
		}
		return super.charTyped(chr, modifiers);
	}

	@Override
	public void close() {
		HudConfig.save();
		super.close();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	// ---------------------------------------------------------------- controls

	private abstract class Control {
		final int x, y, w, h;
		/** Fixed controls (sidebar, back/reset) don't move with the content scroll. */
		boolean fixed;

		Control(int x, int y, int w, int h) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}

		int top() {
			return fixed ? y : Math.round(y - contentScroll);
		}

		boolean hover(double mx, double my) {
			int t = top();
			return mx >= x && mx < x + w && my >= t && my < t + h;
		}

		boolean hovered(double mx, double my) {
			return hover(mx, my) && (fixed || inContent(mx, my));
		}

		abstract void render(DrawContext ctx, int mx, int my);

		boolean click(double mx, double my) {
			return false;
		}

		boolean draggable() {
			return false;
		}

		void drag(double mx, double my) {}

		void release() {}
	}

	private class Label extends Control {
		final String text;

		Label(int x, int y, String text) {
			super(x, y, 0, 10);
			this.text = text;
		}

		@Override
		void render(DrawContext ctx, int mx, int my) {
			UiFont.drawSpaced(ctx, text, x, top(), MUTED, 1.2f, true);
		}
	}

	private class Button extends Control {
		final String label;
		final BooleanSupplier active;
		final Runnable action;
		boolean caps;

		Button(int x, int y, int w, int h, String label, BooleanSupplier active, Runnable action) {
			super(x, y, w, h);
			this.label = label;
			this.active = active;
			this.action = action;
		}

		Button fixed() {
			fixed = true;
			return this;
		}

		Button caps() {
			caps = true;
			return this;
		}

		@Override
		void render(DrawContext ctx, int mx, int my) {
			boolean on = active.getAsBoolean();
			boolean hov = hovered(mx, my);
			float ht = Anim.to("btn:" + label + x + y, hov ? 1 : 0, 16f);
			int t = top();
			int bg = on ? Draw.lerpColor(OrbitHud.accent, 0xFFFFFFFF, ht * 0.12f) : Draw.lerpColor(BAR, BAR_HI, ht);
			Draw.roundRect(ctx, x, t, w, h, 3, bg);
			int ty = t + (h - 7) / 2;
			if (caps) {
				UiFont.drawSpacedCentered(ctx, label, x + w / 2f, ty, TEXT, 1.4f, true);
			} else {
				UiFont.drawCentered(ctx, UiFont.trim(label, w - 8), x + w / 2, ty, on || hov ? TEXT : SUBTLE);
			}
		}

		@Override
		boolean click(double mx, double my) {
			action.run();
			return true;
		}
	}

	private class Toggle extends Control {
		final String label;
		final String key;
		final BooleanSupplier get;
		final Runnable flip;

		Toggle(int x, int y, int w, String label, String key, BooleanSupplier get, Runnable flip) {
			super(x, y, w, 13);
			this.label = label;
			this.key = key;
			this.get = get;
			this.flip = flip;
		}

		@Override
		void render(DrawContext ctx, int mx, int my) {
			int t = top();
			UiFont.draw(ctx, UiFont.trim(label, w - 30), x, t + 3, hovered(mx, my) ? TEXT : SUBTLE);
			drawSwitch(ctx, x + w - 22, t, get.getAsBoolean(), "tog:" + key);
		}

		@Override
		boolean click(double mx, double my) {
			flip.run();
			return true;
		}
	}

	private class Slider extends Control {
		final String label;
		final double min, max;
		final DoubleSupplier get;
		final DoubleConsumer set;
		final DoubleFunction<String> format;

		Slider(int x, int y, int w, String label, double min, double max, DoubleSupplier get, DoubleConsumer set,
		       DoubleFunction<String> format) {
			super(x, y, w, 20);
			this.label = label;
			this.min = min;
			this.max = max;
			this.get = get;
			this.set = set;
			this.format = format;
		}

		@Override
		void render(DrawContext ctx, int mx, int my) {
			int t = top();
			double v = get.getAsDouble();
			UiFont.draw(ctx, label, x, t, SUBTLE);
			String val = format.apply(v);
			UiFont.draw(ctx, val, x + w - UiFont.width(val), t, MUTED);

			float ty = t + 14;
			float frac = (float) MathHelper.clamp((v - min) / (max - min), 0, 1);
			Draw.roundRect(ctx, x, ty - 2, w, 4, 2, TRACK);
			Draw.roundRect(ctx, x, ty - 2, Math.max(4, w * frac), 4, 2, OrbitHud.accent);
			boolean active = dragging == this || hovered(mx, my);
			float r = Anim.to("slider:" + label + x + y, active ? 5f : 4f, 18f);
			Draw.circle(ctx, x + w * frac, ty, r, 0xFFFFFFFF);
		}

		@Override
		boolean click(double mx, double my) {
			drag(mx, my);
			return true;
		}

		@Override
		boolean draggable() {
			return true;
		}

		@Override
		void drag(double mx, double my) {
			double t = MathHelper.clamp((mx - x) / w, 0, 1);
			set.accept(min + t * (max - min));
		}
	}

	/** Hue/saturation wheel, brightness and opacity bars, hex readout and preset swatches. */
	private class ColorPicker extends Control {
		private static final int WHEEL = 80;
		private static final int BAR_W = 9;

		final IntSupplier get;
		final IntConsumer set;
		final boolean alpha;
		float hue, sat, val;
		int a = 255;
		int last;
		boolean synced;
		int part = -1; // 0 wheel, 1 value bar, 2 alpha bar

		ColorPicker(int x, int y, int w, IntSupplier get, IntConsumer set, boolean alpha) {
			super(x, y, w, WHEEL + 22);
			this.get = get;
			this.set = set;
			this.alpha = alpha;
		}

		private void sync() {
			int c = get.getAsInt();
			if (synced && c == last) return;
			float[] hsv = ColorUtil.toHsv(c);
			// Keep hue/saturation when the color is grey or black, so the marker doesn't jump.
			if (hsv[1] > 0.001f && hsv[2] > 0.001f) hue = hsv[0];
			if (hsv[2] > 0.001f) sat = hsv[1];
			val = hsv[2];
			a = ColorUtil.channel(c, 24);
			last = c;
			synced = true;
		}

		private void write() {
			int c = ColorUtil.fromHsv(hue, sat, val, alpha ? a : 255);
			set.accept(c);
			last = c;
		}

		private int valueBarX() { return x + WHEEL + 8; }
		private int alphaBarX() { return valueBarX() + BAR_W + 6; }

		@Override
		void render(DrawContext ctx, int mx, int my) {
			sync();
			int t = top();
			int color = get.getAsInt();
			float r = WHEEL / 2f;
			float cx = x + r, cy = t + r;

			ColorWheel.draw(ctx, x, t, WHEEL, val);
			double ang = hue * Math.PI * 2;
			float kx = cx + (float) Math.cos(ang) * sat * (r - 1);
			float ky = cy - (float) Math.sin(ang) * sat * (r - 1);
			Draw.circle(ctx, kx, ky, 4.5f, 0xFF000000);
			Draw.circle(ctx, kx, ky, 3.8f, 0xFFFFFFFF);
			Draw.circle(ctx, kx, ky, 2.6f, ColorUtil.withAlpha(color, 0xFF));

			int vx = valueBarX();
			ctx.fillGradient(vx, t, vx + BAR_W, t + WHEEL, ColorUtil.fromHsv(hue, sat, 1f, 255), 0xFF000000);
			barHandle(ctx, vx, t + Math.round((1 - val) * WHEEL));

			int infoX;
			if (alpha) {
				int ax = alphaBarX();
				Draw.checker(ctx, ax, t, BAR_W, WHEEL, 3);
				int opaque = ColorUtil.withAlpha(color, 0xFF);
				ctx.fillGradient(ax, t, ax + BAR_W, t + WHEEL, opaque, opaque & 0x00FFFFFF);
				barHandle(ctx, ax, t + Math.round((1 - a / 255f) * WHEEL));
				infoX = ax + BAR_W + 7;
			} else {
				infoX = vx + BAR_W + 7;
			}

			int sw = x + w - infoX;
			if (sw >= 18) {
				Draw.checker(ctx, infoX, t, sw, 24, 4);
				ctx.fill(infoX, t, infoX + sw, t + 24, color);
				Draw.outline(ctx, infoX, t, sw, 24, 0, 1, 0x30FFFFFF);
				UiFont.draw(ctx, ColorUtil.hex(color), infoX, t + 29, SUBTLE);
				if (alpha) UiFont.draw(ctx, Math.round(a / 2.55f) + "%", infoX, t + 40, MUTED);
			}

			int rowY = t + WHEEL + 12;
			float step = (w - 12) / (float) (PRESETS.length - 1);
			for (int i = 0; i < PRESETS.length; i++) {
				float dotX = x + 6 + i * step;
				boolean hov = Math.hypot(mx - dotX, my - rowY) <= 6 && inContent(mx, my);
				boolean same = (color & 0xFFFFFF) == (PRESETS[i] & 0xFFFFFF);
				float s = Anim.to("preset:" + i, hov ? 1 : 0, 18f);
				if (same) Draw.circle(ctx, dotX, rowY, 6.6f, 0xFFFFFFFF);
				Draw.circle(ctx, dotX, rowY, 5f + s, PRESETS[i]);
			}
		}

		private void barHandle(DrawContext ctx, int bx, int hy) {
			Draw.roundRect(ctx, bx - 2, hy - 2, BAR_W + 4, 4, 2, 0xFF000000);
			Draw.roundRect(ctx, bx - 1.5f, hy - 1.5f, BAR_W + 3, 3, 1.5f, 0xFFFFFFFF);
		}

		@Override
		boolean click(double mx, double my) {
			sync();
			int t = top();
			float r = WHEEL / 2f;
			if (Math.hypot(mx - (x + r), my - (t + r)) <= r + 2) part = 0;
			else if (my >= t && my < t + WHEEL && mx >= valueBarX() - 2 && mx < valueBarX() + BAR_W + 2) part = 1;
			else if (alpha && my >= t && my < t + WHEEL && mx >= alphaBarX() - 2 && mx < alphaBarX() + BAR_W + 2) part = 2;
			else part = -1;

			if (part >= 0) {
				drag(mx, my);
				return true;
			}
			int rowY = t + WHEEL + 12;
			float step = (w - 12) / (float) (PRESETS.length - 1);
			for (int i = 0; i < PRESETS.length; i++) {
				float dotX = x + 6 + i * step;
				if (Math.hypot(mx - dotX, my - rowY) <= 7) {
					int keepAlpha = alpha ? ColorUtil.channel(get.getAsInt(), 24) : 255;
					set.accept(ColorUtil.withAlpha(PRESETS[i], keepAlpha));
					synced = false;
					return true;
				}
			}
			return false;
		}

		@Override
		boolean draggable() {
			return part >= 0;
		}

		@Override
		void drag(double mx, double my) {
			int t = top();
			float r = WHEEL / 2f;
			switch (part) {
				case 0 -> {
					float dx = (float) (mx - (x + r)), dy = (float) (my - (t + r));
					hue = ColorWheel.hueAt(dx, dy);
					sat = MathHelper.clamp((float) Math.sqrt(dx * dx + dy * dy) / (r - 1), 0f, 1f);
					if (val < 0.05f) val = 1f; // picking a hue on a black color should show it
					write();
				}
				case 1 -> {
					val = MathHelper.clamp(1f - (float) (my - t) / WHEEL, 0f, 1f);
					write();
				}
				case 2 -> {
					a = Math.round(MathHelper.clamp(1f - (float) (my - t) / WHEEL, 0f, 1f) * 255);
					write();
				}
				default -> {}
			}
		}

		@Override
		void release() {
			part = -1;
		}
	}
}
