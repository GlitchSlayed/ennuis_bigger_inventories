package io.github.ennuil.ennuis_bigger_inventories.impl.compat;

/** Apotheosis workstations render nine player slots per row and expose those menu indices to JEI. */
public interface ApotheosisMenu {
	static int backingSlot(int vanillaIndex, boolean expanded) {
		return expanded ? vanillaIndex + vanillaIndex / 9 : vanillaIndex;
	}
}
