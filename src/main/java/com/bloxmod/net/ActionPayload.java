package com.bloxmod.net;

import com.bloxmod.BloxMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** id 0-4 = fruit move Z, X, C, V, F. id 5 = toggle Sandevistan. */
public record ActionPayload(int id) implements CustomPayload {
	public static final int SANDEVISTAN = 5;

	public static final CustomPayload.Id<ActionPayload> ID = new CustomPayload.Id<>(BloxMod.id("action"));
	public static final PacketCodec<RegistryByteBuf, ActionPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, ActionPayload::id, ActionPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
