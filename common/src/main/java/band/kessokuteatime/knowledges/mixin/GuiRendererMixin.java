package band.kessokuteatime.knowledges.mixin;

import band.kessokuteatime.knowledges.HudScene;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void knowledges$beginFrame(CallbackInfo ci) {
		HudScene.beginFrame();
	}

	@Inject(method = "close", at = @At("HEAD"))
	private void knowledges$releaseScene(CallbackInfo ci) {
		HudScene.close();
	}
}
