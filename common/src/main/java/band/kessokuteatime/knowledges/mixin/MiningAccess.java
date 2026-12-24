package band.kessokuteatime.knowledges.mixin;

import band.kessokuteatime.knowledges.MiningState;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MiningAccess implements MiningState {
	@Shadow private BlockPos destroyBlockPos;
	@Shadow private float destroyProgress;
	@Unique private long knowledges$lastBreak = -1;

	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void knowledges$onBreak(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
		if (result.getReturnValueZ()) knowledges$lastBreak = Util.getMillis();
	}

	@Override
	public float knowledges$progress(BlockPos pos) {
		return pos.equals(destroyBlockPos) ? destroyProgress : 0;
	}

	@Override
	public long knowledges$lastBreak() {
		return knowledges$lastBreak;
	}
}
