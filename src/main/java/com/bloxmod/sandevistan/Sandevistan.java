package com.bloxmod.sandevistan;

import com.bloxmod.ModItems;
import com.bloxmod.util.Combat;
import com.bloxmod.util.Fx;
import com.bloxmod.util.Scheduler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Sandevistan: while online the player gets a huge speed / reflex boost, everything near them
 * is slowed down (mobs, players, projectiles) and cyan / magenta after-images trail behind.
 * It overheats after {@link #MAX_TICKS}; the system crashes and has to cool down.
 */
public final class Sandevistan {
	private Sandevistan() {}

	/** 18 seconds of runtime. */
	public static final int MAX_TICKS = 20 * 18;
	/** Everything within this many blocks is slowed down. */
	private static final double RADIUS = 18.0;

	private static final int CYAN = 0x00F0FF;
	private static final int MAGENTA = 0xFF2A6D;

	private static final class State {
		boolean active;
		int ticks;
		long readyAt;
		final Deque<Vec3d> trail = new ArrayDeque<>();
	}

	private static final Map<UUID, State> STATES = new HashMap<>();

	public static boolean hasImplant(ServerPlayerEntity p) {
		PlayerInventory inv = p.getInventory();
		for (int i = 0; i < inv.size(); i++) {
			if (inv.getStack(i).isOf(ModItems.SANDEVISTAN)) return true;
		}
		return false;
	}

	public static boolean isActive(ServerPlayerEntity p) {
		State s = STATES.get(p.getUuid());
		return s != null && s.active;
	}

	public static void toggle(ServerPlayerEntity p) {
		State s = STATES.computeIfAbsent(p.getUuid(), k -> new State());
		if (s.active) {
			deactivate(p, s, false);
			return;
		}
		long now = Scheduler.now();
		if (now < s.readyAt) {
			p.sendMessage(Text.translatable("msg.bloxmod.sandevistan.cooldown",
					String.format(Locale.ROOT, "%.1f", (s.readyAt - now) / 20.0)).formatted(Formatting.RED), true);
			return;
		}
		s.active = true;
		s.ticks = 0;
		s.trail.clear();
		ServerWorld w = Combat.world(p);
		Fx.sound(w, p.getEntityPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 1.2F, 1.8F);
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1.5F, 1.0F);
		p.sendMessage(Text.translatable("msg.bloxmod.sandevistan.on").formatted(Formatting.AQUA), true);
	}

	private static void deactivate(ServerPlayerEntity p, State s, boolean overheat) {
		s.active = false;
		s.readyAt = Scheduler.now() + 200 + s.ticks; // longer run = longer cooldown
		s.trail.clear();
		ServerWorld w = Combat.world(p);
		Fx.sound(w, p.getEntityPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.2F, 1.4F);
		if (overheat) {
			Combat.effect(p, StatusEffects.NAUSEA, 160, 0);
			Combat.effect(p, StatusEffects.WEAKNESS, 300, 1);
			Combat.effect(p, StatusEffects.SLOWNESS, 100, 2);
			if (!p.isCreative()) {
				p.damage(w, w.getDamageSources().magic(), 4.0F);
			}
			p.sendMessage(Text.translatable("msg.bloxmod.sandevistan.overheat").formatted(Formatting.RED), true);
		} else {
			p.sendMessage(Text.translatable("msg.bloxmod.sandevistan.off").formatted(Formatting.GRAY), true);
		}
	}

	public static void tick(MinecraftServer server) {
		if (STATES.isEmpty()) return;
		long now = Scheduler.now();
		Iterator<Map.Entry<UUID, State>> it = STATES.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, State> entry = it.next();
			State s = entry.getValue();
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(entry.getKey());

			if (p == null || p.isRemoved()) {
				s.active = false;
				if (now >= s.readyAt) it.remove();
				continue;
			}
			if (!s.active) {
				if (now >= s.readyAt) it.remove();
				continue;
			}
			if (!p.isAlive() || !hasImplant(p)) {
				deactivate(p, s, false);
				continue;
			}

			ServerWorld w = Combat.world(p);
			s.ticks++;
			s.trail.addFirst(p.getEntityPos());
			while (s.trail.size() > 12) s.trail.removeLast();

			if (s.ticks % 2 == 0) {
				buff(p);
				slowWorld(p, w);
			}
			afterimages(w, s, p);

			if (s.ticks % 10 == 0) {
				p.sendMessage(Text.translatable("msg.bloxmod.sandevistan.time",
						String.format(Locale.ROOT, "%.1f", (MAX_TICKS - s.ticks) / 20.0)).formatted(Formatting.AQUA), true);
			}
			if (s.ticks >= MAX_TICKS) {
				deactivate(p, s, true);
			}
		}
	}

	private static void buff(ServerPlayerEntity p) {
		Combat.quiet(p, StatusEffects.SPEED, 6, 4);
		Combat.quiet(p, StatusEffects.HASTE, 6, 3);
		Combat.quiet(p, StatusEffects.STRENGTH, 6, 1);
		Combat.quiet(p, StatusEffects.JUMP_BOOST, 6, 1);
		Combat.quiet(p, StatusEffects.RESISTANCE, 6, 0);
	}

	/** "Time slows down": slow everything else around the player. */
	private static void slowWorld(ServerPlayerEntity p, ServerWorld w) {
		Box box = new Box(p.getX() - RADIUS, p.getY() - RADIUS, p.getZ() - RADIUS,
				p.getX() + RADIUS, p.getY() + RADIUS, p.getZ() + RADIUS);

		for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, box,
				living -> living != p && living.isAlive() && !living.isSpectator())) {
			Combat.quiet(e, StatusEffects.SLOWNESS, 8, 4);
			Combat.quiet(e, StatusEffects.WEAKNESS, 8, 1);
		}

		for (ProjectileEntity proj : w.getEntitiesByClass(ProjectileEntity.class, box, q -> q.getOwner() != p)) {
			Vec3d v = proj.getVelocity();
			double len = v.length();
			if (len > 0.25) {
				proj.setVelocity(v.multiply(0.25 / len));
				proj.velocityDirty = true;
			}
		}
	}

	/** Cyan / magenta ghosts left at old positions. */
	private static void afterimages(ServerWorld w, State s, ServerPlayerEntity p) {
		List<Vec3d> trail = new ArrayList<>(s.trail);
		if (trail.size() < 4) return;
		Vec3d now = trail.get(0);
		if (now.squaredDistanceTo(trail.get(3)) < 0.04) return; // standing still: no ghosts
		int[] idx = {3, 6, 9, 11};
		for (int n = 0; n < idx.length; n++) {
			if (idx[n] >= trail.size()) continue;
			Vec3d t = trail.get(idx[n]);
			int color = n % 2 == 0 ? CYAN : MAGENTA;
			for (double h : new double[]{0.2, 0.9, 1.6}) {
				Fx.dust(w, t.add(0, h, 0), color, 1.4F, 2, 0.15);
			}
		}
	}

	public static void clear() {
		STATES.clear();
	}
}
