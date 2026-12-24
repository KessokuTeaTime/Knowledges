package band.kessokuteatime.knowledges;

import net.minecraft.core.BlockPos;

public interface MiningState {
	float knowledges$progress(BlockPos pos);
	long knowledges$lastBreak();
}
