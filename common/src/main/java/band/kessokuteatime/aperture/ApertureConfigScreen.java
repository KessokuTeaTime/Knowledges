package band.kessokuteatime.aperture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public final class ApertureConfigScreen extends OptionsSubScreen {
	public ApertureConfigScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.literal("Aperture HUD"));
	}

	@Override
	protected void addOptions() {
		list.addBig(HudFont.LETTERS);
		list.addBig(HudFont.DIGITS);
	}
}
