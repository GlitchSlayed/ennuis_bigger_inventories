package io.github.ennuil.ennuis_bigger_inventories.mixin.property.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.ennuil.ennuis_bigger_inventories.impl.HackjobKitImpl;
import io.github.ennuil.ennuis_bigger_inventories.impl.interfaces.property.MultiPlayerGameModeExtensions;
import io.github.ennuil.ennuis_bigger_inventories.impl.networking.ClientInventoryLayout;
import io.github.ennuil.ennuis_bigger_inventories.mixin.core.client.creative.CreativeModeInventoryScreenAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.SimpleContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@ModifyExpressionValue(method = "handleLogin", at = @At(value = "NEW",
		target = "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/ClientPacketListener;)Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;"))
	private MultiPlayerGameMode ebi$initializeLayout(MultiPlayerGameMode mode) {
		var server = Minecraft.getInstance().getSingleplayerServer();
		boolean expanded = ClientInventoryLayout.consume();
		if (server != null) expanded = server.getWorldData().overworldData().isTenfoursized();
		((MultiPlayerGameModeExtensions) mode).ebi$setTenfoursized(expanded);
		// The integrated server owns the shared constructor defaults until it stops.
		if (server == null) HackjobKitImpl.TenfoursizedProperty.setInstance(expanded);
		CreativeModeInventoryScreenAccessor.setContainer(new SimpleContainer(expanded ? 50 : 45));
		return mode;
	}
}
