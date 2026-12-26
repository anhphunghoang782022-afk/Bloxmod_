package com.bloxmod.ability;

public enum Move {
	Z, X, C, V, F;

	public static Move byId(int id) {
		Move[] all = values();
		return id >= 0 && id < all.length ? all[id] : null;
	}
}
