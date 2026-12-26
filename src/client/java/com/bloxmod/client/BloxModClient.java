package com.bloxmod.client;

import com.bloxmod.BloxMod;
import com.bloxmod.net.ActionPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public class BloxModClient implements ClientModInitializer {
	private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(BloxMod.id("main"));

	// index = ActionPayload id: 0..4 = moves Z X C V F, 5 = Sandevistan
	private static final String[] NAMES = {"move_z", "move_x", "move_c", "move_v", "move_f", "sandevistan"};
	private static final int[] DEFAULT_KEYS = {
			GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_G
	};
	private static final KeyBinding[] KEYS = new KeyBinding[NAMES.length];

	@Override
	public void onInitializeClient() {
		for (int i = 0; i < NAMES.length; i++) {
			KEYS[i] = KeyBindingHelper.registerKeyBinding(
					new KeyBinding("key." + BloxMod.MOD_ID + "." + NAMES[i], DEFAULT_KEYS[i], CATEGORY));
		}

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) return;
			for (int i = 0; i < KEYS.length; i++) {
				while (KEYS[i].wasPressed()) {
					ClientPlayNetworking.send(new ActionPayload(i));
				}
			}
		});
	}
}
