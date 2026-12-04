package io.github.ennuil.ennuis_bigger_inventories.mixin.property.worldinfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Dynamic;
import com.mojang.logging.LogUtils;
import io.github.ennuil.ennuis_bigger_inventories.impl.interfaces.property.LevelSettingsExtensions;
import io.github.ennuil.ennuis_bigger_inventories.impl.migration.WorldExpansion;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import net.minecraft.server.Main;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;

@Mixin(Main.class)
public abstract class MainMixin {
	@Unique private static OptionSpec<String> ebi$copyOption;
	@Unique private static OptionSpec<Void> expandAllInventoriesOptionSpec;

	@ModifyExpressionValue(method = "createNewWorldData", at = @At(value = "NEW", target = "(Ljava/lang/String;Lnet/minecraft/world/level/GameType;Lnet/minecraft/world/level/LevelSettings$DifficultySettings;ZLnet/minecraft/world/level/WorldDataConfiguration;)Lnet/minecraft/world/level/LevelSettings;"))
	private static LevelSettings tenfoursizeServerLevel(LevelSettings original) {
		((LevelSettingsExtensions) (Object) original).ebi$setTenfoursized(true);
		return original;
	}

	@Inject(method = "main", at = @At(value = "INVOKE", target = "Ljoptsimple/OptionParser;nonOptions()Ljoptsimple/NonOptionArgumentSpec;"), remap = false)
	private static void addExpandAllInventoriesOption(String[] args, CallbackInfo ci, @Local OptionParser parser) {
		ebi$copyOption = parser.accepts("copyExpandedWorld", "Prepare a verified expanded sibling world and exit.")
			.withRequiredArg().ofType(String.class);
		expandAllInventoriesOptionSpec = parser.accepts("expandAllInventories", "Back up and expand an existing 26.3 world before loading it.");
	}

	@Inject(method = "main", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;hasWorldData()Z"), cancellable = true)
	private static void ebi$copyAndExit(String[] args, CallbackInfo ci, @Local OptionSet options, @Local LevelStorageAccess access) throws IOException {
		if (!options.has(ebi$copyOption)) {
			if (options.has(expandAllInventoriesOptionSpec) && !access.hasWorldData()) {
				access.close();
				throw new IOException("No saved world at the selected location. Expansion requires an existing world.");
			}
			return;
		}
		try (access) {
			if (options.has(expandAllInventoriesOptionSpec)) throw new IOException("Choose either copy or in-place expansion");
			var copy = WorldExpansion.copy(access, options.valueOf(ebi$copyOption));
			LogUtils.getLogger().info("Expanded world copy ready at {}. Remove --copyExpandedWorld and select the copy to start it.", copy);
		}
		ci.cancel();
	}

	@WrapOperation(method = "main", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;getUnfixedDataTagWithFallback()Lcom/mojang/serialization/Dynamic;"))
	private static Dynamic<?> ebi$expandBeforeLoad(LevelStorageAccess access, Operation<Dynamic<?>> original, @Local OptionSet options) throws IOException {
		if (options.has(expandAllInventoriesOptionSpec)) {
			WorldExpansion.expand(access);
			return access.getUnfixedDataTag(false);
		}
		return original.call(access);
	}
}
