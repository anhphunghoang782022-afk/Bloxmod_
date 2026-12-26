package com.bloxmod.util;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Shared combat helpers used by every fruit. */
public final class Combat {
	private Combat() {}

	public static ServerWorld world(Entity e) {
		return (ServerWorld) e.getEntityWorld();
	}

	public static boolean canHit(ServerPlayerEntity src, Entity e) {
		if (e == src || !e.isAlive() || e.isSpectator()) return false;
		if (e instanceof ArmorStandEntity) return false;
		if (e instanceof Tameable t && t.getOwner() == src) return false;
		return e instanceof LivingEntity;
	}

	/** Horizontal forward direction (ignores pitch). */
	public static Vec3d flat(ServerPlayerEntity p) {
		double yaw = Math.toRadians(p.getYaw());
		return new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
	}

	public static Vec3d right(Vec3d forward) {
		return new Vec3d(-forward.z, 0.0, forward.x);
	}

	public static Vec3d center(Entity e) {
		return e.getBoundingBox().getCenter();
	}

	public static List<LivingEntity> near(ServerPlayerEntity p, Vec3d c, double r) {
		Box box = new Box(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
		return world(p).getEntitiesByClass(LivingEntity.class, box,
				e -> canHit(p, e) && center(e).squaredDistanceTo(c) <= r * r);
	}

	public static boolean damage(ServerPlayerEntity p, LivingEntity target, float amount) {
		ServerWorld w = world(p);
		target.timeUntilRegen = 0; // let multi-hit moves actually hit every time
		return target.damage(w, w.getDamageSources().playerAttack(p), amount);
	}

	/** Horizontal knock-back plus a vertical kick. */
	public static void push(LivingEntity target, Vec3d dir, double horizontal, double up) {
		Vec3d d = new Vec3d(dir.x, 0.0, dir.z);
		if (d.lengthSquared() > 1.0E-6) d = d.normalize();
		Vec3d v = target.getVelocity().multiply(0.3, 0.3, 0.3);
		target.setVelocity(v.add(d.x * horizontal, up, d.z * horizontal));
		target.velocityDirty = true;
	}

	/**
	 * Damages + pushes everything around {@code c}.
	 * {@code done} (optional) makes sure each entity is only hit once across several calls.
	 * {@code dir} null = push away from {@code c}.
	 *
	 * @return number of entities hit
	 */
	public static int hitAll(ServerPlayerEntity p, Vec3d c, double radius, float dmg, Set<UUID> done,
							 Vec3d dir, double horizontal, double up, Consumer<LivingEntity> extra) {
		int n = 0;
		for (LivingEntity t : near(p, c, radius)) {
			if (done != null && !done.add(t.getUuid())) continue;
			if (dmg > 0) damage(p, t, dmg);
			if (horizontal != 0 || up != 0) push(t, dir != null ? dir : center(t).subtract(c), horizontal, up);
			if (extra != null) extra.accept(t);
			n++;
		}
		return n;
	}

	public static void effect(LivingEntity e, RegistryEntry<StatusEffect> effect, int ticks, int amplifier) {
		e.addStatusEffect(new StatusEffectInstance(effect, ticks, amplifier));
	}

	/** Effect with no particles and no HUD icon. */
	public static void quiet(LivingEntity e, RegistryEntry<StatusEffect> effect, int ticks, int amplifier) {
		e.addStatusEffect(new StatusEffectInstance(effect, ticks, amplifier, true, false, false));
	}

	public static void freeze(LivingEntity e, int extraTicks) {
		e.setFrozenTicks(e.getMinFreezeDamageTicks() + extraTicks);
	}

	/** End point of a ray, stopped by blocks. */
	public static Vec3d rayEnd(ServerPlayerEntity p, Vec3d start, Vec3d dir, double length) {
		Vec3d end = start.add(dir.multiply(length));
		BlockHitResult hit = world(p).raycast(new RaycastContext(start, end,
				RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
		return hit.getType() == HitResult.Type.MISS ? end : hit.getPos();
	}

	/** The point the player is looking at (max {@code length} blocks). */
	public static Vec3d aim(ServerPlayerEntity p, double length) {
		return rayEnd(p, p.getEyePos(), p.getRotationVec(1.0F), length);
	}

	/** Living entities within {@code radius} of the segment a-b. */
	public static List<LivingEntity> along(ServerPlayerEntity p, Vec3d a, Vec3d b, double radius) {
		Box box = new Box(a, b).expand(radius);
		return world(p).getEntitiesByClass(LivingEntity.class, box,
				e -> canHit(p, e) && distSqToSegment(center(e), a, b) <= radius * radius);
	}

	private static double distSqToSegment(Vec3d point, Vec3d a, Vec3d b) {
		Vec3d ab = b.subtract(a);
		double len2 = ab.lengthSquared();
		double t = len2 < 1.0E-9 ? 0.0 : MathHelper.clamp(point.subtract(a).dotProduct(ab) / len2, 0.0, 1.0);
		return a.add(ab.multiply(t)).squaredDistanceTo(point);
	}

	/** Finds the top solid block around height {@code y0} at (x, z), or null. */
	public static BlockPos ground(ServerWorld w, int x, int y0, int z) {
		for (int dy = 2; dy >= -5; dy--) {
			BlockPos pos = new BlockPos(x, y0 + dy, z);
			if (!w.isPosLoaded(pos)) return null;
			BlockState s = w.getBlockState(pos);
			if (!s.isAir() && s.isSolidBlock(w, pos)) {
				BlockState above = w.getBlockState(new BlockPos(x, y0 + dy + 1, z));
				if (above.isAir() || above.isReplaceable()) return pos;
			}
		}
		return null;
	}
}
