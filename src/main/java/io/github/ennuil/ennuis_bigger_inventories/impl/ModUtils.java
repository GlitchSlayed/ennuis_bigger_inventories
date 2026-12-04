package io.github.ennuil.ennuis_bigger_inventories.impl;

import net.minecraft.resources.Identifier;

public final class ModUtils {
	private ModUtils() {}

	public static final String MOD_NAMESPACE = "ennuis_bigger_inventories";

	private static final Identifier MOD_NAMESPACE_ID = Identifier.fromNamespaceAndPath(MOD_NAMESPACE, "");

	public static Identifier id(String path) {
		return MOD_NAMESPACE_ID.withPath(path);
	}
}
