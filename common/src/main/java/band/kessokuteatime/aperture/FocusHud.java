package band.kessokuteatime.aperture;

import band.kessokuteatime.aperture.FocusReadout.Icon;
import band.kessokuteatime.aperture.mixin.GraphicsAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

public final class FocusHud {
	private static final EquipmentSlot[] ARMOR = {
			EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
	};
	private static final int BLOCK = 0xB3EB83;
	static FocusContents.@Nullable Source contentsSource;
	private final FocusReadout readout = new FocusReadout();
	private final FocusMotion motion = new FocusMotion();
	private final FurnaceFocus furnace = new FurnaceFocus();
	private int color;
	private float fraction;
	private @Nullable BlockPos lastMined;
	private boolean living;
	private int stages;

	public void draw(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null || client.gameMode == null) return;
		long now = Util.getMillis();
		var mining = (MiningState) client.gameMode;
		boolean inspect = client.options.keyShift.isDown();
		if (inspect && !client.player.isSpectator()) drawArmor(graphics, client.player);
		stages = 0;
		HitResult hit = client.hitResult;
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity().isAlive()) {
			var entity = entityHit.getEntity();
			if (contentsSource != null) contentsSource.read(graphics, hit);
			lastMined = null;
			living = entity instanceof LivingEntity;
			color = living ? 0xFF777C : 0xFFFFFF;
			motion.update(now, entity.getUUID(), null, living, false, inspect, mining.aperture_hud$lastBreak());
			fraction = 0;
			String value = null;
			String maximum = null;
			if (entity instanceof LivingEntity mob) {
				fraction = mob.getHealth() / Math.max(1, mob.getMaxHealth());
				if (motion.label() > 0) {
					value = Integer.toString((int) Math.ceil(mob.getHealth()));
					maximum = Integer.toString((int) Math.ceil(mob.getMaxHealth()));
				}
			}
			if (motion.label() > 0) {
				int armor = 0;
				String detail = null;
				if (motion.details() > 0) {
					long tenths = Math.round(client.player.getEyePosition().distanceTo(hit.getLocation()) * 10);
					detail = tenths / 10 + "." + tenths % 10 + " m";
					if (entity instanceof LivingEntity mob) armor = mob.getArmorValue();
				}
				readout.draw(graphics, motion, entity.getName(), value, maximum,
						Icon.NONE, detail, Icon.NONE, armor, null, ItemStack.EMPTY);
			}
		} else {
			if ((inspect || hit == null || hit.getType() == HitResult.Type.MISS) && !client.gameMode.isDestroying()) {
				var pick = client.player.pick(client.player.blockInteractionRange(), 1, true);
				if (pick instanceof BlockHitResult fluidHit && pick.getType() == HitResult.Type.BLOCK) hit = pick;
			}
			if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
				BlockPos pos = block.getBlockPos();
				var state = client.level.getBlockState(pos);
				var fluid = state.getFluidState();
				float progress = client.gameMode.isDestroying() ? mining.aperture_hud$progress(pos) : 0;
				boolean digging = progress > 0;
				living = false;
				if (!digging && !fluid.isEmpty() && (inspect || state.getBlock() == fluid.createLegacyBlock().getBlock())) {
					motion.update(now, fluid.getType(), pos, true, false, inspect, mining.aperture_hud$lastBreak());
					lastMined = null;
					color = fluid.is(FluidTags.LAVA) ? 0xFFA453 : 0x6EC8FF;
					fraction = fluid.getAmount() / 8.0F;
					if (motion.label() > 0) {
						readout.draw(graphics, motion, fluid.createLegacyBlock().getBlock().getName(),
								null, null, Icon.NONE, null, Icon.NONE, 0, coordinates(client, pos), ItemStack.EMPTY);
					}
				} else {
					var contents = contentsSource == null ? null : contentsSource.read(graphics, block);
					block(graphics, client, state, pos, now, progress, inspect, mining.aperture_hud$lastBreak(), contents);
				}
			} else {
				lastMined = null;
				motion.update(now, null, null, false, false, false, mining.aperture_hud$lastBreak());
			}
		}
		readout.retract(graphics, motion);
		if (motion.opacity() > 0) drawRing(graphics);
	}

	public void drawAttack(GuiGraphicsExtractor graphics, boolean ready) {
		int x = (graphics.guiWidth() - 15) / 2 + 7;
		int y = (graphics.guiHeight() - 15) / 2 + 7;
		float charge = ready ? 1 : Minecraft.getInstance().player.getAttackStrengthScale(0);
		var pose = new Matrix3x2f(graphics.pose()).translate(0.5F, 0.5F);
		var bounds = new ScreenRectangle(x - 14, y - 10, 28, 20).transformMaxBounds(pose);
		((GraphicsAccess) graphics).aperture_hud$state().addGuiElement(new FocusRing.Attack(
				pose, x, y, 1 - motion.opacity() * (1 - motion.roundness()), charge, ready, bounds));
	}

	private void drawRing(GuiGraphicsExtractor graphics) {
		int x = (graphics.guiWidth() - 15) / 2 + 7;
		int y = (graphics.guiHeight() - 15) / 2 + 7;
		var pose = new Matrix3x2f(graphics.pose()).translate(0.5F, 0.5F);
		var bounds = new ScreenRectangle(x - 25, y - 19, 50, 38).transformMaxBounds(pose);
		((GraphicsAccess) graphics).aperture_hud$state().addGuiElement(new FocusRing(
				pose, x, y, motion.radius(), color, motion.finishing() ? 1 : Math.clamp(fraction, 0F, 1F),
				motion.closure(), motion.opacity(), living ? motion.damageTrail(fraction) : 0, stages, living,
				motion.roundness(), motion.rails(), motion.scan(), motion.settle(), bounds));
	}

	private void block(GuiGraphicsExtractor graphics, Minecraft client, BlockState state, BlockPos pos,
	                   long now, float progress, boolean inspect, long lastBreak, @Nullable FocusContents contents) {
		var block = state.getBlock();
		boolean digging = progress > 0;
		boolean lit = block instanceof AbstractFurnaceBlock && state.getValue(AbstractFurnaceBlock.LIT);
		var timers = lit && !digging && (contents == null || motion.details() > 0 || inspect)
				? furnace.read(client, pos) : null;
		float cookingProgress = contents instanceof FocusContents.Smelting smelting ? smelting.progress()
				: timers == null ? 0 : timers.progress();
		boolean cooking = cookingProgress > 0;
		motion.update(now, block, pos, digging || block instanceof CropBlock || cooking, digging, inspect, lastBreak);
		color = BLOCK;
		if (digging) {
			lastMined = pos;
			fraction = progress;
		} else if (block instanceof CropBlock crop) {
			if (crop.getMaxAge() <= 10) stages = crop.getMaxAge();
			fraction = (float) crop.getAge(state) / crop.getMaxAge();
			color = crop.isMaxAge(state) ? 0xFFDB70 : BLOCK;
		} else if (lit || cooking) {
			fraction = cookingProgress;
			color = 0xFFAD60;
		} else if (!pos.equals(lastMined) || motion.closure() == 0) {
			lastMined = null;
			fraction = 0;
		}
		if (motion.label() == 0) return;

		String value = null;
		String detail = null;
		Icon tool = Icon.NONE;
		Icon timer = Icon.NONE;
		if (!digging && block instanceof CropBlock crop) {
			value = crop.isMaxAge(state) ? I18n.get("aperture_hud.ready") : percent(fraction);
		} else if (!digging && block instanceof AbstractFurnaceBlock) {
			value = cooking ? percent(fraction) : I18n.get(lit ? "aperture_hud.lit" : "aperture_hud.idle");
			if (motion.details() > 0 && timers != null && timers.fuelTicks() > 0) {
				timer = Icon.FLAME;
				detail = I18n.get("aperture_hud.seconds", Math.ceilDiv(timers.fuelTicks(), 20));
			}
		} else if (!client.player.isCreative() && !client.player.isSpectator()) {
			if (state.getDestroySpeed(client.level, pos) < 0) {
				value = I18n.get("aperture_hud.unbreakable");
			} else {
				if (!client.player.hasCorrectToolForDrops(state)) {
					tool = requiredTool(state);
					value = tool == Icon.NONE ? I18n.get("aperture_hud.wrong_tool") : "+";
					color = 0xFFAD60;
				}
				if (motion.details() > 0) {
					float speed = state.getDestroyProgress(client.player, client.level, pos);
					if (speed > 0 && speed < 1) {
						int tenths = (int) Math.ceil(0.5F / speed);
						timer = Icon.CLOCK;
						detail = I18n.get("aperture_hud.seconds", tenths / 10 + "." + tenths % 10);
					}
				}
			}
		}
		var name = state.hasBlockEntity() && client.level.getBlockEntity(pos) instanceof net.minecraft.world.Nameable named
				&& named.hasCustomName() ? named.getName() : block.getName();
		var coordinates = coordinates(client, pos);
		readout.draw(graphics, motion, name, value, null, tool, detail, timer, 0, coordinates,
				contents == null && timers != null && cooking && motion.details() > 0 ? timers.input() : ItemStack.EMPTY);
		if (!digging && contents != null && motion.details() > 0) {
			readout.drawContents(graphics, contents, motion.details(), coordinates != null);
		}
	}

	private static Icon requiredTool(BlockState state) {
		if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return Icon.NONE;
		if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return Icon.DIAMOND_PICKAXE;
		if (state.is(BlockTags.NEEDS_IRON_TOOL)) return Icon.IRON_PICKAXE;
		if (state.is(BlockTags.NEEDS_STONE_TOOL)) return Icon.STONE_PICKAXE;
		return Icon.NONE;
	}

	private static String percent(float fraction) {
		return Math.min(99, Math.round(100 * fraction)) + "%";
	}

	private @Nullable String coordinates(Minecraft client, BlockPos pos) {
		return motion.details() > 0 && client.options.advancedItemTooltips && !client.player.isReducedDebugInfo()
				? pos.toShortString() : null;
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
