package com.bloxmod.item;

import com.bloxmod.ability.FruitKit;
import com.bloxmod.ability.Move;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.Locale;
import java.util.function.Consumer;

/** A Blox-Fruits-style fruit. Hold it in your main hand and press Z / X / C / V / R. */
public class FruitItem extends Item {
	private final FruitKit kit;

	public FruitItem(Settings settings, FruitKit kit) {
		super(settings);
		this.kit = kit;
	}

	public FruitKit kit() {
		return kit;
	}

	@Override
	public ActionResult use(World world, PlayerEntity player, Hand hand) {
		if (!world.isClient() && player instanceof ServerPlayerEntity sp) {
			sp.sendMessage(Text.literal(kit.displayName()).formatted(Formatting.GOLD), false);
			for (Move m : Move.values()) {
				sp.sendMessage(Text.literal("  " + keyLabel(m) + " - " + kit.moveName(m)).formatted(Formatting.GRAY), false);
			}
		}
		return ActionResult.SUCCESS;
	}

	private static String keyLabel(Move m) {
		return m == Move.F ? "[R]" : "[" + m.name() + "]";
	}

	@Override
	public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent display,
							  Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.translatable("tooltip.bloxmod.fruit_hold").formatted(Formatting.DARK_AQUA));
		for (Move m : Move.values()) {
			tooltip.accept(Text.literal(keyLabel(m) + " " + kit.moveName(m) + "  ("
					+ String.format(Locale.ROOT, "%.0f", kit.cooldown(m) / 20.0) + "s)").formatted(Formatting.GRAY));
		}
	}
}
