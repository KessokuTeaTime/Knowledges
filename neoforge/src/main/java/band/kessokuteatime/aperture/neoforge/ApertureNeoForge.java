package band.kessokuteatime.aperture.neoforge;

import band.kessokuteatime.aperture.ApertureConfigScreen;
import band.kessokuteatime.aperture.HudFont;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = "aperture_hud", dist = Dist.CLIENT)
public final class ApertureNeoForge {
	public ApertureNeoForge(ModContainer container) {
		HudFont.load(FMLPaths.CONFIGDIR.get().resolve("aperture_hud"));
		container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ApertureConfigScreen(parent));
	}
}
