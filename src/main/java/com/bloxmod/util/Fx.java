package com.bloxmod.util;

import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

/** Particle and sound helpers. */
public final class Fx {
	private Fx() {}

	public static void dust(ServerWorld w, Vec3d p, int rgb, float scale, int count, double spread) {
		w.spawnParticles(new DustParticleEffect(rgb, scale), p.x, p.y, p.z, count, spread, spread, spread, 0.0);
	}

	public static void burst(ServerWorld w, ParticleEffect effect, Vec3d p, int count, double spread, double speed) {
		w.spawnParticles(effect, p.x, p.y, p.z, count, spread, spread, spread, speed);
	}

	public static void line(ServerWorld w, ParticleEffect effect, Vec3d a, Vec3d b, double step) {
		Vec3d d = b.subtract(a);
		double len = d.length();
		if (len < 1.0E-4) return;
		Vec3d dir = d.multiply(1.0 / len);
		for (double t = 0; t <= len; t += step) {
			Vec3d p = a.add(dir.multiply(t));
			w.spawnParticles(effect, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	public static void dustLine(ServerWorld w, int rgb, float scale, Vec3d a, Vec3d b, double step) {
		line(w, new DustParticleEffect(rgb, scale), a, b, step);
	}

	public static void ring(ServerWorld w, ParticleEffect effect, Vec3d c, double radius, int points) {
		for (int i = 0; i < points; i++) {
			double ang = Math.PI * 2.0 * i / points;
			w.spawnParticles(effect, c.x + Math.cos(ang) * radius, c.y, c.z + Math.sin(ang) * radius,
					1, 0.0, 0.05, 0.0, 0.0);
		}
	}

	public static void dustRing(ServerWorld w, int rgb, float scale, Vec3d c, double radius, int points) {
		ring(w, new DustParticleEffect(rgb, scale), c, radius, points);
	}

	public static void sound(ServerWorld w, Vec3d p, SoundEvent s, float volume, float pitch) {
		w.playSound(null, p.x, p.y, p.z, s, SoundCategory.PLAYERS, volume, pitch);
	}

	public static void sound(ServerWorld w, Vec3d p, RegistryEntry<SoundEvent> s, float volume, float pitch) {
		w.playSound(null, p.x, p.y, p.z, s, SoundCategory.PLAYERS, volume, pitch);
	}
}
