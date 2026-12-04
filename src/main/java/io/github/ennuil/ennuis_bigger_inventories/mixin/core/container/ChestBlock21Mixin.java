package io.github.ennuil.ennuis_bigger_inventories.mixin.core.container;

import io.github.ennuil.ennuis_bigger_inventories.impl.screen.TenfoursizedContainerMenu;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net/minecraft/world/level/block/ChestBlock$2$1")
public abstract class ChestBlock21Mixin {
	@Shadow(remap = false) @Final private Container val$container;

	// Both lock checks and both loot-table rolls precede this call. Construct exactly one menu
	// so the double chest receives one startOpen and one matching stopOpen.
	@Inject(method = "createMenu", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/inventory/ChestMenu;sixRows(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;)Lnet/minecraft/world/inventory/ChestMenu;"), cancellable = true)
	private void ebi$openDoubleChest(int id, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
		if (inventory.isTenfoursized() && this.val$container.getContainerSize() == 60) {
			cir.setReturnValue(TenfoursizedContainerMenu.sixRows(id, inventory, this.val$container));
		}
	}
}
