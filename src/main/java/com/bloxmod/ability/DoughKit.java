package com.bloxmod.ability;

import com.bloxmod.util.Combat;
import com.bloxmod.util.Fx;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Awakened Dough: Z Missile Jab, X Pastry River, C Piercing Clothesline,
 * V Dough Fist Fusillade, F Scorching Donut.
 */
public final class DoughKit extends FruitKit {
	public static final DoughKit INSTANCE = new DoughKit();

	private static final int TAN = 0xE8B27A;
	private static final int PINK = 0xFF7AA8;
	private static final int CREAM = 0xFFF1D6;

	private DoughKit() {}

	@Override
	public String displayName() {
		return "Dough V2";
	}

	@Override
	public String moveName(Move m) {
		return switch (m) {
			case Z -> "Missile Jab";
			case X -> "Pastry River";
			case C -> "Piercing Clothesline";
			case V -> "Dough Fist Fusillade";
			case F -> "Scorching Donut";
		};
	}

	@Override
	public int cooldown(Move m) {
		return switch (m) {
			case Z -> 120;
			case X -> 160;
			case C -> 200;
			case V -> 360;
			case F -> 400;
		};
	}

	@Override
	protected boolean cast(ServerPlayerEntity p, ServerWorld w, Move m) {
		switch (m) {
			case Z -> missileJab(p, w);
			case X -> pastryRiver(p, w);
			case C -> clothesline(p, w);
			case V -> fusillade(p, w);
			case F -> donut(p, w);
		}
		return true;
	}

	/** Launch yourself forward with a dough fist. */
	private void missileJab(ServerPlayerEntity p, ServerWorld w) {
		Vec3d look = p.getRotationVec(1.0F);
		p.setVelocity(look.x * 2.0, Math.max(look.y * 2.0, 0.2), look.z * 2.0);
		p.velocityDirty = true;
		p.fallDistance = 0;
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.7F);

		Set<UUID> done = new HashSet<>();
		for (int i = 0; i <= 8; i++) {
			later(p, i, () -> {
				Vec3d c = p.getEntityPos().add(0, 1.0, 0);
				Fx.dust(w, c, TAN, 2.0F, 6, 0.4);
				Fx.dust(w, c, PINK, 1.4F, 3, 0.3);
				Fx.burst(w, ParticleTypes.CLOUD, c, 3, 0.3, 0.02);
				int n = Combat.hitAll(p, c.add(look), 2.6, 7.0F, done, look, 1.5, 0.35, null);
				if (n > 0) {
					Fx.burst(w, ParticleTypes.POOF, c.add(look), 8, 0.4, 0.05);
					Fx.sound(w, c, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 0.8F);
				}
			});
		}
	}

	/** A river of dough that lifts and slows everything in front of you. */
	private void pastryRiver(ServerPlayerEntity p, ServerWorld w) {
		Vec3d f = Combat.flat(p);
		Vec3d r = Combat.right(f);
		Vec3d base = p.getEntityPos().add(0, 0.3, 0);
		Set<UUID> done = new HashSet<>();
		Fx.sound(w, base, SoundEvents.BLOCK_SLIME_BLOCK_PLACE, 1.2F, 0.6F);

		for (int i = 1; i <= 14; i++) {
			final int step = i;
			later(p, i, () -> {
				Vec3d c = base.add(f.multiply(1.0 + step));
				for (double o = -2.0; o <= 2.0; o += 0.5) {
					Vec3d q = c.add(r.multiply(o)).add(0, 0.2 + Math.abs(Math.sin(step * 0.8 + o)) * 0.8, 0);
					Fx.dust(w, q, step % 2 == 0 ? TAN : PINK, 1.8F, 1, 0.1);
				}
				Fx.burst(w, ParticleTypes.CLOUD, c.add(0, 0.5, 0), 2, 0.4, 0.02);
				Combat.hitAll(p, c.add(0, 0.8, 0), 2.2, 4.5F, done, f, 0.2, 0.9, t -> {
					Combat.effect(t, StatusEffects.SLOWNESS, 60, 3);
					Combat.effect(t, StatusEffects.WEAKNESS, 60, 0);
				});
			});
		}
	}

	/** Swing, then smash. */
	private void clothesline(ServerPlayerEntity p, ServerWorld w) {
		Combat.effect(p, StatusEffects.RESISTANCE, 60, 1);
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);

		later(p, 0, () -> {
			Vec3d c = p.getEntityPos().add(0, 1.0, 0);
			Fx.ring(w, ParticleTypes.SWEEP_ATTACK, c, 3.0, 10);
			Fx.dustRing(w, TAN, 2.0F, c, 4.5, 28);
			Combat.hitAll(p, c, 5.0, 5.0F, null, null, 1.0, 0.5, null);
		});

		later(p, 14, () -> {
			Vec3d c = p.getEntityPos().add(Combat.flat(p).multiply(3.0));
			Fx.burst(w, ParticleTypes.EXPLOSION, c.add(0, 0.5, 0), 3, 1.2, 0.0);
			Fx.dustRing(w, PINK, 2.5F, c.add(0, 0.2, 0), 3.0, 24);
			Fx.sound(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.8F, 1.3F);
			Combat.hitAll(p, c.add(0, 1.0, 0), 4.5, 8.0F, null, null, 0.4, -0.8, t ->
					Combat.effect(t, StatusEffects.SLOWNESS, 40, 2));
		});
	}

	/** A rain of giant dough fists on the spot you are looking at. */
	private void fusillade(ServerPlayerEntity p, ServerWorld w) {
		Vec3d target = Combat.aim(p, 22.0);
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 0.5F);

		for (int i = 0; i < 14; i++) {
			later(p, 4 + i * 2, () -> {
				ThreadLocalRandom rnd = ThreadLocalRandom.current();
				double a = rnd.nextDouble(0.0, Math.PI * 2.0);
				double d = rnd.nextDouble(0.0, 4.5);
				Vec3d c = target.add(Math.cos(a) * d, 0, Math.sin(a) * d);
				Fx.dust(w, c.add(0, 1.2, 0), PINK, 3.0F, 8, 0.5);
				Fx.dust(w, c.add(0, 0.4, 0), CREAM, 2.0F, 6, 0.5);
				Fx.burst(w, ParticleTypes.POOF, c.add(0, 0.3, 0), 6, 0.4, 0.05);
				Fx.sound(w, c, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0F, 0.6F);
				Combat.hitAll(p, c.add(0, 0.8, 0), 2.4, 3.5F, null, null, 0.5, 0.2, t ->
						Combat.effect(t, StatusEffects.SLOWNESS, 40, 2));
			});
		}
	}

	/** Roll as a burning donut: very fast, tanky, burns whatever you touch. */
	private void donut(ServerPlayerEntity p, ServerWorld w) {
		Combat.effect(p, StatusEffects.SPEED, 120, 3);
		Combat.effect(p, StatusEffects.RESISTANCE, 120, 1);
		Combat.effect(p, StatusEffects.FIRE_RESISTANCE, 120, 0);
		Fx.sound(w, p.getEntityPos(), SoundEvents.ITEM_FIRECHARGE_USE, 1.0F, 0.8F);

		for (int i = 0; i < 60; i++) {
			later(p, i * 2, () -> {
				Vec3d c = p.getEntityPos().add(0, 0.3, 0);
				Fx.burst(w, ParticleTypes.FLAME, c, 3, 0.3, 0.02);
				Fx.dust(w, c, TAN, 1.8F, 3, 0.3);
			});
		}
		for (int i = 0; i < 15; i++) {
			later(p, i * 8, () ->
					Combat.hitAll(p, p.getEntityPos().add(0, 0.8, 0), 2.0, 3.0F, null, null, 0.8, 0.4, t ->
							t.setOnFireForTicks(60)));
		}
	}
}
