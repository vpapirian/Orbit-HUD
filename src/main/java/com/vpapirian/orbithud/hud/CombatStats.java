package com.vpapirian.orbithud.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Tracks reach and combo from your attacks. Fed by AttackEntityCallback and the client tick. */
public final class CombatStats {
	private static final long COMBO_TIMEOUT_MS = 2500;

	private static int combo;
	private static long lastHit;
	private static double lastReach = -1;
	private static long lastReachTime;
	private static int lastHurtTime;

	private CombatStats() {}

	public static void onAttack(Entity target) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || !(target instanceof LivingEntity living)) return;

		// Distance from your eyes to the closest point of the target's hitbox, like the server checks.
		Vec3d eye = mc.player.getEyePos();
		Box box = target.getBoundingBox();
		double dx = Math.max(box.minX - eye.x, Math.max(0, eye.x - box.maxX));
		double dy = Math.max(box.minY - eye.y, Math.max(0, eye.y - box.maxY));
		double dz = Math.max(box.minZ - eye.z, Math.max(0, eye.z - box.maxZ));
		lastReach = Math.sqrt(dx * dx + dy * dy + dz * dz);
		lastReachTime = System.currentTimeMillis();

		// Hits during the target's invulnerability frames don't count toward the combo.
		if (living.hurtTime == 0) {
			combo++;
			lastHit = System.currentTimeMillis();
		}
	}

	public static void tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;
		int hurt = mc.player.hurtTime;
		if (hurt > 0 && lastHurtTime == 0) combo = 0; // you got hit
		lastHurtTime = hurt;
		if (combo > 0 && System.currentTimeMillis() - lastHit > COMBO_TIMEOUT_MS) combo = 0;
	}

	public static int combo() {
		return combo;
	}

	/** Last reach in blocks, or -1 if you haven't hit anything in the last few seconds. */
	public static double reach() {
		return System.currentTimeMillis() - lastReachTime < 3000 ? lastReach : -1;
	}
}
