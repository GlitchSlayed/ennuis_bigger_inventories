package io.github.ennuil.ennuis_bigger_inventories.impl.networking;

import io.github.ennuil.ennuis_bigger_inventories.impl.networking.payloads.ClientboundSyncTenfoursizedPacket;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

@Environment(EnvType.CLIENT)
public final class ClientInventoryLayout {
	private static volatile boolean pendingExpanded;

	private ClientInventoryLayout() {}

	public static void register() {
		ClientConfigurationConnectionEvents.INIT.register((listener, client) -> pendingExpanded = false);
		ClientConfigurationNetworking.registerGlobalReceiver(ClientboundSyncTenfoursizedPacket.ID,
			(payload, context) -> pendingExpanded = payload.tenfoursized());
		ClientPlayNetworking.registerGlobalReceiver(ClientboundSyncTenfoursizedPacket.ID,
			(payload, context) -> pendingExpanded = payload.tenfoursized());
	}

	public static boolean consume() {
		boolean expanded = pendingExpanded;
		pendingExpanded = false;
		return expanded;
	}
}
