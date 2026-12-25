package band.kessokuteatime.knowledges.fabric;

import band.kessokuteatime.knowledges.KnowledgesConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class KnowledgesModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return KnowledgesConfigScreen::new;
	}
}
