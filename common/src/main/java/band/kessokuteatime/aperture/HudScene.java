package band.kessokuteatime.aperture;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/** Render-thread snapshot, shared by all HUD glyphs in one GUI pass. */
public final class HudScene {
	private static final RenderPipeline BACKGROUND = RenderPipeline.builder()
			.withLocation(Identifier.parse("aperture_hud:hud_background"))
			.withVertexShader("core/screenquad")
			.withFragmentShader(Identifier.parse("aperture_hud:core/hud_background"))
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
			.withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RGBA8_UNORM, 15))
			.withPrimitiveTopology(PrimitiveTopology.TRIANGLES).build();
	private static @Nullable GpuTextureView view;
	private static boolean captured;

	private HudScene() {}

	public static void beginFrame() {
		captured = false;
	}

	// Texture setups are resolved during GUI mesh preparation, before the GUI pass writes to the target.
	static GpuTextureView capture() {
		if (captured) return view;
		var client = Minecraft.getInstance();
		var target = client.gameRenderer.mainRenderTarget();
		var window = client.getWindow();
		var device = RenderSystem.getDevice();
		int w = Math.min(target.width, 416 * window.getGuiScale());
		int h = Math.min(target.height, 128 * window.getGuiScale());
		if (view == null || view.texture().getWidth(0) != w || view.texture().getHeight(0) != h) {
			close();
			view = device.createTextureView(device.createTexture("Aperture HUD contrast",
					GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, w, h, 1, 1));
		}
		var extent = new Vector4f(view.texture().getWidth(0) / (float) target.width,
				view.texture().getHeight(0) / (float) target.height, 0, 0);
		var region = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), extent);
		// A separate pass avoids sampling the active color attachment and works around
		// 26.3 OpenGL treating subregion copy extents as absolute end coordinates.
		try (var pass = device.createCommandEncoder().createRenderPass(() -> "HUD background", view, Optional.empty())) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(BACKGROUND));
			pass.setUniform("DynamicTransforms", region);
			pass.setUniform("InSampler", target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			pass.draw(3, 1, 0, 0);
		}
		captured = true;
		return view;
	}

	public static void close() {
		if (view == null) return;
		var texture = view.texture();
		view.close();
		texture.close();
		view = null;
		captured = false;
	}
}
