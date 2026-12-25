package band.kessokuteatime.knowledges;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;

sealed interface FocusContents {
	record Smelting(float progress, ItemStack input, ItemStack fuel, ItemStack output) implements FocusContents {}
	record Storage(List<ItemStack> items) implements FocusContents {}

	interface Source {
		@Nullable FocusContents read(GuiGraphicsExtractor graphics, HitResult hit);
	}
}
