package band.kessokuteatime.knowledges.neoforge;

import band.kessokuteatime.knowledges.KnowledgesConfigScreen;
import band.kessokuteatime.knowledges.ReticleStyle;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = "knowledges", dist = Dist.CLIENT)
public final class KnowledgesNeoForge {
	public KnowledgesNeoForge(IEventBus bus, ModContainer container) {
		container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new KnowledgesConfigScreen(parent));
		bus.addListener((RegisterKeyMappingsEvent event) -> {
			event.register(ReticleStyle.CYCLE);
			ReticleStyle.load(FMLPaths.CONFIGDIR.get());
		});
	}
}
