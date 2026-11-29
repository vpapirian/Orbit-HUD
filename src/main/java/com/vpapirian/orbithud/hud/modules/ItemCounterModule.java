package com.vpapirian.orbithud.hud.modules;

import com.vpapirian.orbithud.hud.HudModule;
import com.vpapirian.orbithud.render.UiFont;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Counts useful items across your whole inventory: arrows, totems, golden apples, pearls. */
public class ItemCounterModule extends HudModule {
	private record Entry(String flag, ItemStack icon, int previewCount, Item... items) {}

	private static final List<Entry> ENTRIES = List.of(
			new Entry("Arrows", new ItemStack(Items.ARROW), 64, Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW),
			new Entry("Totems", new ItemStack(Items.TOTEM_OF_UNDYING), 2, Items.TOTEM_OF_UNDYING),
			new Entry("Golden apples", new ItemStack(Items.GOLDEN_APPLE), 12, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE),
			new Entry("Ender pearls", new ItemStack(Items.ENDER_PEARL), 16, Items.ENDER_PEARL));

	private final int[] counts = new int[ENTRIES.size()];

	public ItemCounterModule() {
		super("items", "Item Counter", 10000, 160, false);
		for (Entry e : ENTRIES) defineFlag(e.flag(), true);
		defineFlag("Hide when zero", true);
		defineFlag("Hide background", true);
	}

	@Override
	public void tick() {
		if (mc.player == null) return;
		PlayerInventory inv = mc.player.getInventory();
		for (int i = 0; i < ENTRIES.size(); i++) {
			int n = 0;
			for (int slot = 0; slot < inv.size(); slot++) {
				ItemStack s = inv.getStack(slot);
				for (Item item : ENTRIES.get(i).items()) if (s.isOf(item)) n += s.getCount();
			}
			counts[i] = n;
		}
	}

	@Override
	protected void render(DrawContext ctx, boolean preview) {
		List<Integer> shown = new ArrayList<>();
		for (int i = 0; i < ENTRIES.size(); i++) {
			if (!flag(ENTRIES.get(i).flag())) continue;
			if (counts[i] == 0 && flag("Hide when zero") && !preview) continue;
			shown.add(i);
		}
		int textW = 0;
		for (int i : shown) textW = Math.max(textW, UiFont.hudWidth(label(i, preview)));
		width = 22 + textW + 4;
		height = Math.max(16, shown.size() * 18 + 2);
		if (shown.isEmpty()) return;
		drawBackground(ctx);

		int y = 1;
		for (int i : shown) {
			ctx.drawItem(ENTRIES.get(i).icon(), 2, y);
			UiFont.hud(ctx, label(i, preview), 22, y + 4, color(), true);
			y += 18;
		}
	}

	private String label(int i, boolean preview) {
		int n = counts[i];
		if (n == 0 && preview) n = ENTRIES.get(i).previewCount();
		return String.valueOf(n);
	}
}
