package band.kessokuteatime.aperture;

import com.mojang.logging.LogUtils;
import net.minecraft.client.OptionInstance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class HudFont {
	public static final OptionInstance<Boolean> LETTERS = OptionInstance.createBoolean(
			"options.aperture_hud.narrow_letters", false, value -> save("letters", value));
	public static final OptionInstance<Boolean> DIGITS = OptionInstance.createBoolean(
			"options.aperture_hud.narrow_digits", true, value -> save("digits", value));
	private static Path root;

	private HudFont() {}

	public static void load(Path directory) {
		root = directory;
		var previous = directory.resolveSibling("knowledges");
		if (Files.notExists(directory) && Files.isDirectory(previous)) {
			for (String key : new String[]{"letters", "digits", "glyphs"}) {
				var source = previous.resolve("narrow_" + key + ".txt");
				if (!Files.isRegularFile(source)) continue;
				try {
					Files.createDirectories(directory);
					Files.copy(source, directory.resolve(source.getFileName()));
				} catch (IOException error) {
					LogUtils.getLogger().warn("Cannot migrate {}", source, error);
				}
			}
		}
		var legacy = directory.resolve("narrow_glyphs.txt");
		load(LETTERS, "letters", legacy);
		load(DIGITS, "digits", legacy);
	}

	private static void load(OptionInstance<Boolean> option, String key, Path legacy) {
		var file = root.resolve("narrow_" + key + ".txt");
		if (!Files.exists(file)) file = legacy;
		if (!Files.exists(file)) return;
		try {
			option.set(Boolean.parseBoolean(Files.readString(file).strip()));
		} catch (IOException error) {
			LogUtils.getLogger().warn("Cannot read HUD font from {}", file, error);
		}
	}

	private static void save(String key, boolean narrow) {
		var file = root.resolve("narrow_" + key + ".txt");
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, Boolean.toString(narrow));
		} catch (IOException error) {
			LogUtils.getLogger().warn("Cannot save HUD font to {}", file, error);
		}
	}
}
