package band.kessokuteatime.knowledges;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/** Sampled on the HUD thread. Direction changes keep the current radius and opacity. */
final class FocusMotion {
	private static final int DWELL_MS = 320;
	private static final int DETAILS_MS = 900;
	private static final int FINISH_MS = 100;
	private static final List<TagKey<Block>> FAMILIES = List.of(
			BlockTags.ORES, BlockTags.LOGS, BlockTags.PLANKS, BlockTags.LEAVES,
			BlockTags.CONCRETE, BlockTags.CONCRETE_POWDERS, BlockTags.WOOL, BlockTags.TERRACOTTA,
			BlockTags.BASE_STONE_OVERWORLD, BlockTags.BASE_STONE_NETHER, BlockTags.STONE_BRICKS,
			BlockTags.SAND, BlockTags.DIRT, BlockTags.CROPS);

	private static boolean related(Block a, Block b) {
		if (a == b || a instanceof AbstractFurnaceBlock && b instanceof AbstractFurnaceBlock
				|| a instanceof CropBlock && b instanceof CropBlock) return true;
		for (var family : FAMILIES) {
			if (a.defaultBlockState().is(family) && b.defaultBlockState().is(family)) return true;
		}
		return false;
	}

	private @Nullable Object target;
	private @Nullable BlockPos position;
	final Reveal title = new Reveal(), status = new Reveal(), info = new Reveal(), defense = new Reveal(), positionText = new Reveal();
	private boolean immediate;
	private float lastHealth, lostFrom;
	private long damagedAt;

	float damageTrail(float health) {
		if (immediate || health > lastHealth) lostFrom = health;
		else if (health < lastHealth) {
			lostFrom = lastHealth;
			damagedAt = lastFrame;
		}
		lastHealth = health;
		float t = Math.clamp((lastFrame - damagedAt - 120) / 340F, 0F, 1F);
		return health + (lostFrom - health) * (1 - smooth(t));
	}
	private long switchedAt;
	private boolean handoff;
	private boolean placed;
	private boolean wasFlanked;
	private long movedAt;
	private int fromX, fromY, rowX, rowY;

	void moveRow(int x, int y, boolean flanked) {
		if (!placed || immediate) {
			movedAt = -1;
		} else if (flanked != wasFlanked) {
			fromX = rowX;
			fromY = rowY;
			movedAt = lastFrame;
		}
		placed = true;
		wasFlanked = flanked;
		float t = movedAt < 0 ? 1 : smooth(Math.min(1F, (lastFrame - movedAt) / 180F));
		// Follow the outside of the reticle: clear the lower edge before moving inward.
		float early = t * (2 - t), late = t * t;
		rowX = x + Math.round((fromX - x) * (1 - (flanked ? early : late)));
		rowY = y + Math.round((fromY - y) * (1 - (flanked ? late : early)));
	}

	int rowX() { return rowX; }
	int rowY() { return rowY; }
	float leaving() { return handoff ? 1 - smooth(Math.min(1F, (lastFrame - switchedAt) / 100F)) : 0; }

	final class Reveal {
		private int targetWidth;
		private float start;
		private long changed;
		private @Nullable String currentText;
		private @Nullable String previous;
		private long rolledAt;

		@Nullable String previous(String text) {
			if (!text.equals(currentText)) {
				// A rapidly changing distance must not keep the digits permanently in transit.
				previous = previous == null || lastFrame - rolledAt >= 120 ? currentText : null;
				currentText = text;
				rolledAt = lastFrame;
			}
			if (immediate || lastFrame - rolledAt >= 120) previous = null;
			return previous;
		}

		int roll() { return Math.round(9 * smooth((lastFrame - rolledAt) / 120F)); }

		private float current() {
			float t = Math.min(1, (lastFrame - changed) / 160F);
			return start + (targetWidth - start) * smooth(t);
		}

		int width(int next) {
			if (next == 0) currentText = previous = null;
			if (immediate || next == 0) {
				start = targetWidth = next;
			} else if (targetWidth != next) {
				start = current();
				targetWidth = next;
				changed = lastFrame;
			}
			return Math.round(current());
		}
	}

	private long lastFrame = -1;
	private long acquired;
	private long scanStarted;
	private long renamed = -1;

	float titleChange() {
		return renamed < 0 ? 1 : smooth(Math.min(1F, (lastFrame - renamed) / 140F));
	}
	private int dwell;
	private boolean scanned;
	private float roundness;
	private float rails;

	float roundness() { return smooth(roundness); }
	float rails() { return smooth(rails); }

	float scan() {
		if (scanned || target == null || finishing() || handoff) return 0;
		float t = (lastFrame - scanStarted - 70F) / (DWELL_MS - 70F);
		return t > 0 && t < 1 ? smooth(t) : 0;
	}

	float settle() {
		if (scanned || handoff || target == null || finishing()) return 0;
		long elapsed = lastFrame - scanStarted - DWELL_MS;
		if (elapsed < -70 || elapsed >= 130) return 0;
		return smooth(elapsed < 0 ? 1 + elapsed / 70F : 1 - elapsed / 130F);
	}

	private long finished = -1;
	private boolean mining;
	private boolean metered;
	private float focus;
	private float closure;
	private float label;
	private float details;

	void update(long now, @Nullable Object next, @Nullable BlockPos pos, boolean hasMeter,
	            boolean digging, boolean inspect, long lastBreak) {
		long elapsed = now - lastFrame;
		if (lastFrame < 0 || elapsed < 0 || elapsed > 500) {
			target = null;
			roundness = rails = focus = closure = label = details = 0;
			finished = -1;
			mining = metered = false;
			elapsed = 0;
		}
		if (mining && lastBreak >= lastFrame && lastBreak <= now && lastBreak >= 0) finished = lastBreak;
		lastFrame = now;
		immediate = inspect;
		if (inspect) {
			handoff = false;
			renamed = -1;
		}
		boolean changed = !Objects.equals(next, target);
		if (changed || !Objects.equals(pos, position)) {
			if (target instanceof Block before && next instanceof Block after && related(before, after)) {
				// A sweep can finish one scan, but text still needs a pause on a block.
				if (label == 0) acquired = now;
				if (changed && label > 0 && !inspect) renamed = now;
			} else {
				acquire(now, next, inspect);
			}
			target = next;
			position = pos;
		}
		mining = digging;
		if (next != null) metered = hasMeter;
		if (hasMeter) finished = -1;
		boolean finishing = finishing();
		focus = approach(focus, next != null || finishing, elapsed / 125F);
		closure = approach(closure, metered || finishing, elapsed / 115F);
		if (next == null) {
			if (focus == 0) roundness = rails = 0;
			return;
		}
		boolean gauge = !digging && (next instanceof AbstractFurnaceBlock
				|| next instanceof net.minecraft.world.level.material.Fluid);
		boolean round = !gauge && (hasMeter || finishing);
		float morph = inspect ? 1 : Math.min(1F, elapsed / 195F);
		roundness = approach(roundness, round, morph);
		rails = approach(rails, gauge, morph);
		if (inspect || digging) scanned = true;
		if (inspect) {
			focus = label = details = 1;
			closure = hasMeter ? 1 : 0;
			return;
		}
		long age = now - acquired;
		label = reveal(label, age - dwell, elapsed, 140);
		details = reveal(details, age - DETAILS_MS, elapsed, 240);
	}

	private void acquire(long now, @Nullable Object next, boolean inspect) {
		handoff = !inspect && label >= 0.99F && next != null && target != null;
		switchedAt = acquired = scanStarted = now;
		renamed = -1;
		dwell = handoff ? 150 : DWELL_MS;
		lastHealth = lostFrom = 0;
		placed = scanned = false;
		title.width(0);
		status.width(0);
		info.width(0);
		defense.width(0);
		positionText.width(0);
		label = details = 0;
	}

	private static float reveal(float value, long sinceStart, long elapsed, int duration) {
		// Releasing a short manual inspection returns to the natural dwell stage.
		return sinceStart < 0 ? Math.max(0, value - elapsed / 100F)
				: Math.max(value, Math.min(1, (float) sinceStart / duration));
	}

	private static float approach(float value, boolean increasing, float step) {
		return Math.clamp(increasing ? value + step : value - step, 0F, 1F);
	}

	private static float smooth(float t) {
		return t * t * (3 - 2 * t);
	}

	boolean finishing() { return finished >= 0 && lastFrame - finished < FINISH_MS; }
	float opacity() { return smooth(focus); }
	float closure() { return smooth(closure); }
	float label() { return smooth(label); }
	float details() { return smooth(details); }

	float guideOpacity() {
		if (scanned || handoff) return 0;
		// Clear the underline before the secondary row occupies its space.
		return label() * smooth(Math.clamp((DETAILS_MS - (lastFrame - acquired)) / 180F, 0F, 1F));
	}

	float radius() {
		float t = finished < 0 ? 1 : Math.min(1, (lastFrame - finished) / 200F);
		return 15 - 3 * opacity() + closure() + 8 * t * (1 - t);
	}
}
