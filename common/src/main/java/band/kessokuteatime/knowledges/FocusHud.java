package band.kessokuteatime.knowledges;

import band.kessokuteatime.knowledges.mixin.GraphicsAccess;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

public final class FocusHud {
	private static final EquipmentSlot[] ARMOR = {
			EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
	};
	private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
	private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
	private static final int BLOCK = 0xB3EB83;
	private final FocusMotion motion = new FocusMotion();
	private int color;
	private float fraction;
	private @Nullable BlockPos lastMined;
	private boolean living;

	public void draw(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null || client.gameMode == null) return;
		if (!client.player.isSpectator()) drawArmor(graphics, client.player);

		long now = Util.getMillis();
		var mining = (MiningState) client.gameMode;
		boolean inspect = client.player.isShiftKeyDown();
		HitResult hit = client.hitResult;
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity().isAlive()) {
			var entity = entityHit.getEntity();
			lastMined = null;
			living = entity instanceof LivingEntity;
			color = living ? 0xFF777C : 0xFFFFFF;
			motion.update(now, entity.getUUID(), living, false, inspect, mining.knowledges$lastBreak());
			if (entity instanceof LivingEntity mob) {
				fraction = mob.getHealth() / Math.max(1, mob.getMaxHealth());
				if (motion.label() > 0) drawHealth(graphics, mob);
			} else {
				fraction = 0;
			}
			if (motion.label() > 0) drawName(graphics, entity.getName());
			if (motion.details() > 0) {
				long tenths = Math.round(client.player.getEyePosition().distanceTo(hit.getLocation()) * 10);
				drawDetail(graphics, tenths / 10 + "." + tenths % 10 + " m", living ? 39 : 27);
			}
		} else {
			if (inspect && !client.gameMode.isDestroying()) {
				var pick = client.player.pick(client.player.blockInteractionRange(), 1, true);
				if (pick instanceof BlockHitResult fluidHit && pick.getType() == HitResult.Type.BLOCK) hit = pick;
			}
			if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
				BlockPos pos = block.getBlockPos();
				var state = client.level.getBlockState(pos);
				var fluid = state.getFluidState();
				float progress = client.gameMode.isDestroying() ? mining.knowledges$progress(pos) : 0;
				boolean digging = progress > 0;
				living = false;
				if (inspect && !digging && !fluid.isEmpty()) {
					motion.update(now, fluid.getType(), true, false, true, mining.knowledges$lastBreak());
					lastMined = null;
					color = fluid.is(FluidTags.LAVA) ? 0xFFA453 : 0x6EC8FF;
					fraction = fluid.getAmount() / 8.0F;
					if (motion.label() > 0) drawName(graphics, fluid.createLegacyBlock().getBlock().getName());
				} else {
					motion.update(now, state.getBlock(), digging, digging, inspect, mining.knowledges$lastBreak());
					if (digging) {
						lastMined = pos;
						fraction = progress;
					} else if (!pos.equals(lastMined) || motion.closure() == 0) {
						lastMined = null;
						fraction = 0;
					}
					color = BLOCK;
					if (motion.label() > 0) drawName(graphics, state.getBlock().getName());
				}
				if (motion.details() > 0 && !client.player.isReducedDebugInfo()) {
					drawDetail(graphics, pos.toShortString(), 19);
				}
			} else {
				lastMined = null;
				motion.update(now, null, false, false, false, mining.knowledges$lastBreak());
			}
		}
		if (motion.opacity() > 0) {
			boolean cooldown = client.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR
					&& client.player.getAttackStrengthScale(0) < 1;
			drawRing(graphics, cooldown);
		}
	}

	private void drawRing(GuiGraphicsExtractor graphics, boolean cooldown) {
		int x = graphics.guiWidth() / 2;
		int y = graphics.guiHeight() / 2;
		var pose = new Matrix3x2f(graphics.pose());
		var bounds = new ScreenRectangle(x - 25, y - 19, 50, 38).transformMaxBounds(pose);
		((GraphicsAccess) graphics).knowledges$state().addGuiElement(new FocusRing(
				pose, x, y, motion.radius(), color, motion.finishing() ? 1 : Math.clamp(fraction, 0F, 1F),
				motion.closure(), motion.opacity(), living, cooldown, ReticleStyle.current(), bounds));
	}

	private void drawName(GuiGraphicsExtractor graphics, Component name) {
		var font = Minecraft.getInstance().font;
		int width = Math.min(180, graphics.guiWidth() - 16);
		int x = graphics.guiWidth() / 2;
		int y = graphics.guiHeight() / 2 - (ReticleStyle.current() == ReticleStyle.PIXEL ? 30 : 27);
		int tint = ARGB.color(motion.label(), 0xFFFFFF);
		if (font.width(name) <= width) {
			graphics.centeredText(font, name, x, y, tint);
		} else {
			String clipped = font.plainSubstrByWidth(name.getString(), width - font.width("…"));
			graphics.centeredText(font, clipped + "…", x, y, tint);
		}
	}

	private void drawHealth(GuiGraphicsExtractor graphics, LivingEntity mob) {
		var font = Minecraft.getInstance().font;
		String health = (int) Math.ceil(mob.getHealth()) + " / " + (int) Math.ceil(mob.getMaxHealth());
		int left = (graphics.guiWidth() - font.width(health) - 12) / 2;
		int y = graphics.guiHeight() / 2 + 26;
		int tint = ARGB.color(motion.label(), 0xFFFFFF);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, left, y, 9, 9, tint);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART, left, y, 9, 9, tint);
		graphics.text(font, health, left + 12, y + 1, ARGB.color(motion.label(), 0xFFBABA));
	}

	private void drawDetail(GuiGraphicsExtractor graphics, String text, int offset) {
		graphics.centeredText(Minecraft.getInstance().font, text, graphics.guiWidth() / 2,
				graphics.guiHeight() / 2 + offset, ARGB.color(motion.details(), 0xD1DFE8));
	}
	private static void drawArmor(GuiGraphicsExtractor graphics, Player player) {
		int x = graphics.guiWidth() - 21;
		int y = graphics.guiHeight() - 22;
		for (var slot : ARMOR) {
			ItemStack stack = player.getItemBySlot(slot);
			if (stack.isEmpty()) continue;
			graphics.item(stack, x, y);
			if (stack.isDamaged()) {
				graphics.fill(x + 1, y + 15, x + 16, y + 18, 0xB0000000);
				int width = Math.max(1, stack.getBarWidth());
				graphics.fill(x + 2, y + 16, x + 2 + width, y + 17, 0xFF000000 | stack.getBarColor());
			}
			y -= 20;
		}
	}
}
