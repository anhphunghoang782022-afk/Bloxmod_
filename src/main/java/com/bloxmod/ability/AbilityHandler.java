package com.bloxmod.ability;

import com.bloxmod.item.FruitItem;
import com.bloxmod.net.ActionPayload;
import com.bloxmod.sandevistan.Sandevistan;
import com.bloxmod.util.Combat;
import com.bloxmod.util.Scheduler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class AbilityHandler {
	private AbilityHandler() {}

	/** Handles a key press sent by the client. Runs on the server thread. */
	public static void handle(ServerPlayerEntity p, int id) {
		if (!p.isAlive() || p.isSpectator()) return;

		if (id == ActionPayload.SANDEVISTAN) {
			if (!Sandevistan.hasImplant(p)) {
				p.sendMessage(Text.translatable("msg.bloxmod.sandevistan.missing").formatted(Formatting.GRAY), true);
				return;
			}
			Sandevistan.toggle(p);
			return;
		}

		Move m = Move.byId(id);
		if (m == null) return;

		if (p.getMainHandStack().getItem() instanceof FruitItem fruit) {
			fruit.kit().use(p, m);
		} else {
			p.sendMessage(Text.translatable("msg.bloxmod.hold_fruit").formatted(Formatting.GRAY), true);
		}
	}

	public static void tickPassives(MinecraftServer server) {
		if (Scheduler.now() % 2 != 0) return;
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			if (p.isAlive() && p.getMainHandStack().getItem() instanceof FruitItem fruit) {
				fruit.kit().passive(p, Combat.world(p));
			}
		}
	}
}
