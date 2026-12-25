package band.kessokuteatime.aperture;

import net.minecraft.core.BlockPos;

public interface MiningState {
	float aperture_hud$progress(BlockPos pos);
	long aperture_hud$lastBreak();
}
