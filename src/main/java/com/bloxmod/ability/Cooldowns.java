package com.bloxmod.ability;

import com.bloxmod.util.Scheduler;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-player, per-move cooldowns (kept in memory, reset on server restart). */
public final class Cooldowns {
	private Cooldowns() {}

	private static final Map<UUID, long[]> MAP = new HashMap<>();

	private static long[] of(ServerPlayerEntity p) {
		return MAP.computeIfAbsent(p.getUuid(), k -> new long[Move.values().length]);
	}

	/** Remaining ticks, 0 when ready. */
	public static long remaining(ServerPlayerEntity p, Move m) {
		return Math.max(0L, of(p)[m.ordinal()] - Scheduler.now());
	}

	public static void set(ServerPlayerEntity p, Move m, int ticks) {
		of(p)[m.ordinal()] = Scheduler.now() + ticks;
	}

	public static void resetAllExcept(ServerPlayerEntity p, Move except) {
		long[] a = of(p);
		for (Move m : Move.values()) {
			if (m != except) a[m.ordinal()] = 0L;
		}
	}

	public static void clear() {
		MAP.clear();
	}
}
