package io.github.ennuil.ennuis_bigger_inventories.impl.networking;

import io.github.ennuil.ennuis_bigger_inventories.impl.networking.payloads.ClientboundSyncTenfoursizedPacket;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.minecraft.network.chat.Component;

public final class EBIPackets {
	private EBIPackets() {}

	public static void register() {
		var type = ClientboundSyncTenfoursizedPacket.ID;
		PayloadTypeRegistry.clientboundConfiguration().register(type, ClientboundSyncTenfoursizedPacket.CODEC);
		// Updated clients can still decode the earlier port's pre-login play payload.
		PayloadTypeRegistry.clientboundPlay().register(type, ClientboundSyncTenfoursizedPacket.CODEC);
		ServerConfigurationConnectionEvents.CONFIGURE.register((listener, server) -> {
			boolean expanded = server.getWorldData().overworldData().isTenfoursized();
			if (ServerConfigurationNetworking.canSend(listener, type)) {
				ServerConfigurationNetworking.send(listener, new ClientboundSyncTenfoursizedPacket(expanded));
			} else if (expanded) {
				listener.disconnect(Component.literal("This world uses ten inventory columns. Install the matching 26.3 version of Ennui's Bigger Inventories."));
			}
		});
	}
}
