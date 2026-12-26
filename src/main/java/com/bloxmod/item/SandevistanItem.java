package com.bloxmod.item;

import com.bloxmod.sandevistan.Sandevistan;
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

import java.util.function.Consumer;

/** Right-click to toggle, or keep it in your inventory and press G. */
public class SandevistanItem extends Item {
	public SandevistanItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult use(World world, PlayerEntity player, Hand hand) {
		if (!world.isClient() && player instanceof ServerPlayerEntity sp) {
			Sandevistan.toggle(sp);
		}
		return ActionResult.SUCCESS;
	}

	@Override
	public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent display,
							  Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.translatable("tooltip.bloxmod.sandevistan.1").formatted(Formatting.AQUA));
		tooltip.accept(Text.translatable("tooltip.bloxmod.sandevistan.2").formatted(Formatting.GRAY));
		tooltip.accept(Text.translatable("tooltip.bloxmod.sandevistan.3").formatted(Formatting.RED));
	}
}
