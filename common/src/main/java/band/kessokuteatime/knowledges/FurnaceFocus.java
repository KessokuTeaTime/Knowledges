package band.kessokuteatime.knowledges;

import band.kessokuteatime.knowledges.mixin.FurnaceAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.concurrent.CompletableFuture;

import static net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.DATA_COOKING_PROGRESS;
import static net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.DATA_COOKING_TOTAL_TIME;
import static net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.DATA_LIT_TIME;

/** Vanilla only sends timers to an open menu. Never read a server world on the HUD thread. */
final class FurnaceFocus {
	record Timers(float progress, int fuelTicks, ItemStack input) {}

	private WeakReference<AbstractFurnaceBlockEntity> target = new WeakReference<>(null);
	private @Nullable CompletableFuture<Timers> pending;
	private @Nullable Timers sample;
	private long nextTick;

	@Nullable Timers read(Minecraft client, BlockPos pos) {
		var server = client.getSingleplayerServer();
		var level = client.level;
		if (server == null || level == null || !(level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)) {
			return null;
		}
		long tick = level.getGameTime();
		if (target.get() != furnace || tick > nextTick + 2) {
			target = new WeakReference<>(furnace);
			pending = null;
			sample = null;
			nextTick = tick;
		}
		if (pending != null && pending.isDone()) {
			sample = pending.getNow(null);
			pending = null;
		}
		if (pending == null && tick >= nextTick) {
			nextTick = tick + 2;
			var dimension = level.dimension();
			pending = server.submit(() -> {
				var world = server.getLevel(dimension);
				if (world == null || !world.hasChunkAt(pos) || !(world.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity source)) {
					return null;
				}
				var data = ((FurnaceAccess) source).knowledges$timers();
				int total = data.get(DATA_COOKING_TOTAL_TIME);
				float fraction = total > 0 ? (float) data.get(DATA_COOKING_PROGRESS) / total : 0;
				return new Timers(fraction, data.get(DATA_LIT_TIME), source.getItem(0).copyWithCount(1));
			});
		}
		return sample;
	}
}
