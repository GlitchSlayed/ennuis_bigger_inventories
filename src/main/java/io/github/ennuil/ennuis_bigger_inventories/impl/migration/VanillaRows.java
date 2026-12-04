package io.github.ennuil.ennuis_bigger_inventories.impl.migration;

import java.util.List;
import java.util.function.Predicate;

public final class VanillaRows {
	private VanillaRows() {}

	/** Expand a freshly loaded vanilla grid in place. Moving backwards preserves overlapping rows. */
	public static <T> boolean expand(List<T> slots, int rows, T empty, Predicate<T> isEmpty) {
		if (slots.size() != rows * 10) return false;
		// A foreign or previously expanded inventory may already occupy the destination tail.
		// Preserve its full layout instead of overwriting even a single stack.
		for (int i = rows * 9; i < slots.size(); i++) {
			if (!isEmpty.test(slots.get(i))) return false;
		}
		for (int row = rows - 1; row > 0; row--) {
			for (int col = 8; col >= 0; col--) {
				T stack = slots.set(row * 9 + col, empty);
				slots.set(row * 10 + col, stack);
			}
		}
		return true;
	}
}
