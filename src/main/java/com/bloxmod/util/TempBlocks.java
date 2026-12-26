package com.bloxmod.util;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Places blocks (ice walls, frozen ground...) and puts the original block back later.
 * All entries are restored when the server stops cleanly.
 */
public final class TempBlocks {
	private TempBlocks() {}

	private static final int FLAGS = 3; // update neighbours + send to clients

	private record Entry(BlockState original, Block placed, long expire) {}

	private static final Map<RegistryKey<World>, Map<BlockPos, Entry>> DATA = new HashMap<>();

	/** Places into air / replaceable blocks (grass, water, snow...) and skips spots that contain a living entity. */
	public static boolean placeAir(ServerWorld w, BlockPos pos, BlockState state, int durationTicks) {
		if (!w.isPosLoaded(pos)) return false;
		BlockState cur = w.getBlockState(pos);
		if (!(cur.isAir() || cur.isReplaceable())) return false;
		if (!w.getOtherEntities(null, new Box(pos), e -> e instanceof LivingEntity && e.isAlive()).isEmpty()) return false;
		return put(w, pos, cur, state, durationTicks);
	}

	/** Replaces a solid natural block (the ground) with the given block. */
	public static boolean replaceGround(ServerWorld w, BlockPos pos, BlockState state, int durationTicks) {
		if (!w.isPosLoaded(pos)) return false;
		BlockState cur = w.getBlockState(pos);
		if (cur.isOf(state.getBlock())) return extend(w, pos, durationTicks);
		if (!cur.isSolidBlock(w, pos) || cur.hasBlockEntity() || cur.getHardness(w, pos) < 0) return false;
		return put(w, pos, cur, state, durationTicks);
	}

	/** Turns a still water block into the given block (ice). */
	public static boolean replaceWater(ServerWorld w, BlockPos pos, BlockState state, int durationTicks) {
		if (!w.isPosLoaded(pos)) return false;
		BlockState cur = w.getBlockState(pos);
		if (cur.isOf(state.getBlock())) return extend(w, pos, durationTicks);
		if (!cur.isOf(Blocks.WATER) || !cur.getFluidState().isStill()) return false;
		return put(w, pos, cur, state, durationTicks);
	}

	private static boolean extend(ServerWorld w, BlockPos pos, int durationTicks) {
		Map<BlockPos, Entry> map = DATA.get(w.getRegistryKey());
		if (map == null) return false;
		Entry e = map.get(pos);
		if (e == null) return false;
		map.put(pos.toImmutable(), new Entry(e.original(), e.placed(), Scheduler.now() + durationTicks));
		return true;
	}

	private static boolean put(ServerWorld w, BlockPos pos, BlockState original, BlockState state, int durationTicks) {
		BlockPos key = pos.toImmutable();
		Map<BlockPos, Entry> map = DATA.computeIfAbsent(w.getRegistryKey(), k -> new HashMap<>());
		long expire = Scheduler.now() + durationTicks;
		Entry existing = map.get(key);
		// keep the very first original block if this spot is already managed
		BlockState orig = existing != null ? existing.original() : original;
		w.setBlockState(key, state, FLAGS);
		map.put(key, new Entry(orig, state.getBlock(), expire));
		return true;
	}

	public static void tick(MinecraftServer server) {
		if (DATA.isEmpty() || Scheduler.now() % 5 != 0) return;
		long now = Scheduler.now();
		for (Map.Entry<RegistryKey<World>, Map<BlockPos, Entry>> de : DATA.entrySet()) {
			ServerWorld w = server.getWorld(de.getKey());
			if (w == null) continue;
			Iterator<Map.Entry<BlockPos, Entry>> it = de.getValue().entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<BlockPos, Entry> e = it.next();
				if (e.getValue().expire() > now) continue;
				if (!w.isPosLoaded(e.getKey())) continue; // wait until the chunk is loaded again
				restore(w, e.getKey(), e.getValue());
				it.remove();
			}
		}
	}

	public static void restoreAll(MinecraftServer server) {
		for (Map.Entry<RegistryKey<World>, Map<BlockPos, Entry>> de : DATA.entrySet()) {
			ServerWorld w = server.getWorld(de.getKey());
			if (w == null) continue;
			for (Map.Entry<BlockPos, Entry> e : de.getValue().entrySet()) {
				restore(w, e.getKey(), e.getValue());
			}
		}
		DATA.clear();
	}

	private static void restore(ServerWorld w, BlockPos pos, Entry e) {
		// only restore if our block is still there (the player may have mined it)
		if (w.getBlockState(pos).isOf(e.placed())) {
			w.setBlockState(pos, e.original(), FLAGS);
		}
	}
}
