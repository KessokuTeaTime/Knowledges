package band.kessokuteatime.knowledges.fabric;

import band.kessokuteatime.knowledges.ReticleStyle;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;

public final class KnowledgesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(ReticleStyle.CYCLE);
		ReticleStyle.load(FabricLoader.getInstance().getConfigDir());
	}
}
