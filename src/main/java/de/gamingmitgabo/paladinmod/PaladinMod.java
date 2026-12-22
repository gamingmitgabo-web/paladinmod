package de.gamingmitgabo.paladinmod;

import java.util.List;
import java.util.Objects;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class PaladinMod implements ModInitializer {
	public static final String MOD_ID = "paladinmod";
	private static final int EGG_MINUTES_PER_RANK = 10;
	private static final int MAX_DRAGON_RANK = 5;
	private static int serverTicks;
	private static final AttachmentType<Integer> EGG_MINUTES = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MOD_ID, "egg_minutes"),
			builder -> builder.initializer(() -> 0).persistent(Codec.INT).copyOnDeath()
	);

	public static final Item PALADIN_HELMET = armor("paladin_helmet", Items.DIAMOND_HELMET);
	public static final Item PALADIN_CHESTPLATE = armor("paladin_chestplate", Items.DIAMOND_CHESTPLATE);
	public static final Item PALADIN_LEGGINGS = armor("paladin_leggings", Items.DIAMOND_LEGGINGS);
	public static final Item PALADIN_BOOTS = armor("paladin_boots", Items.DIAMOND_BOOTS);
	public static final Item PALADIN_SWORD = sword("paladin_sword", ToolMaterial.DIAMOND, 5.0F, -2.4F);

	public static final Item NETHER_HELMET = armor("nether_guardian_helmet", Items.NETHERITE_HELMET);
	public static final Item NETHER_CHESTPLATE = armor("nether_guardian_chestplate", Items.NETHERITE_CHESTPLATE);
	public static final Item NETHER_LEGGINGS = armor("nether_guardian_leggings", Items.NETHERITE_LEGGINGS);
	public static final Item NETHER_BOOTS = armor("nether_guardian_boots", Items.NETHERITE_BOOTS);
	public static final Item NETHER_SWORD = sword("nether_guardian_sword", ToolMaterial.NETHERITE, 5.5F, -2.4F);

	public static final Item END_HELMET = armor("end_guardian_helmet", Items.DIAMOND_HELMET);
	public static final Item END_CHESTPLATE = armor("end_guardian_chestplate", Items.DIAMOND_CHESTPLATE);
	public static final Item END_LEGGINGS = armor("end_guardian_leggings", Items.DIAMOND_LEGGINGS);
	public static final Item END_BOOTS = armor("end_guardian_boots", Items.DIAMOND_BOOTS);
	public static final Item END_SWORD = sword("end_guardian_sword", ToolMaterial.NETHERITE, 6.0F, -2.4F);

	private static final Ritual OVERWORLD_RITUAL = new Ritual(
			Items.EMERALD,
			List.of(new Cost(Items.DIAMOND, 12), new Cost(Items.GOLD_INGOT, 16), new Cost(Items.NETHER_STAR, 1)),
			List.of(PALADIN_HELMET, PALADIN_CHESTPLATE, PALADIN_LEGGINGS, PALADIN_BOOTS, PALADIN_SWORD),
			"message.paladinmod.paladin_ritual"
	);
	private static final Ritual NETHER_RITUAL = new Ritual(
			Items.BLAZE_ROD,
			List.of(new Cost(Items.NETHERITE_INGOT, 8), new Cost(Items.MAGMA_CREAM, 16), new Cost(Items.OBSIDIAN, 16)),
			List.of(NETHER_HELMET, NETHER_CHESTPLATE, NETHER_LEGGINGS, NETHER_BOOTS, NETHER_SWORD),
			"message.paladinmod.nether_ritual"
	);
	private static final Ritual END_RITUAL = new Ritual(
			Items.ENDER_EYE,
			List.of(new Cost(Items.SHULKER_SHELL, 8), new Cost(Items.PHANTOM_MEMBRANE, 8), new Cost(Items.DRAGON_BREATH, 1)),
			List.of(END_HELMET, END_CHESTPLATE, END_LEGGINGS, END_BOOTS, END_SWORD),
			"message.paladinmod.end_ritual"
	);

	@Override
	public void onInitialize() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!level.getBlockState(hit.getBlockPos()).is(Blocks.LODESTONE)) {
				return InteractionResult.PASS;
			}

			Ritual ritual = ritualFor(level);
			if (ritual == null || !player.getItemInHand(hand).is(ritual.catalyst())) {
				return InteractionResult.PASS;
			}
			if (level.isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			if (!(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			if (!hasCosts(player, ritual.costs())) {
				serverPlayer.sendSystemMessage(Component.translatable("message.paladinmod.missing_items"));
				return InteractionResult.SUCCESS;
			}

			consumeCosts(player, ritual.costs());
			player.getItemInHand(hand).shrink(1);
			for (Item reward : ritual.rewards()) {
				ItemStack stack = new ItemStack(reward);
				if (!player.getInventory().add(stack)) {
					level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(), stack));
				}
			}
			serverPlayer.sendSystemMessage(Component.translatable(ritual.successMessage()));
			level.playSound(null, hit.getBlockPos(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
			return InteractionResult.SUCCESS;
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			serverTicks++;
			boolean refreshPowers = serverTicks % 20 == 0;
			boolean countEggTime = serverTicks % 1200 == 0;
			if (!refreshPowers && !countEggTime) {
				return;
			}

			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (!carriesDragonEgg(player)) {
					continue;
				}
				int minutes = eggMinutes(player);
				if (countEggTime) {
					minutes++;
					setEggMinutes(player, minutes);
					if (minutes % EGG_MINUTES_PER_RANK == 0 && minutes / EGG_MINUTES_PER_RANK <= MAX_DRAGON_RANK) {
						player.sendSystemMessage(Component.translatable(
								"message.paladinmod.dragon_rank",
								minutes / EGG_MINUTES_PER_RANK
						));
					}
				}
				if (refreshPowers) {
					applyDragonPowers(player, Math.min(minutes / EGG_MINUTES_PER_RANK, MAX_DRAGON_RANK));
				}
			}
		});
	}

	private static Item armor(String name, Item base) {
		return registerItem(name, properties -> new Item(properties
				.durability(Objects.requireNonNull(base.components().get(DataComponents.MAX_DAMAGE)))
				.component(DataComponents.EQUIPPABLE, Objects.requireNonNull(base.components().get(DataComponents.EQUIPPABLE)))
				.component(DataComponents.ATTRIBUTE_MODIFIERS, Objects.requireNonNull(base.components().get(DataComponents.ATTRIBUTE_MODIFIERS)))));
	}

	private static Item sword(String name, ToolMaterial material, float damage, float speed) {
		return registerItem(name, properties -> new Item(properties
				.sword(material, damage, speed)
				.fireResistant()));
	}

	private static Item registerItem(String name, ItemFactory factory) {
		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item item = factory.create(new Item.Properties().setId(key).component(
				DataComponents.ITEM_NAME,
				Component.translatable("item." + MOD_ID + "." + name)
		));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	private static Ritual ritualFor(Level level) {
		if (level.dimension() == Level.OVERWORLD) {
			return OVERWORLD_RITUAL;
		}
		if (level.dimension() == Level.NETHER) {
			return NETHER_RITUAL;
		}
		if (level.dimension() == Level.END) {
			return END_RITUAL;
		}
		return null;
	}

	private static boolean hasCosts(Player player, List<Cost> costs) {
		for (Cost cost : costs) {
			int found = 0;
			for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (stack.is(cost.item())) {
					found += stack.getCount();
				}
			}
			if (found < cost.count()) {
				return false;
			}
		}
		return true;
	}

	private static void consumeCosts(Player player, List<Cost> costs) {
		for (Cost cost : costs) {
			int remaining = cost.count();
			for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (!stack.is(cost.item())) {
					continue;
				}
				int removed = Math.min(remaining, stack.getCount());
				stack.shrink(removed);
				remaining -= removed;
			}
		}
		player.getInventory().setChanged();
	}

	private static boolean carriesDragonEgg(Player player) {
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			if (player.getInventory().getItem(slot).is(Items.DRAGON_EGG)) {
				return true;
			}
		}
		return false;
	}

	private static int eggMinutes(Player player) {
		return player.getAttachedOrCreate(EGG_MINUTES);
	}

	private static void setEggMinutes(Player player, int minutes) {
		player.setAttached(EGG_MINUTES, minutes);
	}

	private static void applyDragonPowers(ServerPlayer player, int rank) {
		if (rank <= 0) {
			return;
		}
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, rank - 1, true, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, Math.min(rank - 1, 2), true, false, true));
		if (rank >= 2) {
			player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, Math.min(rank - 2, 2), true, false, true));
		}
		if (rank >= 4) {
			player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, true));
		}
		if (rank >= 5) {
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false, true));
		}
	}

	private record Cost(Item item, int count) {
	}

	private record Ritual(Item catalyst, List<Cost> costs, List<Item> rewards, String successMessage) {
	}

	@FunctionalInterface
	private interface ItemFactory {
		Item create(Item.Properties properties);
	}
}
