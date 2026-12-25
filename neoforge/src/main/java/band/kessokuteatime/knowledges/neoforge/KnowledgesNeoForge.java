package band.kessokuteatime.knowledges.neoforge;

import band.kessokuteatime.knowledges.KnowledgesConfigScreen;
import band.kessokuteatime.knowledges.HudFont;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = "knowledges", dist = Dist.CLIENT)
public final class KnowledgesNeoForge {
	public KnowledgesNeoForge(ModContainer container) {
		HudFont.load(FMLPaths.CONFIGDIR.get().resolve("knowledges"));
		container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new KnowledgesConfigScreen(parent));
	}
}
