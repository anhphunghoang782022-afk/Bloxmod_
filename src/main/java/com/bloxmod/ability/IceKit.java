package com.bloxmod.ability;

import com.bloxmod.util.Combat;
import com.bloxmod.util.Fx;
import com.bloxmod.util.TempBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Awakened Ice: Z Ice Spears, X Glacial Surge, C Frozen Dragon,
 * V Absolute Zero, F Ice Skating. Passive: walk on water, immune to freezing.
 */
public final class IceKit extends FruitKit {
	public static final IceKit INSTANCE = new IceKit();

	private static final int ICE = 0x8FE3FF;
	private static final int WHITE = 0xFFFFFF;

	private IceKit() {}

	@Override
	public String displayName() {
		return "Ice V2";
	}

	@Override
	public String moveName(Move m) {
		return switch (m) {
			case Z -> "Ice Spears";
			case X -> "Glacial Surge";
			case C -> "Frozen Dragon";
			case V -> "Absolute Zero";
			case F -> "Ice Skating";
		};
	}

	@Override
	public int cooldown(Move m) {
		return switch (m) {
			case Z -> 100;
			case X -> 160;
			case C -> 240;
			case V -> 500;
			case F -> 300;
		};
	}

	@Override
	public void passive(ServerPlayerEntity p, ServerWorld w) {
		p.setFrozenTicks(0);
		if (p.isSneaking()) return;
		// walk on water: freeze the still water around your feet for a few seconds
		int bx = MathHelper.floor(p.getX());
		int bz = MathHelper.floor(p.getZ());
		int by = p.getBlockY() - 1;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos pos = new BlockPos(bx + dx, by, bz + dz);
				if (w.getBlockState(new BlockPos(bx + dx, by + 1, bz + dz)).isAir()) {
					TempBlocks.replaceWater(w, pos, Blocks.ICE.getDefaultState(), 60);
				}
			}
		}
	}

	@Override
	protected boolean cast(ServerPlayerEntity p, ServerWorld w, Move m) {
		switch (m) {
			case Z -> iceSpears(p, w);
			case X -> glacialSurge(p, w);
			case C -> frozenDragon(p, w);
			case V -> absoluteZero(p, w);
			case F -> iceSkating(p, w);
		}
		return true;
	}

	private static void chill(LivingEntity t, int freezeTicks, int slowTicks, int slowAmp) {
		Combat.freeze(t, freezeTicks);
		Combat.effect(t, StatusEffects.SLOWNESS, slowTicks, slowAmp);
	}

	/** Five spears in a fan. */
	private void iceSpears(ServerPlayerEntity p, ServerWorld w) {
		Vec3d eye = p.getEyePos().add(0, -0.3, 0);
		Vec3d look = p.getRotationVec(1.0F);
		Set<UUID> done = new HashSet<>();
		Fx.sound(w, eye, SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 1.2F, 1.3F);

		for (int k = -2; k <= 2; k++) {
			Vec3d dir = look.rotateY((float) Math.toRadians(k * 9.0));
			Vec3d end = Combat.rayEnd(p, eye, dir, 28.0);
			Fx.line(w, ParticleTypes.SNOWFLAKE, eye, end, 0.6);
			Fx.dustLine(w, ICE, 1.6F, eye, end, 0.9);
			for (LivingEntity t : Combat.along(p, eye, end, 1.1)) {
				if (!done.add(t.getUuid())) continue;
				Combat.damage(p, t, 8.0F);
				Combat.push(t, dir, 0.6, 0.1);
				chill(t, 100, 60, 1);
				Fx.burst(w, ParticleTypes.SNOWFLAKE, Combat.center(t), 15, 0.4, 0.05);
			}
		}
	}

	/** A wall of ice erupts in front of you and throws enemies back. */
	private void glacialSurge(ServerPlayerEntity p, ServerWorld w) {
		Vec3d f = Combat.flat(p);
		Vec3d r = Combat.right(f);
		Vec3d c = p.getEntityPos().add(f.multiply(4.0));
		int y0 = p.getBlockY();
		Fx.sound(w, p.getEntityPos(), SoundEvents.BLOCK_GLASS_BREAK, 1.5F, 0.6F);

		later(p, 0, () -> Combat.hitAll(p, c.add(0, 1.0, 0), 4.6, 7.0F, null, f, 1.6, 0.55, t -> chill(t, 100, 60, 2)));

		for (int i = -4; i <= 4; i++) {
			BlockPos column = BlockPos.ofFloored(c.add(r.multiply(i)));
			for (int h = 0; h < 4; h++) {
				BlockPos pos = new BlockPos(column.getX(), y0 + h, column.getZ());
				later(p, Math.abs(i) + h, () -> {
					if (TempBlocks.placeAir(w, pos, Blocks.BLUE_ICE.getDefaultState(), 160)) {
						Fx.burst(w, ParticleTypes.SNOWFLAKE, Vec3d.ofCenter(pos), 4, 0.4, 0.02);
					}
				});
			}
		}
	}

	private static Vec3d dragonPos(Vec3d a, Vec3d b, double t) {
		return a.lerp(b, t).add(0, Math.sin(Math.PI * t) * 6.0, 0);
	}

	/** An ice dragon flies up and crashes into the spot you are aiming at. */
	private void frozenDragon(ServerPlayerEntity p, ServerWorld w) {
		Vec3d start = p.getEyePos().add(p.getRotationVec(1.0F).multiply(1.5));
		Vec3d target = Combat.aim(p, 32.0);
		final int steps = 18;
		Fx.sound(w, p.getEntityPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.8F, 1.6F);

		for (int i = 1; i <= steps; i++) {
			final double t = i / (double) steps;
			later(p, i, () -> {
				Vec3d head = dragonPos(start, target, t);
				Fx.dust(w, head, ICE, 3.5F, 6, 0.5);
				Fx.burst(w, ParticleTypes.SNOWFLAKE, head, 10, 0.6, 0.05);
				Fx.burst(w, ParticleTypes.CLOUD, head, 3, 0.4, 0.02);
				for (int k = 1; k <= 7; k++) {
					Fx.dust(w, dragonPos(start, target, Math.max(0.0, t - k * 0.025)), WHITE, 2.0F, 2, 0.25);
				}
			});
		}

		later(p, steps + 1, () -> {
			Fx.sound(w, target, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2F, 1.4F);
			Fx.sound(w, target, SoundEvents.BLOCK_GLASS_BREAK, 1.5F, 0.5F);
			Fx.dustRing(w, ICE, 3.0F, target.add(0, 0.3, 0), 3.0, 24);
			Fx.dustRing(w, WHITE, 3.0F, target.add(0, 0.3, 0), 6.0, 40);
			Fx.burst(w, ParticleTypes.SNOWFLAKE, target.add(0, 1.0, 0), 80, 3.0, 0.15);
			Combat.hitAll(p, target.add(0, 1.0, 0), 6.0, 11.0F, null, null, 1.0, 0.7, t -> chill(t, 200, 100, 3));

			ThreadLocalRandom rnd = ThreadLocalRandom.current();
			int ty = MathHelper.floor(target.y);
			for (int n = 0; n < 12; n++) {
				double a = rnd.nextDouble(0.0, Math.PI * 2.0);
				double d = rnd.nextDouble(0.5, 4.5);
				BlockPos g = Combat.ground(w, MathHelper.floor(target.x + Math.cos(a) * d), ty,
						MathHelper.floor(target.z + Math.sin(a) * d));
				if (g == null) continue;
				int height = 1 + rnd.nextInt(3);
				for (int h = 1; h <= height; h++) {
					TempBlocks.placeAir(w, new BlockPos(g.getX(), g.getY() + h, g.getZ()),
							Blocks.BLUE_ICE.getDefaultState(), 140);
				}
			}
		});
	}

	/** A shock wave of absolute cold that expands to 14 blocks and freezes the ground. */
	private void absoluteZero(ServerPlayerEntity p, ServerWorld w) {
		Vec3d c = p.getEntityPos();
		int y0 = p.getBlockY();
		Set<UUID> done = new HashSet<>();
		BlockState packed = Blocks.PACKED_ICE.getDefaultState();
		Fx.sound(w, c, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 1.5F, 1.2F);

		for (int i = 1; i <= 24; i++) {
			final double r = 14.0 * i / 24.0;
			later(p, i, () -> {
				Vec3d ring = c.add(0, 0.4, 0);
				Fx.ring(w, ParticleTypes.SNOWFLAKE, ring, r, 56);
				Fx.dustRing(w, ICE, 2.5F, ring, r, 56);
				Fx.dustRing(w, WHITE, 1.5F, ring.add(0, 0.8, 0), r, 40);

				Box box = new Box(c.x - r - 2, c.y - 6, c.z - r - 2, c.x + r + 2, c.y + 6, c.z + r + 2);
				for (LivingEntity t : w.getEntitiesByClass(LivingEntity.class, box, e -> Combat.canHit(p, e))) {
					double dx = t.getX() - c.x;
					double dz = t.getZ() - c.z;
					double dist = Math.sqrt(dx * dx + dz * dz);
					if (dist > r + 0.6 || dist < r - 2.4) continue;
					if (!done.add(t.getUuid())) continue;
					Combat.damage(p, t, 10.0F);
					chill(t, 300, 140, 4);
					Combat.push(t, new Vec3d(dx, 0, dz), 0.5, 0.3);
				}

				int points = Math.max(8, (int) (r * 6));
				for (int k = 0; k < points; k++) {
					double a = Math.PI * 2.0 * k / points;
					int gx = MathHelper.floor(c.x + Math.cos(a) * r);
					int gz = MathHelper.floor(c.z + Math.sin(a) * r);
					BlockPos g = Combat.ground(w, gx, y0, gz);
					if (g != null) TempBlocks.replaceGround(w, g, packed, 160);
				}
			});
		}
	}

	/** Skate on a trail of ice that you leave behind. */
	private void iceSkating(ServerPlayerEntity p, ServerWorld w) {
		Combat.effect(p, StatusEffects.SPEED, 200, 2);
		Fx.sound(w, p.getEntityPos(), SoundEvents.BLOCK_GLASS_PLACE, 1.0F, 1.5F);
		BlockState blue = Blocks.BLUE_ICE.getDefaultState();

		for (int i = 0; i < 100; i++) {
			later(p, i * 2, () -> {
				Fx.burst(w, ParticleTypes.SNOWFLAKE, p.getEntityPos().add(0, 0.2, 0), 4, 0.3, 0.02);
				if (!p.isOnGround()) return;
				int bx = MathHelper.floor(p.getX());
				int bz = MathHelper.floor(p.getZ());
				int by = p.getBlockY() - 1;
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						BlockPos g = new BlockPos(bx + dx, by, bz + dz);
						if (!TempBlocks.replaceWater(w, g, blue, 80)) {
							TempBlocks.replaceGround(w, g, blue, 80);
						}
					}
				}
			});
		}
	}
}
