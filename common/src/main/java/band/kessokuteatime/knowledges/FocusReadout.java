package band.kessokuteatime.knowledges;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

final class FocusReadout {
	private static final Identifier CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
	private static final Style METRICS = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.parse("knowledges:metrics")));
	private static final Style LETTERS = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.parse("knowledges:letters")));
	private static final Style DIGITS = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.parse("knowledges:digits")));

	enum Icon {
		NONE(0, null), HEART(9, gui("hud/heart/full")), ARMOR(9, gui("hud/armor_full")),
		FLAME(8, new SpriteId(TextureAtlas.LOCATION_PARTICLES, Identifier.withDefaultNamespace("flame"))),
		CLOCK(10, Sheets.ITEMS_MAPPER.defaultNamespaceApply("clock_00")),
		STONE_PICKAXE(16, Sheets.ITEMS_MAPPER.defaultNamespaceApply("stone_pickaxe")),
		IRON_PICKAXE(16, Sheets.ITEMS_MAPPER.defaultNamespaceApply("iron_pickaxe")),
		DIAMOND_PICKAXE(16, Sheets.ITEMS_MAPPER.defaultNamespaceApply("diamond_pickaxe"));

		private final int size;
		private final @Nullable SpriteId sprite;

		Icon(int size, @Nullable SpriteId sprite) {
			this.size = size;
			this.sprite = sprite;
		}

		private static SpriteId gui(String path) {
			return new SpriteId(Sheets.GUI_SHEET, Identifier.withDefaultNamespace(path));
		}

		boolean isTool() { return this == STONE_PICKAXE || this == IRON_PICKAXE || this == DIAMOND_PICKAXE; }

		int advance() { return this == NONE ? 0 : size + 2; }

		void draw(GuiGraphicsExtractor graphics, int x, int y, int tint) {
			if (sprite == null) return;
			int top = y + (8 - size) / 2;
			if (this == HEART) graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CONTAINER, x, top, size, size, tint);
			// Resolve against the current atlas so a resource reload also updates the HUD.
			var texture = graphics.getSprite(sprite);
			if (this == HEART || isTool()) {
				graphics.blitSprite(this == HEART ? RenderPipelines.GUI_TEXTURED : HudInk.TOOL, texture, x, top, size, size, tint);
			} else {
				HudInk.icon(graphics, texture, x, top, size, tint);
			}
		}
	}

	private @Nullable Line lastTitle;
	private int lastX, lastY, lastDirection;

	void retract(GuiGraphicsExtractor graphics, FocusMotion motion) {
		float amount = motion.leaving();
		if (lastTitle != null && amount > 0) {
			lastTitle.paint(graphics, lastX, lastY, ARGB.color(amount, 0xFFFFFF),
					Math.round(lastTitle.width * amount), lastDirection);
		} else if (motion.label() == 0) {
			lastTitle = null;
		}
	}

	void draw(GuiGraphicsExtractor graphics, FocusMotion motion, Component name,
	          @Nullable String value, @Nullable String maximum, Icon badge, @Nullable String detail,
	          Icon timer, int armor, @Nullable String coordinates, ItemStack input) {
		int x = (graphics.guiWidth() - 1) / 2;
		int y = (graphics.guiHeight() - 1) / 2;
		float label = motion.label();
		float reveal = motion.details();
		var style = ReticleStyle.current();
		boolean adaptive = style == ReticleStyle.ADAPTIVE;
		if (!adaptive && maximum != null) value += " / " + maximum;
		boolean pixel = style == ReticleStyle.PIXEL;
		boolean orbit = style == ReticleStyle.ORBIT;
		if (!pixel && badge == Icon.HEART) badge = Icon.NONE;
		boolean tool = badge.isTool();
		boolean flanked = orbit && tool;
		boolean narrowDigits = HudFont.DIGITS.get();
		var metrics = HudFont.LETTERS.get()
				? (narrowDigits ? METRICS : LETTERS)
				: (narrowDigits ? DIGITS : Style.EMPTY);
		int limit = Math.min(180, orbit && !flanked ? graphics.guiWidth() - 16 : x - 31);
		var title = fit(name, metrics, limit);
		int itemSize = adaptive ? 16 : 10;
		int prefix = input.isEmpty() ? badge.advance() : itemSize + 2;
		var capacity = adaptive && maximum != null && reveal > 0 ? fit("/ " + maximum, metrics, limit) : null;
		int suffix = capacity == null ? 0 : capacity.width + 2;
		var status = value == null ? null : fit(value, metrics, limit - prefix - suffix);
		// Use integer scaling only on compact digits; leave resource-pack numerals at native size.
		boolean largeHealth = adaptive && narrowDigits && maximum != null && 2 * width(status) + suffix <= limit;
		var defense = armor > 0 ? fit(Integer.toString(armor), metrics, limit) : null;
		int extra = defense == null ? 0 : 6 + Icon.ARMOR.advance() + defense.width;
		var info = detail == null ? null : fit(detail, metrics, limit - timer.advance() - extra);
		var position = coordinates == null ? null : fit(coordinates, metrics, limit);
		int visibleSuffix = Math.round(suffix * reveal);
		int statusWidth = width(status) * (largeHealth ? 2 : 1) + prefix;
		int infoWidth = width(info) + timer.advance() + extra;
		int ink = ARGB.color(label, 0xFFFFFF);
		int detailInk = ARGB.color(reveal, 0xFFFFFF);
		int shift = Math.round(2 * (1 - reveal));
		int titleX = x + 23;
		int titleY = y - 4 - (info == null ? 0 : Math.round(6 * reveal));
		int statusX = x - 23 - statusWidth;
		int statusY = y - (largeHealth ? 7 : 4);
		if (adaptive && maximum != null) {
			// Anchor both readings outside the sight line as details unfold.
			statusX = x - 20 - statusWidth;
			statusY = y - (largeHealth ? 17 : 12);
			titleX = x + 20;
			titleY = y + 3;
			float opacity = motion.guideOpacity();
			if (opacity > 0) {
				int guide = ARGB.color(0.58F * opacity, 0xFFFFFF);
				guide(graphics, x, y, -1, statusWidth, label, guide);
				guide(graphics, x, y, 1, title.width, label, guide);
			}
		}
		boolean inlineTool = pixel && tool && statusWidth + 6 + infoWidth <= limit;
		int detailX = titleX;
		int detailY = titleY + 12 - shift;
		if (orbit) {
			titleX = x - title.width / 2;
			titleY = y - 26;
			if (flanked) {
				detailX = x + 23 - shift;
				detailY = y - 4;
			} else {
				statusX = x - statusWidth / 2;
				statusY = y + 20;
				detailX = x - infoWidth / 2;
				detailY = statusY + (status == null ? 0 : 12) - shift;
			}
		} else if (pixel) {
			titleX = statusX = detailX = x + 21;
			titleY = y - 14;
			statusY = tool ? y + 3 : y - 3;
			if (inlineTool) {
				detailX += statusWidth + 6;
				detailY = statusY;
			} else {
				detailY = status == null ? y : statusY + (tool ? 16 : 12);
			}
		}
		if (info != null) {
			motion.moveRow(detailX, detailY, flanked);
			detailX = motion.rowX();
			detailY = motion.rowY();
		}
		int coordX = orbit ? x - width(position) / 2 : titleX;
		int coordY = flanked ? y + 20 : detailY + (inlineTool ? 16 : info == null ? 0 : 12);

		if (status == null) motion.status.width(0);
		if (info == null) motion.info.width(0);
		if (defense == null) motion.defense.width(0);
		if (position == null) motion.positionText.width(0);
		int visible = motion.title.width(title.width);
		// Clip the outgoing name while shrinking; the shorter name cannot fill the old width.
		if (lastTitle == null || visible <= title.width) lastTitle = title;
		lastX = orbit ? x - lastTitle.width / 2 : titleX;
		lastY = titleY;
		lastDirection = orbit ? 0 : 1;
		lastTitle.paint(graphics, lastX, lastY, ink, visible, lastDirection);
		if (status != null) {
			if (input.isEmpty()) {
				badge.draw(graphics, statusX, statusY, ink);
			} else {
				var pose = graphics.pose();
				pose.pushMatrix();
				pose.translate(statusX, statusY + (8 - itemSize) / 2);
				if (itemSize != 16) pose.scale(itemSize / 16F);
				graphics.item(input, 0, 0);
				pose.popMatrix();
			}
			if (largeHealth) {
				var pose = graphics.pose();
				pose.pushMatrix();
				pose.translate(statusX, statusY);
				pose.scale(2);
				status.draw(graphics, 0, 0, ink, motion.status, -1);
				pose.popMatrix();
			} else {
				status.draw(graphics, statusX + prefix - (tool ? 3 : 0), statusY - (tool ? 6 : 0), ink, motion.status, pixel ? 1 : orbit && !flanked ? 0 : -1);
			}
		}
		if (capacity != null) {
			capacity.paint(graphics, x - 20 - capacity.width, y,
					ARGB.color(0.76F * reveal, 0xFFFFFF), visibleSuffix, -1);
		}
		if (info != null) {
			timer.draw(graphics, detailX, detailY, detailInk);
			info.draw(graphics, detailX + timer.advance(), detailY, detailInk, motion.info, orbit && !flanked ? 0 : 1);
			if (defense != null) {
				int left = detailX + infoWidth - defense.width;
				Icon.ARMOR.draw(graphics, left - Icon.ARMOR.advance(), detailY, detailInk);
				defense.draw(graphics, left, detailY, detailInk, motion.defense, 1);
			}
		}
		if (position != null) position.draw(graphics, coordX, coordY, detailInk, motion.positionText, orbit ? 0 : 1);
	}

	private static void guide(GuiGraphicsExtractor graphics, int x, int y, int side, int width, float progress, int ink) {
		int length = Math.round((Math.min(width, 48) + 6) * progress);
		for (int i = 0; i < Math.min(5, length); i++) {
			int px = x + side * (14 + i);
			int py = y + side * (side < 0 ? 7 - i : 8 + i);
			graphics.fill(px, py, px + 1, py + 1, ink);
		}
		if (length > 5) {
			int lineY = y + (side < 0 ? -2 : 13);
			int end = x + side * (14 + length);
			graphics.fill(x + side * 19, lineY, end, lineY + 1, ink);
		}
	}

	private static int width(@Nullable Line line) {
		return line == null ? 0 : line.width;
	}

	private static Line fit(String text, Style style, int limit) {
		return fit(Component.literal(text), style, limit);
	}

	private static Line fit(Component text, Style style, int limit) {
		var font = Minecraft.getInstance().font;
		Component content = style == Style.EMPTY ? text : Component.empty().setStyle(style).append(text);
		int width = font.width(content);
		if (width > limit) {
			var prefix = font.substrByWidth(content, limit - font.width("…"));
			var clipped = Component.empty();
			prefix.visit((run, part) -> {
				clipped.append(Component.literal(part).setStyle(run));
				return java.util.Optional.empty();
			}, Style.EMPTY);
			content = clipped.append("…");
			width = font.width(content);
		}
		return new Line(content, width);
	}

	private record Line(Component text, int width) {
		void draw(GuiGraphicsExtractor graphics, int x, int y, int tint, FocusMotion.Reveal reveal, int direction) {
			int visible = reveal.width(width);
			String current = text.getString();
			String old = reveal.previous(current);
			if (old != null && visible == width && canRoll(old, current)) {
				roll(graphics, x, y, tint, old, current, reveal.roll());
			} else {
				paint(graphics, x, y, tint, visible, direction);
			}
		}

		void paint(GuiGraphicsExtractor graphics, int x, int y, int tint, int visible, int direction) {
			if (visible <= 0) return;
			int left = x + (width - visible) * (1 - direction) / 2;
			HudInk.text(graphics, text, x, y, tint, visible >= width ? null : new ScreenRectangle(left, y - 4, visible, 17));
		}

		private static boolean canRoll(String old, String current) {
			// Preserve shaping for bidi text and use the width animation when columns change.
			if (old.length() != current.length() || Minecraft.getInstance().font.isBidirectional()) return false;
			for (int i = 0; i < current.length(); i++) {
				char a = old.charAt(i), b = current.charAt(i);
				if (a != b && (a < '0' || a > '9' || b < '0' || b > '9')) return false;
			}
			return true;
		}

		private void roll(GuiGraphicsExtractor graphics, int x, int y, int tint, String old, String current, int offset) {
			var font = Minecraft.getInstance().font;
			int start = 0;
			while (start < current.length()) {
				int end = start;
				while (end < current.length() && current.charAt(end) == old.charAt(end)) end++;
				boolean digit = end == start;
				if (digit) end++;
				var part = Component.literal(current.substring(start, end)).setStyle(text.getStyle());
				int advance = font.width(part);
				if (digit) {
					var clip = new ScreenRectangle(x, y - 1, advance, 9);
					var prior = Component.literal(old.substring(start, end)).setStyle(text.getStyle());
					HudInk.text(graphics, prior, x, y - offset, tint, clip);
					HudInk.text(graphics, part, x, y + 9 - offset, tint, clip);
				} else {
					HudInk.text(graphics, part, x, y, tint, null);
				}
				x += advance;
				start = end;
			}
		}
	}
}
