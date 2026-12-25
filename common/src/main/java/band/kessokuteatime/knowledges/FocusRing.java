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
                 float closure, float opacity, float trail, int stages, boolean living, boolean cooldown,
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

	@Override
	public RenderPipeline pipeline() {
		return RenderPipelines.GUI;
	}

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
		int ink = ARGB.color(opacity, color);
		float half = 5 + 5 * closure;
		float cursor = (1 - 2 * fraction) * (half - 0.5F) * closure;
		float stroke = 0.75F;
		for (int side = -1; side <= 1; side += 2) {
			float rail = side * (radius + 1);
			rect(vertices, rail, -half, side * stroke, 2 * half, ink);
			rect(vertices, rail, -half, -side * 2, stroke, ink);
			rect(vertices, rail, half - stroke, -side * 2, stroke, ink);
			if (trail > fraction) {
				float lost = (trail - fraction) * (2 * half - 1) * closure;
				rect(vertices, rail + side * stroke, cursor - lost, side * 2, lost, ARGB.color(opacity * 0.8F, 0xFFE3BB));
			}
			for (int i = 1; i < stages; i++) {
				rect(vertices, rail, half * (1 - 2F * i / stages), -side * 1.5F, stroke, ARGB.color(opacity * closure, color));
			}
			rect(vertices, rail + side * stroke, cursor - 0.5F, side * 3, 1, ink);
		}
	}

	private void pixel(VertexConsumer vertices) {
		int accent = ARGB.color(opacity, color);
		// The 29 px frame and the cells share the same edges around the centre texel.
		for (int side = -1; side <= 1; side += 2) {
			int left = side < 0 ? -14 : 15;
			for (int vertical = -1; vertical <= 1; vertical += 2) {
				int top = vertical < 0 ? -14 : 15;
				rect(vertices, left, top, -side * 6, -vertical, accent);
				rect(vertices, left, top - vertical, -side, -vertical * 5, accent);
			}
		}
		if (closure == 0) return;
		// Centre ten square cells with a one-pixel gutter and no partial rectangles.
		int filled = ARGB.color(opacity * closure, color);
		int empty = ARGB.color(opacity * closure * 0.6F, 0x102027);
		int cells = stages > 0 ? stages : 10;
		int count = fraction == 1 ? cells : Math.min(cells - 1, Math.round(fraction * cells));
		int lost = Math.round(trail * cells);
		for (int i = 0; i < cells; i++) {
			int left = Math.round(30F * i / cells);
			int right = Math.round(30F * (i + 1) / cells);
			int tint = i < count ? filled : i < lost ? ARGB.color(opacity, 0xFFE3BB) : empty;
			rect(vertices, left - 14, -18, right - left - 1, 2, tint);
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
		float halfSpan = QUARTER * (0.16F + 0.34F * closure);
		float outer = radius + 0.4F;
		float inner = outer - 0.85F - 0.35F * closure;
		int trackRgb = ARGB.scaleRGB(color, 1 - 0.88F * closure);
		for (int step = 0; step < length; step++) {
			int i = (start + step) % STEPS;
			// A transient cooldown must not remap the angle of mining progress.
			if (cooldown && i >= 3 * STEPS / 8 && i < 5 * STEPS / 8) continue;
			if (stages > 0 && closure > 0.95F && step * stages % STEPS < 2 * stages) continue;
			float distance = Math.abs(i % QUARTER + 0.5F - QUARTER / 2F);
			float alpha = opacity * Math.clamp(halfSpan + 0.5F - distance, 0F, 1F);
			if (alpha == 0) continue;
			int active = Math.round(255 * alpha) << 24 | color;
			if (step + 1 <= end) {
				band(vertices, i, inner, outer, active);
				continue;
			}
			if (step < trail * length) {
				band(vertices, i, inner, outer, ARGB.color(alpha, 0xFFE3BB));
				continue;
			}
			int track = Math.round((236 - 114 * closure) * alpha) << 24;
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
