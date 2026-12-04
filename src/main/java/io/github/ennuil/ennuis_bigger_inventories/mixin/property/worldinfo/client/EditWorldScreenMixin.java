package io.github.ennuil.ennuis_bigger_inventories.mixin.property.worldinfo.client;

import com.mojang.logging.LogUtils;
import io.github.ennuil.ennuis_bigger_inventories.impl.migration.WorldExpansion;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.GenericWaitingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Environment(EnvType.CLIENT)
@Mixin(EditWorldScreen.class)
public abstract class EditWorldScreenMixin extends Screen {
	@Shadow @Final private LevelStorageSource.LevelStorageAccess levelAccess;
	@Shadow @Final private LinearLayout layout;
	@Shadow @Final private BooleanConsumer callback;

	private EditWorldScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "<init>", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/layouts/LinearLayout;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;",
		ordinal = 10))
	private void addConvertToTenfoursizedButton(CallbackInfo ci) throws IOException {
		if (this.levelAccess.getUnfixedDataTag(false).get(WorldExpansion.EXPANDED).asBoolean(false)) return;
		this.layout.spacing(3);
		this.layout.addChild(Button.builder(Component.translatable("selectWorld.ennuis_bigger_inventories.edit.expand_all_inventories"),
			button -> this.minecraft.setScreenAndShow(new ConfirmScreen(confirmed -> {
				if (confirmed) this.ebi$expandWorld();
				else this.minecraft.setScreenAndShow(this);
			}, Component.translatable("ennuis_bigger_inventories.expand_all_inventories.confirm.title"),
				Component.translatable("ennuis_bigger_inventories.expand_all_inventories.backup_description")))).width(200).build());
	}

	@Unique
	private void ebi$expandWorld() {
		var title = Component.translatable("ennuis_bigger_inventories.expand_all_inventories.title", this.levelAccess.getLevelId());
		this.minecraft.setScreenAndShow(GenericWaitingScreen.createWaitingWithoutButton(title,
			Component.translatable("selectWorld.waitingForBackup.message")));
		CompletableFuture.runAsync(() -> {
			try {
				WorldExpansion.expand(this.levelAccess);
			} catch (IOException e) {
				throw new CompletionException(e);
			}
		}, Util.backgroundExecutor()).whenCompleteAsync((unused, failure) -> {
			if (failure == null) {
				this.callback.accept(true);
				return;
			}
			Throwable cause = failure instanceof CompletionException && failure.getCause() != null ? failure.getCause() : failure;
			LogUtils.getLogger().error("Failed to expand world {}", this.levelAccess.getLevelId(), cause);
			this.minecraft.setScreenAndShow(new AlertScreen(() -> this.callback.accept(true),
				Component.translatable("ennuis_bigger_inventories.expand_all_inventories.failed"),
				Component.literal(cause.toString())));
		}, this.minecraft);
	}
}
