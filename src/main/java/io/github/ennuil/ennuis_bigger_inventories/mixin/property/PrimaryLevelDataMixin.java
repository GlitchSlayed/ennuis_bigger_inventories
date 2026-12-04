package io.github.ennuil.ennuis_bigger_inventories.mixin.property;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import io.github.ennuil.ennuis_bigger_inventories.api.EBIServerLevelData;
import io.github.ennuil.ennuis_bigger_inventories.impl.interfaces.property.LevelSettingsExtensions;
import io.github.ennuil.ennuis_bigger_inventories.impl.interfaces.property.PrimaryLevelDataExtensions;
import io.github.ennuil.ennuis_bigger_inventories.impl.migration.WorldExpansion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(PrimaryLevelData.class)
public abstract class PrimaryLevelDataMixin implements EBIServerLevelData, PrimaryLevelDataExtensions {
	@Shadow
	private LevelSettings settings;

	@Unique
	private boolean ebi$migratePlayers;

	@Override
	public boolean ebi$migratesVanillaPlayers() {
		return this.ebi$migratePlayers;
	}

	@Override
	public void ebi$setMigratesVanillaPlayers(boolean migrate) {
		this.ebi$migratePlayers = migrate;
	}

	@Override
	public boolean isTenfoursized() {
		return ((LevelSettingsExtensions) (Object) this.settings).ebi$isTenfoursized();
	}

	@ModifyReturnValue(method = "parse", at = @At("RETURN"))
	private static <T> PrimaryLevelData readTenfoursizedProperty(PrimaryLevelData original, Dynamic<T> dynamic, LevelSettings settings, PrimaryLevelData.SpecialWorldProperty worldType, Lifecycle lifecycle) {
		boolean value = ((LevelSettingsExtensions) (Object) settings).ebi$isTenfoursized();
		((PrimaryLevelDataExtensions) original).ebi$setMigratesVanillaPlayers(value && dynamic.get(WorldExpansion.MIGRATE_PLAYERS).asBoolean(false));
		return original;
	}

	@Inject(method = "setTagData", at = @At("TAIL"))
	private void updateTenfoursizedProperty(CompoundTag levelNbt, @Nullable UUID singlePlayerUUID, CallbackInfo ci) {
		levelNbt.putBoolean(WorldExpansion.EXPANDED, this.isTenfoursized());
		if (this.ebi$migratePlayers) levelNbt.putBoolean(WorldExpansion.MIGRATE_PLAYERS, true);
	}
}
