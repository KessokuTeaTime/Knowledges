package band.kessokuteatime.aperture.mixin;

import band.kessokuteatime.aperture.FocusHud;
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
	private final FocusHud aperture_hud$focus = new FocusHud();

	// The first sprite follows vanilla's camera, spectator and debug visibility checks.
	@Inject(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void aperture_hud$drawFocus(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		this.aperture_hud$focus.draw(graphics);
	}

	// Let vanilla decide charge, reach and readiness. Only replace the terminal sprite draws.
	@Inject(method = "extractCrosshair", cancellable = true, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/gui/Hud;CROSSHAIR_ATTACK_INDICATOR_BACKGROUND_SPRITE:Lnet/minecraft/resources/Identifier;"))
	private void aperture_hud$charge(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		aperture_hud$focus.drawAttack(graphics, false);
		ci.cancel();
	}

	@Inject(method = "extractCrosshair", cancellable = true, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/gui/Hud;CROSSHAIR_ATTACK_INDICATOR_FULL_SPRITE:Lnet/minecraft/resources/Identifier;"))
	private void aperture_hud$ready(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		aperture_hud$focus.drawAttack(graphics, true);
		ci.cancel();
	}
}
