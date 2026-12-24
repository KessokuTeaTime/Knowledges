package band.kessokuteatime.knowledges.neoforge;

import band.kessokuteatime.knowledges.ReticleStyle;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@Mod(value = "knowledges", dist = Dist.CLIENT)
public final class KnowledgesNeoForge {
	public KnowledgesNeoForge(IEventBus bus) {
		bus.addListener((RegisterKeyMappingsEvent event) -> {
			event.register(ReticleStyle.CYCLE);
			ReticleStyle.load(FMLPaths.CONFIGDIR.get());
		});
	}
}
