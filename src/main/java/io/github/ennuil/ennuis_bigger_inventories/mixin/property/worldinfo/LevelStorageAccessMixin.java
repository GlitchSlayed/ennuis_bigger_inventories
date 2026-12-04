package io.github.ennuil.ennuis_bigger_inventories.mixin.property.worldinfo;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.Dynamic;
import io.github.ennuil.ennuis_bigger_inventories.impl.migration.WorldExpansion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelStorageAccess.class)
public abstract class LevelStorageAccessMixin {
	@ModifyReturnValue(method = "hasWorldData", at = @At("RETURN"))
	private boolean ebi$protectExistingWorld(boolean present) {
		if (!present) {
			var access = (LevelStorageAccess) (Object) this;
			WorldExpansion.verifyMissingMetadata(access.getLevelPath(LevelResource.ROOT));
		}
		return present;
	}

	@ModifyReturnValue(method = "getUnfixedDataTag", at = @At("RETURN"))
	private Dynamic<?> ebi$verifyLayout(Dynamic<?> result) {
		if (!(result.getValue() instanceof CompoundTag data)) throw new IllegalStateException("Expected compound world metadata");
		var access = (LevelStorageAccess) (Object) this;
		WorldExpansion.verifyRead(access.getLevelPath(LevelResource.ROOT), data);
		return result;
	}
}
