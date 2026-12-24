package band.kessokuteatime.knowledges;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

record FocusRing(Matrix3x2fc pose, int x, int y, float radius, int color, float fraction,
                 float closure, float opacity, boolean living, boolean cooldown,
                 ReticleStyle style, ScreenRectangle bounds) implements GuiElementRenderState {
	private static final int STEPS = 96;
	private static final int QUARTER = STEPS / 4;
	private static final float[] X = new float[STEPS + 1];
	private static final float[] Y = new float[STEPS + 1];

	static {
		for (int i = 0; i <= STEPS; i++) {
			double angle = i * Math.TAU / STEPS;
			X[i] = (float) Math.sin(angle);
			Y[i] = (float) -Math.cos(angle);
		}
	}

	@Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
	@Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
	@Override public @Nullable ScreenRectangle scissorArea() { return null; }

	@Override
	public void buildVertices(VertexConsumer vertices) {
		switch (style) {
			case ORBIT -> orbit(vertices);
			case OPTIC -> optic(vertices);
			case PIXEL -> pixel(vertices);
		}
	}

	private void optic(VertexConsumer vertices) {
		float half = 6 + 6 * closure;
		float level = half * (1 - 2 * fraction);
		int accent = ARGB.color(opacity, color);
		int shadow = ARGB.color(0.78F * opacity, 0);
		int track = ARGB.color(0.92F * opacity, 0xECF4F8);
		for (int side = -1; side <= 1; side += 2) {
			float rail = side * radius;
			rect(vertices, rail, -half, side * 2, half * 2 + 1, shadow);
			rect(vertices, rail, -half, side, half * 2, track);
			// The scale opens vertically. Marks denote quarters, not extra data.
			for (int tick = -2; tick <= 2; tick++) {
				if (Math.abs(tick) == 1 && closure == 0) continue;
				float width = switch (Math.abs(tick)) {
					case 2 -> 3.5F;
					case 1 -> 2 * closure;
					default -> 5;
				};
				float top = tick * half / 2 - 0.5F;
				rect(vertices, rail, top, side * width, 2, shadow);
				rect(vertices, rail, top, side * width, 1, track);
			}
			if (closure > 0 && fraction > 0) {
				rect(vertices, rail, level, side * 1.8F, half - level, ARGB.color(opacity * closure, color));
			}
			float mark = level * closure;
			rect(vertices, rail, mark - 1, -side * 3.5F, 2.75F, shadow);
			rect(vertices, rail, mark - 1, -side * 3, 2, accent);
			rect(vertices, rail - side * 3, mark - 0.5F, -side, 1, accent);
		}
	}

	private void pixel(VertexConsumer vertices) {
		int edge = Math.round(radius);
		int accent = ARGB.color(opacity, color);
		int shadow = ARGB.color(0.72F * opacity, 0);
		for (int side = -1; side <= 1; side += 2) {
			for (int vertical = -1; vertical <= 1; vertical += 2) {
				int left = side * edge;
				int top = vertical * edge;
				int arm = vertical < 0 ? 6 - Math.round(4 * closure) : 6;
				rect(vertices, left, top + 1, -side * 2, -vertical * 6, shadow);
				rect(vertices, left, top + 1, -side * arm, -vertical * 2, shadow);
				rect(vertices, left, top, -side * 2, -vertical * 6, accent);
				rect(vertices, left - side * 2, top, -side * (arm - 2), -vertical * 2, accent);
			}
		}
		if (closure == 0) return;
		int filled = ARGB.color(opacity * closure, color);
		int empty = ARGB.color(opacity * closure * 0.65F, 0);
		// Ten two-pixel cells. Keep a partial final cell until the action completes.
		int count = fraction == 0 ? 0 : Math.max(1, (int) (fraction * 20));
		for (int i = 0; i < 10; i++) {
			int left = 3 * i - 14;
			rect(vertices, left, -16, 2, 3, empty);
			if (2 * i < count) rect(vertices, left, -16, Math.min(2, count - 2 * i), 2, filled);
		}
	}

	private void rect(VertexConsumer vertices, float left, float top, float width, float height, int tint) {
		if (width == 0 || height == 0) return;
		float x0 = x + Math.min(left, left + width);
		float x1 = x + Math.max(left, left + width);
		float y0 = y + Math.min(top, top + height);
		float y1 = y + Math.max(top, top + height);
		vertices.addVertexWith2DPose(pose, x0, y0).setColor(tint);
		vertices.addVertexWith2DPose(pose, x0, y1).setColor(tint);
		vertices.addVertexWith2DPose(pose, x1, y1).setColor(tint);
		vertices.addVertexWith2DPose(pose, x1, y0).setColor(tint);
	}

	private void orbit(VertexConsumer vertices) {
		// Leave the bottom quarter free for the vanilla attack indicator.
		int start = living ? 5 * STEPS / 8 : 0;
		int length = living ? 3 * QUARTER : STEPS;
		float end = fraction * length * (living ? 1 : closure);
		float halfSpan = QUARTER * (0.23F + 0.27F * closure);
		float outer = radius + 0.4F;
		float inner = outer - 1 - 0.7F * closure;
		int trackRgb = ARGB.scaleRGB(color, 1 - closure);
		for (int step = 0; step < length; step++) {
			int i = (start + step) % STEPS;
			// A transient cooldown must not remap the angle of mining progress.
			if (cooldown && i >= 3 * STEPS / 8 && i < 5 * STEPS / 8) continue;
			float distance = Math.abs(i % QUARTER + 0.5F - QUARTER / 2F);
			float alpha = opacity * Math.clamp(halfSpan + 0.5F - distance, 0F, 1F);
			if (alpha == 0) continue;
			band(vertices, i, outer, outer + 0.6F, Math.round(140 * alpha) << 24);
			int active = Math.round(255 * alpha) << 24 | color;
			if (step + 1 <= end) {
				band(vertices, i, inner, outer, active);
				continue;
			}
			int track = Math.round((210 - 92 * closure) * alpha) << 24;
			track |= trackRgb;
			band(vertices, i, inner, outer, track);
			if (step < end) {
				float dx = X[i] + (X[i + 1] - X[i]) * (end - step);
				float dy = Y[i] + (Y[i + 1] - Y[i]) * (end - step);
				band(vertices, i, dx, dy, inner, outer, active);
			}
		}
	}

	private void band(VertexConsumer vertices, int i, float inner, float outer, int tint) {
		band(vertices, i, X[i + 1], Y[i + 1], inner, outer, tint);
	}

	private void band(VertexConsumer vertices, int i, float dx, float dy, float inner, float outer, int tint) {
		vertex(vertices, X[i], Y[i], inner, tint);
		vertex(vertices, dx, dy, inner, tint);
		vertex(vertices, dx, dy, outer, tint);
		vertex(vertices, X[i], Y[i], outer, tint);
	}

	private void vertex(VertexConsumer vertices, float dx, float dy, float distance, int tint) {
		vertices.addVertexWith2DPose(pose, x + dx * distance, y + dy * distance).setColor(tint);
	}
}
