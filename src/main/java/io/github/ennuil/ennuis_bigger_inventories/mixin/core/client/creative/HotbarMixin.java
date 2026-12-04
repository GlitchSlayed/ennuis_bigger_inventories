package io.github.ennuil.ennuis_bigger_inventories.mixin.core.client.creative;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Dynamic;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.inventory.Hotbar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Environment(EnvType.CLIENT)
@Mixin(Hotbar.class)
public abstract class HotbarMixin {
	@ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectionSize()I"))
	private static int modifyGetSelectionSize(int original) {
		return 10;
	}

	// Keep nine-entry vanilla presets valid at their original width on both decode and encode.
	@ModifyArg(method = "lambda$static$0", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/util/Util;fixedSize(Ljava/util/List;I)Lcom/mojang/serialization/DataResult;"), index = 1)
	private static int ebi$presetWidth(int expected, @Local(argsOnly = true) List<Dynamic<?>> items) {
		return items.size() == 9 ? 9 : expected;
	}

	@ModifyArg(method = "storeFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getItem(I)Lnet/minecraft/world/item/ItemStack;"))
	private int modifyGetItemToOffHand(int original) {
		if (original == 9 && !Minecraft.getInstance().gameMode.isTenfoursized()) {
			return 40;
		}

		return original;
	}
}
