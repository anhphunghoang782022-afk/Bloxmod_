package com.bloxmod;

import com.bloxmod.ability.AbilityHandler;
import com.bloxmod.ability.Cooldowns;
import com.bloxmod.ability.TigerKit;
import com.bloxmod.net.ActionPayload;
import com.bloxmod.sandevistan.Sandevistan;
import com.bloxmod.util.Scheduler;
import com.bloxmod.util.TempBlocks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BloxMod implements ModInitializer {
	public static final String MOD_ID = "bloxmod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModItems.init();

		// Client -> server: which key was pressed (Z/X/C/V/R or the Sandevistan key).
		PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.ID,
				(payload, context) -> AbilityHandler.handle(context.player(), payload.id()));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Scheduler.tick();
			TempBlocks.tick(server);
			Sandevistan.tick(server);
			AbilityHandler.tickPassives(server);
		});

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			TempBlocks.restoreAll(server);
			Scheduler.clear();
			Sandevistan.clear();
			Cooldowns.clear();
			TigerKit.clear();
		});

		LOGGER.info("Blox Fruits & Sandevistan loaded.");
	}
}
