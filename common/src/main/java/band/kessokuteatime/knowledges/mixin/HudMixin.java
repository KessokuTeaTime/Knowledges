package band.kessokuteatime.knowledges.mixin;

import band.kessokuteatime.knowledges.FocusHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
	@Unique
	private final FocusHud knowledges$focus = new FocusHud();

	// The first sprite follows vanilla's camera, spectator and debug visibility checks.
	@Inject(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void knowledges$drawFocus(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		this.knowledges$focus.draw(graphics);
	}
}
