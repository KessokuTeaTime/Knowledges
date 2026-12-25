package band.kessokuteatime.aperture.fabric;

import band.kessokuteatime.aperture.HudFont;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class ApertureClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HudFont.load(FabricLoader.getInstance().getConfigDir().resolve("aperture_hud"));
	}
}
