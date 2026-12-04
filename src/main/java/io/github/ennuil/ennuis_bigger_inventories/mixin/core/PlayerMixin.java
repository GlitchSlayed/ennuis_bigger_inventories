package io.github.ennuil.ennuis_bigger_inventories.mixin.core;

import com.mojang.logging.LogUtils;
import io.github.ennuil.ennuis_bigger_inventories.impl.interfaces.property.PrimaryLevelDataExtensions;
import io.github.ennuil.ennuis_bigger_inventories.impl.migration.PlayerSaveAudit;
import io.github.ennuil.ennuis_bigger_inventories.impl.migration.VanillaRows;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {
	@Unique
	private boolean ebi$isConvertedWorld(Player player) {
		return player.level() instanceof ServerLevel level && level.isTenfoursized()
			&& level.getServer().getWorldData() instanceof PrimaryLevelDataExtensions data
			&& data.ebi$migratesVanillaPlayers();
	}

	@ModifyArg(method = "readAdditionalSaveData", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
	private int ebi$readSelectedSlot(int slot) {
		// Older builds validated the previous selection and could persist an invalid index.
		int width = ((Player) (Object) this).getInventory().isTenfoursized() ? 10 : 9;
		return slot >= 0 && slot < width ? slot : 0;
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void ebi$expandVanillaRows(ValueInput input, CallbackInfo ci) {
		var player = (Player) (Object) this;
		if (!ebi$isConvertedWorld(player) || input.getIntOr(PlayerSaveAudit.COLUMNS, 9) != 9) return;

		boolean inventory = VanillaRows.expand(player.getInventory().getNonEquipmentItems(), 4, ItemStack.EMPTY, ItemStack::isEmpty);
		boolean enderChest = VanillaRows.expand(player.getEnderChestInventory().getItems(), 3, ItemStack.EMPTY, ItemStack::isEmpty);
		if (!inventory || !enderChest) {
			LogUtils.getLogger().warn("Preserved a non-vanilla inventory layout while migrating player {}", player.getUUID());
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void ebi$saveLayout(ValueOutput output, CallbackInfo ci) {
		// This marker is saved in the same player record as Inventory and EnderItems.
		if (ebi$isConvertedWorld((Player) (Object) this)) output.putInt(PlayerSaveAudit.COLUMNS, 10);
	}
}
