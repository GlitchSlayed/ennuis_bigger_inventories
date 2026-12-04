package io.github.ennuil.ennuis_bigger_inventories.impl.compat;

public final class ApotheosisMenuTest {
	public static void main(String[] args) {
		for (boolean expanded : new boolean[]{false, true}) {
			int width = expanded ? 10 : 9;
			boolean[] visible = new boolean[4 * width];
			for (int row = 0; row < 4; row++) {
				for (int col = 0; col < 9; col++) {
					int slot = ApotheosisMenu.backingSlot(row * 9 + col, expanded);
					if (slot != row * width + col || visible[slot]) throw new AssertionError("Incorrect player slot " + slot);
					visible[slot] = true;
				}
				if (expanded && visible[row * width + 9]) throw new AssertionError("Tenth column appeared in nine-wide menu");
			}
		}
	}
}
