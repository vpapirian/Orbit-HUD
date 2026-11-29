package com.vpapirian.orbithud.gui;

import com.vpapirian.orbithud.Features;
import com.vpapirian.orbithud.OrbitHud;
import com.vpapirian.orbithud.config.HudConfig;
import com.vpapirian.orbithud.hud.HudModule;
import com.vpapirian.orbithud.hud.ModuleManager;
import com.vpapirian.orbithud.render.Anim;
import com.vpapirian.orbithud.render.Draw;
import com.vpapirian.orbithud.render.UiFont;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Drag modules to move them, scroll over one to resize it. Snaps to edges, center and
 * (optionally) a grid; hold Alt to place freely. Arrow keys nudge, Ctrl+Z undoes, R resets.
 */
public class HudEditorScreen extends Screen {
	private static final int SNAP = 4;
	private static final int GRID = 8;
	private static final int MAX_UNDO = 64;

	private record Snapshot(HudModule module, int x, int y, float scale) {
		void restore() {
			module.x = x;
			module.y = y;
			module.scale = scale;
		}
	}

	private final Screen parent;
	private final Deque<Snapshot> undo = new ArrayDeque<>();
	private HudModule dragging;
	private HudModule focused;
	private HudModule lastScrolled;
	private int offsetX, offsetY;
	private boolean snappedX, snappedY;

	public HudEditorScreen(Screen parent) {
		super(Text.literal("Edit HUD Layout"));
		this.parent = parent;
	}

	private void remember(HudModule m) {
		undo.push(new Snapshot(m, m.x, m.y, m.scale));
		while (undo.size() > MAX_UNDO) undo.removeLast();
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		ctx.fill(0, 0, width, height, 0x40000000);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		int accent = OrbitHud.accent;

		if (dragging != null && Features.snapToGrid && !hasAltDown()) {
			for (int gx = 0; gx < width; gx += GRID) ctx.fill(gx, 0, gx + 1, height, 0x0CFFFFFF);
			for (int gy = 0; gy < height; gy += GRID) ctx.fill(0, gy, width, gy + 1, 0x0CFFFFFF);
		}
		if (dragging != null) {
			if (snappedX) ctx.fill(width / 2, 0, width / 2 + 1, height, Draw.alpha(accent, 0.6f));
			if (snappedY) ctx.fill(0, height / 2, width, height / 2 + 1, Draw.alpha(accent, 0.6f));
		}

		ModuleManager.render(ctx, true);

		HudModule hovered = moduleAt(mouseX, mouseY);
		for (HudModule m : ModuleManager.MODULES) {
			if (!m.enabled) continue;
			boolean active = m == dragging || (dragging == null && (m == hovered || m == focused));
			float t = Anim.to("edit:" + m.id, active ? 1 : 0, 16f);
			int border = Draw.lerpColor(0x40FFFFFF, accent, t);
			Draw.outline(ctx, m.renderX - 2, m.renderY - 2, m.getScaledWidth() + 4, m.getScaledHeight() + 4, 3, 1, border);
			if (t > 0.02f) {
				String label = m.name + "  " + Math.round(m.scale * 100) + "%";
				int lw = UiFont.width(label) + 10;
				int ly = m.renderY > 16 ? m.renderY - 16 : m.renderY + m.getScaledHeight() + 4;
				int lx = MathHelper.clamp(m.renderX - 2, 0, Math.max(0, width - lw));
				Draw.roundRect(ctx, lx, ly, lw, 12, 6, Draw.alpha(0xE0101016, t));
				UiFont.draw(ctx, label, lx + 5, ly + 2, Draw.alpha(0xFFFFFFFF, t));
			}
		}

		String hint = "Drag to move  ·  Scroll to resize  ·  Arrows nudge  ·  Ctrl+Z undo  ·  R reset  ·  Alt free move";
		int hw = UiFont.width(hint) + 16;
		int hx = (width - hw) / 2, hy = height - 40;
		Draw.roundRect(ctx, hx, hy, hw, 15, 7.5f, 0xC0101016);
		UiFont.draw(ctx, hint, hx + 8, hy + 4, 0xFFE0E0E8);
	}

	private HudModule moduleAt(double mx, double my) {
		List<HudModule> list = ModuleManager.MODULES;
		for (int i = list.size() - 1; i >= 0; i--) {
			HudModule m = list.get(i);
			if (!m.enabled) continue;
			if (mx >= m.renderX && mx < m.renderX + m.getScaledWidth()
					&& my >= m.renderY && my < m.renderY + m.getScaledHeight()) return m;
		}
		return null;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		HudModule m = moduleAt(mx, my);
		if (m != null && button == 0) {
			remember(m);
			dragging = m;
			focused = m;
			offsetX = (int) mx - m.renderX;
			offsetY = (int) my - m.renderY;
			return true;
		}
		if (m == null) focused = null;
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(mx, my, button, dx, dy);
		int w = dragging.getScaledWidth();
		int h = dragging.getScaledHeight();
		int nx = (int) mx - offsetX;
		int ny = (int) my - offsetY;

		snappedX = false;
		snappedY = false;
		if (!hasAltDown()) {
			if (Features.snapToGrid) {
				nx = Math.round(nx / (float) GRID) * GRID;
				ny = Math.round(ny / (float) GRID) * GRID;
			}
			if (Math.abs(nx) < SNAP) nx = 0;
			if (Math.abs(nx + w - width) < SNAP) nx = width - w;
			if (Math.abs(nx + w / 2 - width / 2) < SNAP) { nx = width / 2 - w / 2; snappedX = true; }
			if (Math.abs(ny) < SNAP) ny = 0;
			if (Math.abs(ny + h - height) < SNAP) ny = height - h;
			if (Math.abs(ny + h / 2 - height / 2) < SNAP) { ny = height / 2 - h / 2; snappedY = true; }
		}

		dragging.x = MathHelper.clamp(nx, 0, Math.max(0, width - w));
		dragging.y = MathHelper.clamp(ny, 0, Math.max(0, height - h));
		return true;
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		dragging = null;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		HudModule m = moduleAt(mx, my);
		if (m != null) {
			// One undo step per scroll gesture on a module, not per wheel tick.
			if (m != lastScrolled) remember(m);
			lastScrolled = m;
			focused = m;
			m.scale = MathHelper.clamp(Math.round((m.scale + (float) vertical * 0.05f) * 20) / 20f, 0.5f, 2.0f);
			return true;
		}
		return super.mouseScrolled(mx, my, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_Z && hasControlDown()) {
			Snapshot s = undo.poll();
			if (s != null) s.restore();
			lastScrolled = null;
			return true;
		}
		HudModule target = focused != null && focused.enabled ? focused : null;
		if (target != null) {
			int step = hasShiftDown() ? 10 : 1;
			int dx = 0, dy = 0;
			switch (keyCode) {
				case GLFW.GLFW_KEY_LEFT -> dx = -step;
				case GLFW.GLFW_KEY_RIGHT -> dx = step;
				case GLFW.GLFW_KEY_UP -> dy = -step;
				case GLFW.GLFW_KEY_DOWN -> dy = step;
				case GLFW.GLFW_KEY_R -> {
					remember(target);
					ModuleManager.reset(target);
					target.enabled = true;
					return true;
				}
				default -> {}
			}
			if (dx != 0 || dy != 0) {
				remember(target);
				// Centered modules get a real position once nudged.
				if (target.x == HudModule.CENTER) target.x = target.renderX;
				if (target.y == HudModule.CENTER) target.y = target.renderY;
				target.x = MathHelper.clamp(target.x + dx, 0, Math.max(0, width - target.getScaledWidth()));
				target.y = MathHelper.clamp(target.y + dy, 0, Math.max(0, height - target.getScaledHeight()));
				return true;
			}
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void close() {
		HudConfig.save();
		client.setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
