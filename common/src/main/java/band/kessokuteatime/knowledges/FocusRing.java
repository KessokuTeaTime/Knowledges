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
                 ScreenRectangle bounds) implements GuiElementRenderState {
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
