package io.github.ennuil.ennuis_bigger_inventories.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.ennuil.ennuis_bigger_inventories.api.EBIInventory;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public abstract class InventoryMixin implements Container, EBIInventory {
	@Shadow
	@Final
	private NonNullList<ItemStack> items;

	@Unique
	private boolean ebi$expanded;

	@Override
	public boolean isTenfoursized() {
		return this.ebi$expanded && this.items.size() == 40;
	}

	@ModifyExpressionValue(method = "setSelectedSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;isHotbarSlot(I)Z"))
	private boolean modifyIsHotbarSlotOnSetSelected(boolean original, int slot) {
		return this.isTenfoursized() ? slot >= 0 && slot < 10 : original;
	}

	@ModifyArg(
		method = "<init>",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/core/NonNullList;withSize(ILjava/lang/Object;)Lnet/minecraft/core/NonNullList;",
			ordinal = 0
		)
	)
	private int modifySize(int original, @Local(argsOnly = true) Player player) {
		return original == 36 && player.level().inferTenfoursized() ? 40 : original;
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void ebi$checkAllocatedLayout(CallbackInfo ci, @Local(argsOnly = true) Player player) {
		this.ebi$expanded = player.level().inferTenfoursized();
		if (this.ebi$expanded && this.items.size() != 40) {
			throw new IllegalStateException("EBI requires 40 main player slots in this world, but another layout allocated "
				+ this.items.size() + ". Check inventory mod compatibility before loading players.");
		}
	}

	@ModifyExpressionValue(method = {"getSuitableHotbarSlot"}, at = @At(value = "CONSTANT", args = "intValue=9"))
	private int modifyNines(int original) {
		return this.isTenfoursized() ? 10 : original;
	}

	@ModifyExpressionValue(method = "getSlotWithRemainingSpace", at = @At(value = "CONSTANT", args = "intValue=40"))
	private int modify40(int original) {
		return this.isTenfoursized() ? 44 : original;
	}

	// Equipment IDs in the vanilla lookup table start at 36. Expanded inventories start equipment at 40.
	@ModifyArg(
		method = {
			"removeItem(II)Lnet/minecraft/world/item/ItemStack;",
			"removeItemNoUpdate",
			"setItem",
			"getItem"
		},
		at = @At(
			value = "INVOKE",
			target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;get(I)Ljava/lang/Object;"
		),
		index = 0
	)
	private int modifyOffsets(int original) {
		return this.isTenfoursized() ? original - 4 : original;
	}
}
