package band.kessokuteatime.knowledges;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public final class KnowledgesConfigScreen extends OptionsSubScreen {
	public KnowledgesConfigScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.literal("Knowledges"));
	}

	@Override
	protected void addOptions() {
		list.addBig(HudFont.LETTERS);
		list.addBig(HudFont.DIGITS);
	}
}
