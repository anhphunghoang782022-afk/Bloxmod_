package com.bloxmod.ability;

import com.bloxmod.util.Combat;
import com.bloxmod.util.Scheduler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

/** A fruit's move set. One singleton instance per fruit. */
public abstract class FruitKit {
	public abstract String displayName();

	public abstract String moveName(Move m);

	/** Cooldown in ticks (20 ticks = 1 second). */
	public abstract int cooldown(Move m);

	/** Runs the move. Return false if it could not be cast (no cooldown is started then). */
	protected abstract boolean cast(ServerPlayerEntity p, ServerWorld w, Move m);

	/** Called every 2 ticks while the fruit is held in the main hand. */
	public void passive(ServerPlayerEntity p, ServerWorld w) {}

	public final void use(ServerPlayerEntity p, Move m) {
		long remaining = Cooldowns.remaining(p, m);
		if (remaining > 0) {
			p.sendMessage(Text.translatable("msg.bloxmod.cooldown", m.name(), moveName(m),
					String.format(Locale.ROOT, "%.1f", remaining / 20.0)).formatted(Formatting.RED), true);
			return;
		}
		if (cast(p, Combat.world(p), m)) {
			Cooldowns.set(p, m, cooldown(m));
			p.sendMessage(Text.translatable("msg.bloxmod.cast", m.name(), moveName(m)).formatted(Formatting.GOLD), true);
		}
	}

	/** Runs {@code r} after {@code delay} ticks, as long as the player is still around. */
	protected static void later(ServerPlayerEntity p, int delay, Runnable r) {
		Scheduler.runLater(delay, () -> {
			if (!p.isRemoved() && p.isAlive()) r.run();
		});
	}
}
