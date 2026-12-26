package com.bloxmod.util;

import com.bloxmod.BloxMod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Tiny "run this N ticks later" scheduler. Server thread only. */
public final class Scheduler {
	private Scheduler() {}

	private record Task(long runAt, Runnable action) {}

	private static final List<Task> TASKS = new ArrayList<>();
	private static long now = 0;

	public static long now() {
		return now;
	}

	public static void runLater(int delayTicks, Runnable action) {
		TASKS.add(new Task(now + Math.max(0, delayTicks), action));
	}

	public static void tick() {
		now++;
		if (TASKS.isEmpty()) return;

		List<Runnable> due = new ArrayList<>();
		Iterator<Task> it = TASKS.iterator();
		while (it.hasNext()) {
			Task t = it.next();
			if (t.runAt() <= now) {
				due.add(t.action());
				it.remove();
			}
		}
		for (Runnable r : due) {
			try {
				r.run();
			} catch (Throwable e) {
				BloxMod.LOGGER.error("Scheduled task failed", e);
			}
		}
	}

	public static void clear() {
		TASKS.clear();
	}
}
