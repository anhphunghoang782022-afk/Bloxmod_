package com.bloxmod;

import com.bloxmod.ability.DoughKit;
import com.bloxmod.ability.IceKit;
import com.bloxmod.ability.TigerKit;
import com.bloxmod.item.FruitItem;
import com.bloxmod.item.SandevistanItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;

import java.util.function.Function;

public final class ModItems {
	private ModItems() {}

	public static final Item SANDEVISTAN = register("sandevistan", SandevistanItem::new,
			new Item.Settings().maxCount(1).rarity(Rarity.EPIC));

	public static final Item DOUGH_V2 = register("dough_v2", s -> new FruitItem(s, DoughKit.INSTANCE),
			new Item.Settings().maxCount(1).rarity(Rarity.EPIC));

	public static final Item ICE_V2 = register("ice_v2", s -> new FruitItem(s, IceKit.INSTANCE),
			new Item.Settings().maxCount(1).rarity(Rarity.EPIC));

	public static final Item TIGER = register("tiger", s -> new FruitItem(s, TigerKit.INSTANCE),
			new Item.Settings().maxCount(1).rarity(Rarity.EPIC));

	public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, BloxMod.id("main"),
			FabricItemGroup.builder()
					.icon(() -> new ItemStack(DOUGH_V2))
					.displayName(Text.translatable("itemGroup.bloxmod"))
					.entries((context, entries) -> {
						entries.add(SANDEVISTAN);
						entries.add(DOUGH_V2);
						entries.add(ICE_V2);
						entries.add(TIGER);
					})
					.build());

	private static Item register(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, BloxMod.id(name));
		Item item = factory.apply(settings.registryKey(key));
		return Registry.register(Registries.ITEM, key, item);
	}

	/** Forces the class to load so the static fields above get registered. */
	public static void init() {}
}
