package band.kessokuteatime.aperture;

import band.kessokuteatime.aperture.mixin.GraphicsAccess;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

record HudInk(GuiElementRenderState element, RenderPipeline pipeline, ScreenRectangle bounds) implements GuiElementRenderState {
	private static final RenderPipeline TEXT = pipeline("hud_text").build();
	private static final RenderPipeline GRAY = pipeline("hud_gray").withShaderDefine("GRAY").build();
	private static final RenderPipeline MONO = pipeline("hud_icon").withShaderDefine("MONO").build();
	static final RenderPipeline TOOL = pipeline("hud_tool", true).withShaderDefine("TOOL").build();

	private static RenderPipeline.Builder pipeline(String name) {
		return pipeline(name, false);
	}

	private static RenderPipeline.Builder pipeline(String name, boolean tool) {
		var gui = RenderPipelines.GUI_TEXTURED;
		var builder = RenderPipeline.builder()
				.withLocation(Identifier.fromNamespaceAndPath("aperture_hud", name))
				.withVertexShader(tool ? gui.getShaders().get(ShaderType.VERTEX) : Identifier.parse("aperture_hud:core/hud_ink"))
				.withFragmentShader(Identifier.parse("aperture_hud:core/hud_icon"))
				.withColorTargetState(gui.getColorTargetStates().getFirst())
				.withVertexBinding(0, tool ? gui.getVertexFormatBinding(0) : DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP)
				.withPrimitiveTopology(gui.getPrimitiveTopology());
		for (var layout : gui.getBindGroupLayouts()) {
			builder.withBindGroupLayout(layout == BindGroupLayouts.SAMPLER0 && !tool
					? BindGroupLayouts.SAMPLER0_SAMPLER1 : layout);
		}
		return builder;
	}

	static void icon(GuiGraphicsExtractor graphics, TextureAtlasSprite sprite, int x, int y, int size, int tint) {
		var atlas = Minecraft.getInstance().getTextureManager().getTexture(sprite.atlasLocation());
		var blit = new BlitRenderState(MONO, TextureSetup.singleTexture(atlas.getTextureView(), atlas.getSampler()),
				new Matrix3x2f(graphics.pose()), x, y, x + size, y + size, sprite.getU0(), sprite.getU1(),
				sprite.getV0(), sprite.getV1(), tint, null);
		((GraphicsAccess) graphics).aperture_hud$state().addGuiElement(new HudInk(blit, MONO, blit.bounds()));
	}

	static void text(GuiGraphicsExtractor graphics, Component text, int x, int y, int tint, @Nullable ScreenRectangle clip) {
		var state = ((GraphicsAccess) graphics).aperture_hud$state();
		var pose = new Matrix3x2f(graphics.pose());
		var scissor = clip == null ? null : clip.transformMaxBounds(pose);
		var run = Minecraft.getInstance().font.prepareText(text.getVisualOrderText(), x, y, tint, false, false, 0);
		run.visit(new Font.GlyphVisitor() {
			@Override
			public void acceptRenderable(TextRenderable glyph) {
				int left = (int) Math.floor(glyph.left());
				int top = (int) Math.floor(glyph.top());
				var bounds = new ScreenRectangle(left, top, (int) Math.ceil(glyph.right()) - left,
						(int) Math.ceil(glyph.bottom()) - top).transformMaxBounds(pose);
				if (scissor != null && !scissor.intersects(bounds)) return;
				var pipeline = glyph.guiPipeline() == RenderPipelines.GUI_TEXT_GRAYSCALE ? GRAY : TEXT;
				state.addGuiElement(new HudInk(new GlyphRenderState(pose, glyph, scissor), pipeline, bounds));
			}
		});
	}

	@Override
	public void buildVertices(VertexConsumer vertices) {
		if (element instanceof GlyphRenderState glyph) {
			var pose = new Matrix4f().mul(glyph.pose());
			var shape = glyph.renderable();
			int shadow = 1;
			// Offset the shaped outline itself, never sample outside its atlas cell.
			float x = pose.m30(), y = pose.m31();
			int outer = 2;
			shape.render(pose.m30(x - 1).m31(y - 1), vertices, outer, true);
			shape.render(pose.m31(y + 1), vertices, outer, true);
			shape.render(pose.m30(x + 1), vertices, outer, true);
			shape.render(pose.m31(y - 1), vertices, outer, true);
			shape.render(pose.m30(x - 0.65F).m31(y), vertices, shadow, true);
			shape.render(pose.m30(x + 0.65F), vertices, shadow, true);
			shape.render(pose.m30(x).m31(y - 0.65F), vertices, shadow, true);
			shape.render(pose.m31(y + 0.65F), vertices, shadow, true);
			shape.render(pose.m31(y), vertices, 0, true);
		} else {
			var icon = (BlitRenderState) element;
			vertices.addVertexWith2DPose(icon.pose(), icon.x0(), icon.y0()).setColor(icon.color()).setUv(icon.u0(), icon.v0()).setLight(0);
			vertices.addVertexWith2DPose(icon.pose(), icon.x0(), icon.y1()).setColor(icon.color()).setUv(icon.u0(), icon.v1()).setLight(0);
			vertices.addVertexWith2DPose(icon.pose(), icon.x1(), icon.y1()).setColor(icon.color()).setUv(icon.u1(), icon.v1()).setLight(0);
			vertices.addVertexWith2DPose(icon.pose(), icon.x1(), icon.y0()).setColor(icon.color()).setUv(icon.u1(), icon.v0()).setLight(0);
		}
	}

	@Override public @Nullable ScreenRectangle scissorArea() { return element.scissorArea(); }

	@Override
	public TextureSetup textureSetup() {
		var sprite = element.textureSetup();
		return TextureSetup.doubleTexture(sprite.texure0(), sprite.sampler0(), HudScene.capture(),
				RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
	}
}
