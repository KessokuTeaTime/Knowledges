package band.kessokuteatime.knowledges;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import snownee.jade.addon.vanilla.FurnaceProvider;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.JadeIds;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IWailaConfig;
import snownee.jade.api.ui.BoxElement;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ViewGroup;
import snownee.jade.overlay.OverlayRenderer;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.Set;

@WailaPlugin
public final class JadePlugin implements IWailaPlugin {
	private static final StreamCodec<RegistryFriendlyByteBuf, Map.Entry<Identifier, List<ViewGroup<ItemStack>>>> STORAGE =
			ViewGroup.listCodec(ItemStack.OPTIONAL_STREAM_CODEC);
	private static final Set<Identifier> BASIC = Set.of(JadeIds.CORE_OBJECT_NAME, JadeIds.CORE_ROOT_ICON,
			JadeIds.CORE_MOD_NAME, JadeIds.MC_HARVEST_TOOL, JadeIds.MC_BREAKING_PROGRESS,
			JadeIds.MC_CROP_PROGRESS, JadeIds.MC_ENTITY_HEALTH, JadeIds.MC_ENTITY_ARMOR);

	private WeakReference<Accessor<?>> target = new WeakReference<>(null);
	private long tick;
	private @Nullable FocusContents contents;
	private @Nullable GuiGraphicsExtractor frame;

	@Override
	public void registerClient(IWailaClientRegistration registration) {
		FocusHud.contentsSource = this::read;
		registration.addTooltipCollectedCallback(Integer.MAX_VALUE, this::collect);
		registration.addBeforeRenderCallback((root, animation, graphics, accessor) -> {
			// Both 26.3.5 loaders return early on true, contrary to the callback Javadoc.
			boolean handled = frame == graphics && target.get() == accessor && !JadeUI.isPinned();
			frame = null;
			return handled;
		});
	}

	private void collect(BoxElement root, Accessor<?> accessor) {
		frame = null;
		target.clear();
		contents = null;
		if (accessor.isServersideContent()) return;
		// Only consume rows Jade actually chose to show. Leave unknown plugins, locks and loot notices intact.
		boolean furnace = false;
		boolean storage = false;
		for (var line : root.getTooltip().lines) {
			for (var part : line.elements()) {
				if (!(part instanceof Element element)) return;
				var tag = element.getTag();
				if (tag == null) return;
				if (JadeIds.MC_FURNACE.equals(tag)) {
					furnace = true;
				} else if (JadeIds.UNIVERSAL_ITEM_STORAGE.equals(tag)) {
					storage = true;
					if (element instanceof BoxElement) return;
				} else if (!BASIC.contains(tag)) return;
			}
		}
		if (furnace || storage) {
			if (!(accessor instanceof BlockAccessor block) || furnace && storage) return;
			// Jade verifies coordinates, but a replacement at the same position can inherit the last response.
			var id = block.getServerData().getStringOr("BlockId", "");
			if (id.isEmpty()) return;
			if (id.equals(BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString())) {
				contents = furnace ? smelting(block) : storage(block);
				if (contents == null) return;
			}
		}
		tick = accessor.getLevel().getGameTime();
		target = new WeakReference<>(accessor);
	}

	private static FocusContents.@Nullable Smelting smelting(BlockAccessor block) {
		if (!(block.getBlock() instanceof AbstractFurnaceBlock)
				|| !(block.getBlockEntity() instanceof AbstractFurnaceBlockEntity)) return null;
		var data = FurnaceProvider.INSTANCE.decodeFromData(block).orElse(null);
		if (data == null || data.inventory().size() != 3) return null;
		var slots = data.inventory();
		float progress = data.total() > 0 ? (float) data.progress() / data.total() : 0;
		return new FocusContents.Smelting(progress, slots.get(0), slots.get(1), slots.get(2));
	}

	// Jade wraps small inventories in text rows. Decode only the default, ungrouped provider.
	private static FocusContents.@Nullable Storage storage(BlockAccessor block) {
		var tag = block.getServerData().get(JadeIds.UNIVERSAL_ITEM_STORAGE.toString());
		if (tag == null) return null;
		var entry = block.decodeFromNbt(STORAGE, tag).orElse(null);
		if (entry == null || !JadeIds.UNIVERSAL_ITEM_STORAGE_DEFAULT.equals(entry.getKey())
				|| entry.getValue().size() != 1) return null;
		var items = entry.getValue().getFirst().views;
		int limit = IWailaConfig.get().plugin().getInt(block.showDetails()
				? JadeIds.UNIVERSAL_ITEM_STORAGE_DETAILED_AMOUNT : JadeIds.UNIVERSAL_ITEM_STORAGE_NORMAL_AMOUNT);
		if (items.isEmpty() || limit <= 0) return null;
		if (items.size() > limit) items = items.subList(0, limit);
		for (var stack : items) {
			// Jade caps the wire count at 99 and stores the aggregate separately.
			if (stack.getCount() != 99) continue;
			var data = stack.get(DataComponents.CUSTOM_DATA);
			if (data != null) stack.setCount(data.copyTag().getIntOr("__JadeCount", 99));
		}
		return new FocusContents.Storage(items);
	}

	private @Nullable FocusContents read(GuiGraphicsExtractor graphics, HitResult hit) {
		var accessor = target.get();
		var level = Minecraft.getInstance().level;
		if (accessor == null || level == null || accessor.getLevel() != level || tick != level.getGameTime()
				|| JadeUI.isPinned() || !OverlayRenderer.shouldShow()) return null;
		if (accessor instanceof BlockAccessor block && hit instanceof BlockHitResult aim) {
			var pos = aim.getBlockPos();
			if (hit.getType() != HitResult.Type.BLOCK || !block.getPosition().equals(pos)
					|| block.getBlock() != level.getBlockState(pos).getBlock()
					|| block.getBlockEntity() != level.getBlockEntity(pos)) return null;
		} else if (!(accessor instanceof EntityAccessor entity && hit instanceof EntityHitResult aim
				&& entity.getEntity() == aim.getEntity())) return null;
		frame = graphics;
		return contents;
	}
}
