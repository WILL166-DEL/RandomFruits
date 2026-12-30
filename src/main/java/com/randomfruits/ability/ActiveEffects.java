package com.randomfruits.ability;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Runs abilities that last longer than one tick: projectiles, zones, dashes and meteors. */
public final class ActiveEffects {
	private record Running(ServerPlayer caster, ServerLevel level, int[] age, IntPredicate step) {
		boolean tick() {
			// Ends when the caster logs out, dies or changes dimension.
			return !caster.isRemoved() && caster.isAlive() && caster.level() == level && step.test(age[0]++);
		}
	}

	private static final List<Running> RUNNING = new ArrayList<>();

	private ActiveEffects() {
	}

	/** Calls step with its age in ticks (0, 1, 2...) until it returns false. */
	static void run(ServerPlayer caster, IntPredicate step) {
		RUNNING.add(new Running(caster, caster.level(), new int[1], step));
	}

	public static void tickAll() {
		// Iterate over a copy: a step may start another effect.
		for (Running running : List.copyOf(RUNNING)) {
			if (!running.tick()) {
				RUNNING.remove(running);
			}
		}
	}

	public static void clearAll() {
		RUNNING.clear();
	}
}
