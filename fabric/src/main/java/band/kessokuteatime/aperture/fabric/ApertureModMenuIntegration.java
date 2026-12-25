package band.kessokuteatime.aperture.fabric;

import band.kessokuteatime.aperture.ApertureConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class ApertureModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return ApertureConfigScreen::new;
	}
}
