package band.kessokuteatime.knowledges.fabric;

import band.kessokuteatime.knowledges.HudFont;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class KnowledgesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HudFont.load(FabricLoader.getInstance().getConfigDir().resolve("knowledges"));
	}
}
