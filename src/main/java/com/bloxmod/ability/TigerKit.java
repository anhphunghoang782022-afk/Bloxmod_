package com.bloxmod.ability;

import com.bloxmod.util.Combat;
import com.bloxmod.util.Fx;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tiger (beast fruit, with a wolf's howl).
 * Hunt: any move that hits an enemy resets the cooldown of your other moves and charges the Fire Meter.
 * Z Rending Claws, X Pounce, C Savage Howl, V Blazing Form (needs Fire Meter), F Prowl.
 */
public final class TigerKit extends FruitKit {
	public static final TigerKit INSTANCE = new TigerKit();

	private static final int ORANGE = 0xFF8A1F;
	private static final int DARK = 0x2B1A0A;
	private static final int BLAZE_COST = 50;
	private static final Map<UUID, Integer> METER = new HashMap<>();

	private TigerKit() {}

	public static void clear() {
		METER.clear();
	}

	@Override
	public String displayName() {
		return "Tiger";
	}

	@Override
	public String moveName(Move m) {
		return switch (m) {
			case Z -> "Rending Claws";
			case X -> "Pounce";
			case C -> "Savage Howl";
			case V -> "Blazing Form";
			case F -> "Prowl";
		};
	}

	@Override
	public int cooldown(Move m) {
		return switch (m) {
			case Z -> 80;
			case X -> 120;
			case C -> 240;
			case V -> 600;
			case F -> 400;
		};
	}

	@Override
	public void passive(ServerPlayerEntity p, ServerWorld w) {
		Combat.quiet(p, StatusEffects.SPEED, 40, 0);
		Combat.quiet(p, StatusEffects.JUMP_BOOST, 40, 0);
	}

	/** Hunt: called with the number of enemies a move just hit. */
	private void onHits(ServerPlayerEntity p, Move m, int hits) {
		if (hits <= 0) return;
		Cooldowns.resetAllExcept(p, m);
		int meter = Math.min(100, METER.getOrDefault(p.getUuid(), 0) + hits * 8);
		METER.put(p.getUuid(), meter);
		p.sendMessage(Text.translatable("msg.bloxmod.tiger.hunt", meter).formatted(Formatting.GOLD), true);
	}

	@Override
	protected boolean cast(ServerPlayerEntity p, ServerWorld w, Move m) {
		switch (m) {
			case Z -> rendingClaws(p, w);
			case X -> pounce(p, w);
			case C -> savageHowl(p, w);
			case F -> prowl(p, w);
			case V -> {
				return blazingForm(p, w);
			}
		}
		return true;
	}

	/** Dash forward and slash three times. */
	private void rendingClaws(ServerPlayerEntity p, ServerWorld w) {
		Vec3d f = Combat.flat(p);
		Vec3d r = Combat.right(f);
		p.setVelocity(f.x * 1.4, 0.15, f.z * 1.4);
		p.velocityDirty = true;
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_WOLF_GROWL, 1.0F, 0.8F);

		for (int i = 0; i < 3; i++) {
			later(p, i * 3, () -> {
				Vec3d c = p.getEntityPos().add(f.multiply(1.6)).add(0, 1.0, 0);
				for (int j = -1; j <= 1; j++) {
					Vec3d a = c.add(r.multiply(j * 0.6)).add(0, 0.9, 0);
					Vec3d b = c.add(r.multiply(j * 0.6 + 0.4)).add(0, -0.9, 0);
					Fx.line(w, ParticleTypes.CRIT, a, b, 0.25);
					Fx.dustLine(w, ORANGE, 1.4F, a, b, 0.3);
				}
				Fx.sound(w, c, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 1.2F);
				onHits(p, Move.Z, Combat.hitAll(p, c, 3.0, 4.5F, null, f, 0.5, 0.2, null));
			});
		}
	}

	/** Leap forward and slam into the ground. */
	private void pounce(ServerPlayerEntity p, ServerWorld w) {
		Vec3d f = Combat.flat(p);
		p.setVelocity(f.x * 1.3, 1.0, f.z * 1.3);
		p.velocityDirty = true;
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.2F);
		awaitLanding(p, w, 0);
	}

	private void awaitLanding(ServerPlayerEntity p, ServerWorld w, int tick) {
		later(p, 1, () -> {
			p.fallDistance = 0;
			if ((tick > 4 && p.isOnGround()) || tick > 50) {
				Vec3d c = p.getEntityPos();
				Fx.burst(w, ParticleTypes.EXPLOSION, c.add(0, 0.4, 0), 2, 1.0, 0.0);
				Fx.dustRing(w, ORANGE, 2.5F, c.add(0, 0.2, 0), 3.0, 24);
				Fx.dustRing(w, DARK, 2.0F, c.add(0, 0.2, 0), 4.5, 32);
				Fx.sound(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.8F, 1.5F);
				onHits(p, Move.X, Combat.hitAll(p, c.add(0, 1.0, 0), 5.0, 8.0F, null, null, 1.0, 0.6, null));
				return;
			}
			Fx.burst(w, ParticleTypes.FLAME, p.getEntityPos().add(0, 0.5, 0), 2, 0.2, 0.01);
			awaitLanding(p, w, tick + 1);
		});
	}

	/** A wolf's howl: weakens and marks everything near you, empowers you. */
	private void savageHowl(ServerPlayerEntity p, ServerWorld w) {
		Vec3d c = p.getEntityPos().add(0, 1.0, 0);
		Fx.sound(w, c, SoundEvents.ENTITY_WOLF_GROWL, 1.5F, 0.5F);
		Fx.sound(w, c, SoundEvents.ENTITY_RAVAGER_ROAR, 1.5F, 0.9F);
		Fx.dustRing(w, ORANGE, 2.5F, c.add(0, -0.6, 0), 3.0, 24);
		Fx.dustRing(w, ORANGE, 2.5F, c.add(0, -0.6, 0), 6.0, 40);
		Fx.dustRing(w, DARK, 2.5F, c.add(0, -0.6, 0), 9.0, 56);
		Combat.effect(p, StatusEffects.STRENGTH, 100, 1);
		onHits(p, Move.C, Combat.hitAll(p, c, 9.0, 3.0F, null, null, 0.6, 0.3, t -> {
			Combat.effect(t, StatusEffects.SLOWNESS, 100, 1);
			Combat.effect(t, StatusEffects.WEAKNESS, 100, 1);
			Combat.effect(t, StatusEffects.GLOWING, 100, 0);
		}));
	}

	/** Costs Fire Meter. Big damage / speed / defence boost for several seconds. */
	private boolean blazingForm(ServerPlayerEntity p, ServerWorld w) {
		int meter = METER.getOrDefault(p.getUuid(), 0);
		if (meter < BLAZE_COST) {
			p.sendMessage(Text.translatable("msg.bloxmod.tiger.meter_low", meter, BLAZE_COST).formatted(Formatting.RED), true);
			return false;
		}
		METER.put(p.getUuid(), 0);
		int duration = 100 + meter * 2; // 7.5 - 15 seconds
		Combat.effect(p, StatusEffects.STRENGTH, duration, 2);
		Combat.effect(p, StatusEffects.SPEED, duration, 2);
		Combat.effect(p, StatusEffects.RESISTANCE, duration, 1);
		Combat.effect(p, StatusEffects.FIRE_RESISTANCE, duration, 0);
		Combat.effect(p, StatusEffects.REGENERATION, duration, 0);
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_BLAZE_SHOOT, 1.5F, 0.6F);
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_RAVAGER_ROAR, 1.5F, 0.7F);
		p.sendMessage(Text.translatable("msg.bloxmod.tiger.blaze").formatted(Formatting.GOLD), true);

		for (int i = 0; i < duration / 4; i++) {
			later(p, i * 4, () -> {
				Vec3d c = p.getEntityPos().add(0, 1.0, 0);
				Fx.burst(w, ParticleTypes.FLAME, c, 6, 0.4, 0.03);
				Fx.dust(w, c, ORANGE, 1.6F, 3, 0.4);
			});
		}
		return true;
	}

	/** Wolf-like prowl: very fast, high jumps, can see in the dark. */
	private void prowl(ServerPlayerEntity p, ServerWorld w) {
		Combat.effect(p, StatusEffects.SPEED, 160, 3);
		Combat.effect(p, StatusEffects.JUMP_BOOST, 160, 2);
		Combat.effect(p, StatusEffects.NIGHT_VISION, 400, 0);
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_WOLF_GROWL, 1.0F, 1.2F);
		Fx.burst(w, ParticleTypes.CRIT, p.getEntityPos().add(0, 1.0, 0), 25, 0.5, 0.2);
	}
}
