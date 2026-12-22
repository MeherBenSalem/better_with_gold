package tn.nightbeam.better_with_gold.ally;

import tn.nightbeam.better_with_gold.compat.Compat;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a sellsword can wear and hold, and putting it on and taking it off. Used by crouch-and-use, by the roster's
 * Equipment tab (on the client, to show what fits) and by the server, which decides.
 */
public final class Gear {
	/** How close the leader has to be to hand gear over from the roster, in blocks. */
	public static final double RANGE = 16;

	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final EquipmentSlot[] HANDS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

	private Gear() {
	}

	public static EquipmentSlot[] armor() {
		return ARMOR.clone();
	}

	public static EquipmentSlot[] hands() {
		return HANDS.clone();
	}

	/** The slot with this name ("head", "mainhand" and so on), or null when a sellsword has no such slot. */
	public static EquipmentSlot byName(String name) {
		for (EquipmentSlot slot : ARMOR) {
			if (slot.getName().equals(name)) {
				return slot;
			}
		}
		for (EquipmentSlot slot : HANDS) {
			if (slot.getName().equals(name)) {
				return slot;
			}
		}
		return null;
	}

	/** Where this item goes on a sellsword: armour on the body, weapons in the main hand, shields in the off hand. Null when it cannot use it. */
	public static EquipmentSlot slotFor(AllyEntity ally, ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		if (stack.is(Items.SHIELD)) {
			return EquipmentSlot.OFFHAND;
		}
		boolean armor = Compat.isArmor(stack);
		if (!armor && !Compat.isWeapon(stack)) {
			return null;
		}
		EquipmentSlot slot = byName(ally.getEquipmentSlotForItem(stack).getName());
		// Horse and wolf armour counts as armour too, but no part of a sellsword can wear it.
		return armor && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) ? null : slot;
	}

	public static boolean inReach(AllyEntity ally, net.minecraft.world.entity.Entity leader) {
		return ally.level() == leader.level() && ally.distanceToSqr(leader) <= RANGE * RANGE;
	}

	/** Puts one of {@code stack} on the ally and returns what it wore there. The item must fit ({@link #slotFor}). */
	static ItemStack equip(AllyEntity ally, ItemStack stack) {
		EquipmentSlot slot = slotFor(ally, stack);
		ItemStack old = ally.getItemBySlot(slot).copy();
		ally.setItemSlot(slot, stack.copyWithCount(1));
		ally.setDropChance(slot, 2.0F);
		return old;
	}

	/** Empties a slot and returns what was in it. */
	static ItemStack takeOff(AllyEntity ally, EquipmentSlot slot) {
		ItemStack old = ally.getItemBySlot(slot).copy();
		ally.setItemSlot(slot, ItemStack.EMPTY);
		ally.setDropChance(slot, 0.0F);
		return old;
	}
}
