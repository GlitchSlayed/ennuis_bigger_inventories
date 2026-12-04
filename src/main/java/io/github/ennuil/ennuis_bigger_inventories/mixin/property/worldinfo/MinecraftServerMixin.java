package io.github.ennuil.ennuis_bigger_inventories.mixin.property.worldinfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.ennuil.ennuis_bigger_inventories.impl.interfaces.property.LevelSettingsExtensions;
import io.github.ennuil.ennuis_bigger_inventories.impl.HackjobKitImpl;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.level.LevelSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
	// Establish constructor defaults from the world being opened, never from a world-list preview.
	@Inject(method = "loadLevel", at = @At("HEAD"))
	private void ebi$activateLayout(CallbackInfo ci) {
		var server = (MinecraftServer) (Object) this;
		HackjobKitImpl.TenfoursizedProperty.setInstance(server.getWorldData().overworldData().isTenfoursized());
	}

	@ModifyExpressionValue(method = "<clinit>", at = @At(value = "NEW", target = "(Ljava/lang/String;Lnet/minecraft/world/level/GameType;Lnet/minecraft/world/level/LevelSettings$DifficultySettings;ZLnet/minecraft/world/level/WorldDataConfiguration;)Lnet/minecraft/world/level/LevelSettings;"))
	private static LevelSettings tenfoursizeDemoLevel(LevelSettings original) {
		((LevelSettingsExtensions) (Object) original).ebi$setTenfoursized(true);
		return original;
	}
}
