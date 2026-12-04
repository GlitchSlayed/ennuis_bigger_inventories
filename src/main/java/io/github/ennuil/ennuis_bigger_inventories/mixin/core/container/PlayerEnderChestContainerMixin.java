package io.github.ennuil.ennuis_bigger_inventories.mixin.core.container;

import io.github.ennuil.ennuis_bigger_inventories.api.HackjobKit;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEnderChestContainer.class)
public abstract class PlayerEnderChestContainerMixin {
	// This constructor has no player parameter. Use the active layout only for the vanilla capacity.
	@ModifyArg(
		method = "<init>",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/SimpleContainer;<init>(I)V"
		)
	)
	private static int modifySize(int original) {
		return original == 27 && HackjobKit.isTenfoursized() ? 30 : original;
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void ebi$checkCapacity(CallbackInfo ci) {
		var container = (PlayerEnderChestContainer) (Object) this;
		// Vanilla's loader silently skips saved slots that exceed the backing capacity.
		if (HackjobKit.isTenfoursized() && container.getItems().size() < 30) {
			throw new IllegalStateException("Expanded ender chests require at least 30 backing slots. Check inventory mod compatibility.");
		}
	}
}
