package band.kessokuteatime.knowledges;

import org.jspecify.annotations.Nullable;

/** Sampled on the HUD thread. Direction changes keep the current radius and opacity. */
final class FocusMotion {
	private static final int DWELL_MS = 240;
	private static final int FINISH_MS = 100;

	private @Nullable Object target;
	private long lastFrame = -1;
	private long acquired;
	private long finished = -1;
	private boolean mining;
	private boolean metered;
	private float focus;
	private float closure;
	private float label;
	private float details;

	void update(long now, @Nullable Object next, boolean hasMeter, boolean digging, boolean inspect, long lastBreak) {
		long elapsed = now - lastFrame;
		if (lastFrame < 0 || elapsed < 0 || elapsed > 500) {
			target = null;
			focus = closure = label = details = 0;
			finished = -1;
			mining = metered = false;
			elapsed = 0;
		}
		if (mining && lastBreak >= lastFrame && lastBreak <= now && lastBreak >= 0) finished = lastBreak;
		lastFrame = now;
		if (next != target) {
			// Don't let a previous target lend its dwell time or text to a different one.
			acquired = now;
			label = details = 0;
			target = next;
		}
		mining = digging;
		if (next != null) metered = hasMeter;
		if (hasMeter) finished = -1;
		boolean finishing = finishing();
		focus = approach(focus, next != null || finishing, elapsed / 125F);
		closure = approach(closure, metered || finishing, elapsed / 115F);
		if (next == null) return;
		boolean immediate = inspect || digging;
		long dwell = now - acquired - DWELL_MS;
		float fade = (immediate || label > 0 ? elapsed : Math.min(elapsed, Math.max(0, dwell))) / 100F;
		label = approach(label, immediate || dwell >= 0, fade);
		details = approach(details, inspect, elapsed / 100F);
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

	float radius() {
		float t = finished < 0 ? 1 : Math.min(1, (lastFrame - finished) / 200F);
		return 15 - 3 * opacity() + closure() + 8 * t * (1 - t);
	}
}
