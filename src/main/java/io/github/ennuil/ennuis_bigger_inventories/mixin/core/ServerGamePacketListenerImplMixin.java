package io.github.ennuil.ennuis_bigger_inventories.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	// Both vanilla book screens send the vanilla offhand ID on the wire.
	@ModifyExpressionValue(method = "handleEditBook", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundEditBookPacket;slot()I"))
	private int ebi$resolveBookSlot(int slot) {
		return slot == 40 && this.player.getInventory().isTenfoursized() ? 44 : slot;
	}

	@ModifyExpressionValue(method = "handleEditBook", at = @At(value = "CONSTANT", args = "intValue=40"))
	private int modify40(int original) {
		return this.player.getInventory().isTenfoursized() ? 40 + 4 : original;
	}

	@ModifyExpressionValue(method = "handleSetCarriedItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectionSize()I"))
	private int modifyGetSelectionSize(int original) {
		return this.player.getInventory().isTenfoursized() ? 10 : original;
	}

	// 45 is 9 * 4 (36) + 9!
	@ModifyExpressionValue(method = "handleSetCreativeModeSlot", at = @At(value = "CONSTANT", args = "intValue=45"))
	private int modify45(int original) {
		return this.player.getInventory().isTenfoursized() ? 9 + 10 * 4 : original;
	}

	@ModifyExpressionValue(method = {"tryPickItem", "handleEditBook"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;isHotbarSlot(I)Z"))
	private boolean modifyIsHotbarSlot(boolean original, @Local int index) {
		return this.player.getInventory().isTenfoursized() ? index >= 0 && index < 10 : original;
	}
}
