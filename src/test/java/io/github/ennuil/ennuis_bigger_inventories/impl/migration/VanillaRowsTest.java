package io.github.ennuil.ennuis_bigger_inventories.impl.migration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

public final class VanillaRowsTest {
	public static void main(String[] args) {
		var random = new Random(263);
		for (int rows : new int[]{3, 4}) {
			for (int sample = 0; sample < 1000; sample++) {
				var slots = new ArrayList<>(Collections.nCopies(rows * 10, ""));
				var expected = new ArrayList<>(slots);
				for (int slot = 0; slot < rows * 9; slot++) {
					String stack = sample == 0 || random.nextBoolean() ? "stack-" + slot : "";
					slots.set(slot, stack);
					expected.set(slot / 9 * 10 + slot % 9, stack);
				}
				if (!VanillaRows.expand(slots, rows, "", String::isEmpty) || !slots.equals(expected)) {
					throw new AssertionError("Lost or misplaced stack in sample " + sample);
				}
			}
			for (int size : new int[]{rows * 9, rows * 10 - 1, rows * 10 + 1, 54}) {
				var slots = new ArrayList<>(Collections.nCopies(size, "foreign"));
				var original = new ArrayList<>(slots);
				if (VanillaRows.expand(slots, rows, "", String::isEmpty) || !slots.equals(original)) {
					throw new AssertionError("Changed a foreign grid of size " + size);
				}
			}
			for (int extra = rows * 9; extra < rows * 10; extra++) {
				var slots = new ArrayList<>(Collections.nCopies(rows * 10, ""));
				slots.set(9, "first storage stack");
				slots.set(extra, "already expanded");
				var original = new ArrayList<>(slots);
				if (VanillaRows.expand(slots, rows, "", String::isEmpty) || !slots.equals(original)) {
					throw new AssertionError("Overwrote a populated tail at " + extra);
				}
			}
		}
	}
}
