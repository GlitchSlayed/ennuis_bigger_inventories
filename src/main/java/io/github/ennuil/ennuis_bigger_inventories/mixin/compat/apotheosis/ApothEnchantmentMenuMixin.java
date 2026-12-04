package io.github.ennuil.ennuis_bigger_inventories.mixin.compat.apotheosis;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.ennuil.ennuis_bigger_inventories.impl.compat.ApotheosisMenu;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.apothic_enchanting.table.ApothEnchantmentMenu", remap = false)
public abstract class ApothEnchantmentMenuMixin implements ApotheosisMenu {
	@ModifyArg(method = "initCommon", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/inventory/Slot;<init>(Lnet/minecraft/world/Container;III)V"), index = 1)
	private int ebi$mapPlayerSlot(int index, @Local(argsOnly = true) Inventory inventory) {
		return ApotheosisMenu.backingSlot(index, inventory.isTenfoursized());
	}
}
