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
                 float closure, float opacity, float trail, int stages, boolean living,
                 float roundness, float rails, float scan, float settle, ScreenRectangle bounds) implements GuiElementRenderState {
	private static final int STEPS = 96;
	private static final int QUARTER = STEPS / 4;
	private static final float[] X = new float[STEPS + 1];
	private static final float[] SQUARE = new float[STEPS + 1];
	private static final float[] Y = new float[STEPS + 1];

	static {
		for (int i = 0; i <= STEPS; i++) {
			double angle = i * Math.TAU / STEPS;
			X[i] = (float) Math.sin(angle);
			Y[i] = (float) -Math.cos(angle);
			SQUARE[i] = 1 / Math.max(Math.abs(X[i]), Math.abs(Y[i]));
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
		// Measure each quadrant from its vertical axis. Corners extend toward both axes
		// for a ring, or travel toward the horizontal axis to form the two side rails.
		float from = 8 * (1 - roundness) + 6 * rails;
		float to = 16 + 8 * (roundness + rails);
		float extent = radius - settle;
		float outer = extent + 0.5F;
		float inner = outer - 1.1F;
		int start = living ? 5 * STEPS / 8 : 0;
		int length = living ? 3 * QUARTER : STEPS;
		for (int i = 0; i < STEPS; i++) {
			int axis = i % (2 * QUARTER);
			int distance = Math.min(axis, 2 * QUARTER - 1 - axis);
			float alpha = Math.min(distance + 1 - from, to - distance);
			if (alpha <= 0) continue;
			alpha = Math.min(1, alpha);
			int step = (i + STEPS - start) % STEPS;
			int rgb = color;
			if (step >= length || (stages > 0 && step * stages % STEPS < 2 * stages)) {
				alpha *= 1 - roundness;
				if (alpha == 0) continue;
			} else if (roundness > 0 && step + 0.5F >= fraction * length) {
				if (step + 0.5F < trail * length) rgb = 0xFFE3BB;
				else {
					rgb = ARGB.scaleRGB(color, 1 - 0.85F * roundness);
					alpha *= 1 - 0.42F * roundness;
				}
			}
			float a = SQUARE[i] + (1 - SQUARE[i]) * roundness;
			float b = SQUARE[i + 1] + (1 - SQUARE[i + 1]) * roundness;
			int ink = ARGB.color(opacity * alpha, rgb);
			vertex(vertices, X[i], Y[i], inner * a, ink);
			vertex(vertices, X[i + 1], Y[i + 1], inner * b, ink);
			vertex(vertices, X[i + 1], Y[i + 1], outer * b, ink);
			vertex(vertices, X[i], Y[i], outer * a, ink);
		}
		if (rails > 0) {
			float half = extent * 0.76F;
			int ink = ARGB.color(opacity * rails, color);
			for (int sign = -1; sign <= 1; sign += 2) {
				float edge = sign * extent;
				for (int mark = -2; mark <= 2; mark++) {
					rect(vertices, edge, mark * half / 2 - 0.5F, -sign * (Math.abs(mark) == 2 ? 3 : 1.5F), 1, ink);
				}
				if (closure > 0) rect(vertices, edge + sign * 0.5F, half * (1 - 2 * fraction) - 0.75F, sign * 3, 1.5F, ink);
			}
		}
		if (scan > 0) {
			float offset = 2 * scan - 1;
			float span = (extent - 1) * (1 - roundness * (1 - (float) Math.sqrt(1 - offset * offset)));
			float gap = Math.clamp(6 - Math.abs(offset * extent), 0, 4);
			int ink = ARGB.color(opacity * 2.6F * scan * (1 - scan), color);
			for (int side = -1; side <= 1; side += 2) {
				rect(vertices, gap * side, offset * (extent - 1) - 0.5F, side * (span - gap), 1, ink);
			}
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

	private void vertex(VertexConsumer vertices, float dx, float dy, float distance, int tint) {
		vertices.addVertexWith2DPose(pose, x + dx * distance, y + dy * distance).setColor(tint);
	}

	/** A second, inward track keeps attack charge independent of health and mining. */
	record Attack(Matrix3x2fc pose, int x, int y, float curve, float charge, boolean ready,
	              ScreenRectangle bounds) implements GuiElementRenderState {
		@Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
		@Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
		@Override public @Nullable ScreenRectangle scissorArea() { return null; }

		@Override
		public void buildVertices(VertexConsumer vertices) {
			for (int side = -1; side <= 1; side += 2) {
				if (ready) {
					// Keep the tip outside the crosshair and the base inside the charge track.
					int gold = 0xFFFFE8A3;
					float edge = x + side * 10;
					float tip = x + side * 7.5F;
					vertices.addVertexWith2DPose(pose, edge, y - side * 2).setColor(gold);
					vertices.addVertexWith2DPose(pose, tip, y - side * 0.5F).setColor(gold);
					vertices.addVertexWith2DPose(pose, tip, y + side * 0.5F).setColor(gold);
					vertices.addVertexWith2DPose(pose, edge, y + side * 2).setColor(gold);
					continue;
				}
				for (int step = 0; step < 16; step++) {
					int tint = step < charge * 16 ? 0xFFFFFFFF : 0x900F151A;
					int i = side > 0 ? 31 - step : 64 + step;
					int j = i + 1;
					point(vertices, i, side, 9.0F, tint);
					point(vertices, j, side, 9.0F, tint);
					point(vertices, j, side, 10.25F, tint);
					point(vertices, i, side, 10.25F, tint);
				}
			}
		}

		private void point(VertexConsumer vertices, int i, int side, float r, int tint) {
			float dx = r * (side + curve * (X[i] - side));
			float dy = (12 + curve * (r - 12)) * Y[i];
			vertices.addVertexWith2DPose(pose, x + dx, y + dy).setColor(tint);
		}
	}
}
