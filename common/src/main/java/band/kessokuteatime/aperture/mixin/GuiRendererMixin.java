package band.kessokuteatime.aperture.mixin;

import band.kessokuteatime.aperture.HudScene;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void aperture_hud$beginFrame(CallbackInfo ci) {
		HudScene.beginFrame();
	}

	@Inject(method = "close", at = @At("HEAD"))
	private void aperture_hud$releaseScene(CallbackInfo ci) {
		HudScene.close();
	}
}
