package band.kessokuteatime.knowledges.mixin;

import band.kessokuteatime.knowledges.FocusHud;
import band.kessokuteatime.knowledges.ReticleStyle;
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

	@Inject(method = "tick", at = @At("TAIL"))
	private void knowledges$cycleStyle(boolean paused, CallbackInfo ci) {
		ReticleStyle.handleInput((Hud) (Object) this);
	}

	// The first sprite follows vanilla's camera, spectator and debug visibility checks.
	@Inject(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void knowledges$drawFocus(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		this.knowledges$focus.draw(graphics);
	}

	// Let vanilla decide charge, reach and readiness. Only replace the terminal sprite draws.
	@Inject(method = "extractCrosshair", cancellable = true, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/gui/Hud;CROSSHAIR_ATTACK_INDICATOR_BACKGROUND_SPRITE:Lnet/minecraft/resources/Identifier;"))
	private void knowledges$charge(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		knowledges$focus.drawAttack(graphics, false);
		ci.cancel();
	}

	@Inject(method = "extractCrosshair", cancellable = true, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/gui/Hud;CROSSHAIR_ATTACK_INDICATOR_FULL_SPRITE:Lnet/minecraft/resources/Identifier;"))
	private void knowledges$ready(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		knowledges$focus.drawAttack(graphics, true);
		ci.cancel();
	}
}
