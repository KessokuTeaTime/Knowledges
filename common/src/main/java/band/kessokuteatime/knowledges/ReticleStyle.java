package band.kessokuteatime.knowledges;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public enum ReticleStyle {
	ORBIT, OPTIC, PIXEL, ADAPTIVE;

	public static final KeyMapping CYCLE = new KeyMapping(
			"key.knowledges.cycle_reticle", InputConstants.KEY_K, KeyMapping.Category.MISC);
	private static ReticleStyle current = ADAPTIVE;
	private static Path file;

	static ReticleStyle current() {
		return current;
	}

	public static void load(Path configDirectory) {
		file = configDirectory.resolve("knowledges/reticle.txt");
		HudFont.load(file.getParent());
		if (Files.exists(file)) {
			try {
				current = valueOf(Files.readString(file).strip().toUpperCase(Locale.ROOT));
			} catch (IOException | IllegalArgumentException error) {
				LogUtils.getLogger().warn("Cannot read reticle style from {}", file, error);
			}
		}
	}

	public static void handleInput(Hud hud) {
		if (!CYCLE.consumeClick()) return;
		do {
			current = switch (current) {
				case ORBIT -> OPTIC;
				case OPTIC -> PIXEL;
				case PIXEL -> ADAPTIVE;
				case ADAPTIVE -> ORBIT;
			};
		} while (CYCLE.consumeClick());
		String id = current.name().toLowerCase(Locale.ROOT);
		hud.setOverlayMessage(Component.translatable("reticle.knowledges." + id), false);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, id);
		} catch (IOException error) {
			LogUtils.getLogger().warn("Cannot save reticle style to {}", file, error);
		}
	}
}
